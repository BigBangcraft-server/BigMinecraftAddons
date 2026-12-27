package com.pedrodalben.bigminecraftaddons.content;

import java.time.Instant;
import java.security.*;
import java.util.HexFormat;
import java.util.concurrent.*;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.slf4j.LoggerFactory;

/** HML only. No server offer before explicit capability and a fresh client challenge. */
public final class WingTransport implements net.fabricmc.api.ModInitializer {
    private static final WingRequests<ServerGamePacketListenerImpl> pending = new WingRequests<>();
    private static WingRelease.Verified release;

    public record Frame(byte[] data) implements CustomPacketPayload {
        public static final Type<Frame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                "bigminecraftaddons","content/wing_direct_v2"));
        @Override public Type<Frame> type() { return TYPE; }
    }
    private static StreamCodec<FriendlyByteBuf,Frame> codec(int max) {
        return StreamCodec.of((buf,frame) -> buf.writeBytes(frame.data()), buf -> {
            int n = buf.readableBytes();
            if (n > max) {
                buf.skipBytes(n);
                return new Frame(new byte[0]);
            }
            byte[] data = new byte[n];
            buf.readBytes(data);
            return new Frame(data);
        });
    }
    private static boolean allowed() {
        try {
            var api = Class.forName("com.pedrodalben.bigbangessentials.economy.gems.api.GemsApi");
            return Boolean.TRUE.equals(api.getMethod("allowsWingOverlay",int.class,String.class)
                    .invoke(null,1,"wing_01"));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return false;
        }
    }
    private static KeyPair sessionKey;
    // Only the serialized signer executor accesses this challenge, scoped to one running server.
    private static WingRecovery recovery;
    private static Object recoveryEpoch;
    private static Object boot;
    private static long generation;
    private static final ExecutorService SIGNER = new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(16),Thread.ofPlatform().daemon().name("wing-hml-authority").factory());

    static boolean serverEnabled() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER
                && Boolean.getBoolean("bigminecraftaddons.content.server")
                && WingCache.supported(FabricLoader.getInstance().getGameDir())
                && System.getProperty("bigminecraftaddons.content.hmlBootSha256","").matches("[0-9a-f]{64}")
                && allowed();
    }
    public static boolean clientEnabled() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT
                || !Boolean.getBoolean("bigminecraftaddons.content.client")
                || !WingCache.supported(FabricLoader.getInstance().getGameDir())) return false;
        try { return !WingSession.pinned().equals(WingRelease.anchor()); }
        catch (Exception missing) { return false; }
    }
    private static boolean direct(MinecraftServer server) {
        return server.isDedicatedServer() && server.usesAuthentication() && server.getPort()==25565
                && "127.0.0.1".equals(server.getLocalIp()) && server.getPlayerList().isUsingWhitelist();
    }
    private static boolean admitted(MinecraftServer server,ServerGamePacketListenerImpl h) {
        return direct(server) && h.isAcceptingMessages() && WingSession.local(h.getRemoteAddress())
                && server.getPlayerList().getWhiteList().isWhiteListed(h.player.getGameProfile())
                && ServerPlayNetworking.canSend(h.player,Frame.TYPE);
    }
    private static long now() { return Instant.now().getEpochSecond(); }
    private static void refresh(MinecraftServer server) {
        long epoch = ++generation;
        pending.clear();
        release = null;
        if (!direct(server) || !serverEnabled()) return;
        KeyPair prior = sessionKey;
        Object run = boot;
        try {
            SIGNER.execute(() -> {
                try {
                    var loader = FabricLoader.getInstance();
                    var key = WingRelease.anchor();
                    var file = loader.getConfigDir().resolve("bigminecraftaddons-wing-v1.bin");
                    var candidate = WingCache.parse(WingCache.read(file),key,now());
                    WingRelease.require(candidate.offer().sequence() >= WingSession.MIN_SEQUENCE);
                    // Operator approves the exact initial state on every HML boot, including first use.
                    if (prior == null) WingRelease.require(HexFormat.of().formatHex(WingRelease.hash(candidate.file()))
                            .equals(System.getProperty("bigminecraftaddons.content.hmlBootSha256","")));
                    var store = WingCache.server(loader.getGameDir(),key);
                    WingRelease.Verified result;
                    try {
                        result = store.commit(candidate,now());
                    } catch (WingCache.MissingHistory missing) {
                        if (prior != null) return; // never reseed a live authority
                        if (recoveryEpoch != run || recovery == null || !recovery.matches(candidate,now())) {
                            recoveryEpoch = run;
                            recovery = new WingRecovery(candidate,now());
                            LoggerFactory.getLogger("bigminecraftaddons/content").warn(
                                    "Empty HML history. Independent release approval required for challenge {}",
                                    HexFormat.of().formatHex(recovery.message()));
                            return;
                        }
                        var sig = WingRecovery.read(loader.getConfigDir().resolve("bigminecraftaddons-wing-recovery.sig"));
                        result = store.recover(candidate,now(),recovery,sig);
                    }
                    recovery = null;
                    var committed = result;
                    var pair = prior == null ? KeyPairGenerator.getInstance("Ed25519").generateKeyPair() : prior;
                    server.execute(() -> {
                        if (epoch != generation || !direct(server)) return;
                        sessionKey = pair;
                        release = committed;
                        if (prior == null) LoggerFactory.getLogger("bigminecraftaddons/content")
                                .info("HML direct session PUBLIC pin (pair locally): {}",
                                        HexFormat.of().formatHex(pair.getPublic().getEncoded()));
                    });
                } catch (Exception unavailable) {
                    LoggerFactory.getLogger("bigminecraftaddons/content").warn("Wing authority unavailable, using base");
                }
            });
        } catch (RejectedExecutionException busy) { /* no offers */ }
    }

    private static void challenge(MinecraftServer server,ServerGamePacketListenerImpl h,byte[] hello) {
        if (hello.length != WingSession.HELLO || hello[0] != 2 || !admitted(server,h)
                || !pending.begin(h,System.nanoTime())) return;
        var active = release;
        var pair = sessionKey;
        var player = h.player.getUUID();
        long epoch = generation;
        SIGNER.execute(() -> {
            try {
                var proof = WingSession.issue(pair.getPrivate(),player,hello,active.offer(),now());
                server.execute(() -> {
                    try {
                        if (epoch != generation || release != active || !pending.authorized(h,System.nanoTime())
                                || !admitted(server,h) || !active.offer().current(now())) return;
                        if (active.art() != null) pending.offer(h,System.nanoTime());
                        ServerPlayNetworking.send(h.player,new Frame(proof));
                    } catch (RuntimeException gone) { pending.disconnect(h); }
                });
            } catch (Exception invalid) { /* optional */ }
        });
    }
    @Override public void onInitialize() {
        boolean serving = serverEnabled();
        if (!serving && !clientEnabled()) return;
        try { WingRelease.anchor(); } catch (Exception missing) { return; }
        PayloadTypeRegistry.playS2C().register(Frame.TYPE,codec(WingRelease.LIMIT+1));
        PayloadTypeRegistry.playC2S().register(Frame.TYPE,codec(WingSession.HELLO));
        if (!serving) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            sessionKey = null;
            boot = new Object();
            refresh(server);
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server,resources,success) -> {
            if (success) refresh(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            generation++;
            pending.clear();
            release = null;
            sessionKey = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> pending.prune(System.nanoTime()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server) -> pending.disconnect(handler));
        ServerPlayNetworking.registerGlobalReceiver(Frame.TYPE,(frame,context) -> {
            if (release == null || sessionKey == null) return;
            var handler = context.player().connection;
            try {
                if (frame.data().length == WingSession.HELLO) {
                    challenge(context.server(),handler,frame.data());
                    return;
                }
                byte[] response = pending.claim(handler,frame.data(),release,System.nanoTime(),now());
                if (response != null && admitted(context.server(),handler))
                    ServerPlayNetworking.send(context.player(),new Frame(response));
            } catch (RuntimeException closed) { pending.disconnect(handler); }
        });
    }
}
