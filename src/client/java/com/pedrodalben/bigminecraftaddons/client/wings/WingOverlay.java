package com.pedrodalben.bigminecraftaddons.client.wings;

import com.mojang.blaze3d.platform.NativeImage;
import com.pedrodalben.bigminecraftaddons.content.*;
import com.pedrodalben.bigminecraftaddons.content.WingTransport.Frame;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/** Lab only. No activation or cache reuse without a fresh, per-connection authority proof. */
public final class WingOverlay implements net.fabricmc.api.ClientModInitializer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "bigminecraftaddons","dynamic/wing_pilot_v1");
    private static final ExecutorService IO = new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(2),Thread.ofPlatform().daemon().name("wing-cache").factory());
    private static volatile Session current;
    private static ClientPacketListener joined;
    private static long expiry, deadline, retry;
    private static byte[] active;
    private static WingMesh fallback, overlay;
    private static volatile boolean reloaded;

    private static final class Session {
        final long start = System.nanoTime();
        final WingSession auth;
        boolean offered;
        WingCache cache;
        WingRelease.Offer waiting;
        long expires;
        Session(ClientPacketListener handler) throws Exception {
            auth = new WingSession(handler.getLocalGameProfile().getId(),WingSession.pinned());
        }
        boolean live() { return current == this && System.nanoTime()-start < TimeUnit.SECONDS.toNanos(10); }
    }
    private static void clear(Minecraft client) {
        current = null;
        active = null;
        if (overlay != null) {
            // Resource reload may already have installed a newer base model.
            if (WingMesh.MODELS[1] == overlay) WingMesh.MODELS[1] = fallback;
            fallback = overlay = null;
            try { client.getTextureManager().release(TEXTURE); }
            catch (RuntimeException unavailable) { /* renderer closed */ }
        }
    }
    private static long now() { return Instant.now().getEpochSecond(); }
    private static boolean direct(Minecraft client) {
        var server = client.getCurrentServer();
        return joined != null && joined == client.getConnection() && server != null
                && "127.0.0.1:25565".equals(server.ip) && joined.getConnection().isEncrypted()
                && joined.getConnection().getRemoteAddress() instanceof InetSocketAddress peer
                && WingSession.local(peer) && peer.getPort()==25565;
    }
    private static void tick(Minecraft client) {
        if (joined == null) return;
        if (!direct(client)) { clear(client); joined = null; return; }
        long nanos = System.nanoTime();
        if (reloaded) { reloaded = false; clear(client); }
        if (current != null && !current.live()) clear(client);
        if (active != null && (expiry <= now() || nanos-deadline >= 0)) clear(client);
        if (current != null || nanos-retry < 0 || !ClientPlayNetworking.canSend(Frame.TYPE)) return;
        retry = nanos + TimeUnit.SECONDS.toNanos(25);
        try {
            current = new Session(joined);
            ClientPlayNetworking.send(new Frame(current.auth.hello()));
        } catch (Exception closed) { clear(client); }
    }
    @Override public void onInitializeClient() {
        if (!WingTransport.clientEnabled() || Wings.index("wing_01") != 1) return;
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override public ResourceLocation getFabricId() { return TEXTURE; }
                    @Override public void onResourceManagerReload(ResourceManager manager) { reloaded = true; }
                });
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client) -> {
            clear(client);
            joined = handler;
            retry = System.nanoTime();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> {
            joined = null;
            clear(client);
        });
        ClientTickEvents.END_CLIENT_TICK.register(WingOverlay::tick);
        ClientPlayNetworking.registerGlobalReceiver(Frame.TYPE,(frame,context) -> {
            Session session = current;
            Minecraft client = context.client();
            if (session == null || !session.live() || !direct(client)) return;
            byte[] data = frame.data();
            try {
                if (!session.offered) {
                    session.offered = true;
                    if (data.length != WingSession.PROOF) { clear(client); return; }
                    IO.execute(() -> negotiate(client,session,data));
                } else if (session.waiting != null) {
                    var offer = session.waiting;
                    session.waiting = null;
                    if (data.length != 1+offer.json()+offer.png() || data[0] != 1) { clear(client); return; }
                    IO.execute(() -> receive(client,session,offer,Arrays.copyOfRange(data,1,data.length)));
                }
            } catch (RejectedExecutionException busy) { clear(client); }
        });
    }
    private static void fail(Minecraft client,Session session) {
        client.execute(() -> { if (current == session) clear(client); });
    }
    private static void negotiate(Minecraft client, Session session, byte[] data) {
        try {
            var key = WingRelease.anchor();
            var approval = session.auth.accept(data,key,now());
            // Persist authenticated resets even if the connection closes before the next render tick.
            var cache = new WingCache(FabricLoader.getInstance().getGameDir(),key);
            var plan = cache.plan(approval.header(),now());
            client.execute(() -> {
                if (!session.live() || !direct(client)) return;
                session.expires = approval.expires();
                if (plan.hit() != null) { install(client,session,plan.hit()); return; }
                try {
                    if (!ClientPlayNetworking.canSend(Frame.TYPE)) return;
                    session.cache = cache;
                    session.waiting = plan.offer();
                    ClientPlayNetworking.send(new Frame(plan.offer().totalHash()));
                } catch (RuntimeException closed) { clear(client); }
            });
        } catch (Exception invalid) { fail(client,session); }
    }
    private static void receive(Minecraft client, Session session, WingRelease.Offer offer, byte[] body) {
        try {
            var valid = WingRelease.verify(offer,body,now());
            var saved = session.cache.commit(valid,now(),session::live);
            client.execute(() -> install(client,session,saved));
        } catch (Exception invalid) { fail(client,session); }
    }
    private static void install(Minecraft client, Session session, WingRelease.Verified entry) {
        if (!session.live() || !direct(client)) return;
        if (!entry.offer().current(now()) || session.expires <= now() || entry.art() == null) {
            clear(client);
            return;
        }
        expiry = session.expires;
        deadline = session.start + TimeUnit.SECONDS.toNanos(WingSession.LEASE);
        current = null;
        if (Arrays.equals(active,entry.offer().header())) return;
        clear(client);
        NativeImage image = null;
        DynamicTexture texture = null;
        try {
            image = new NativeImage(40,48,false);
            int[] pixels = entry.art().abgr();
            for (int i=0; i<pixels.length; i++) image.setPixelRGBA(i%40,i/40,pixels[i]);
            var mesh = new WingMesh();
            mesh.texture = TEXTURE;
            mesh.bake(image,entry.art().depth());
            texture = new DynamicTexture(image);
            client.getTextureManager().register(TEXTURE,texture);
            active = entry.offer().header();
            fallback = WingMesh.MODELS[1];
            WingMesh.MODELS[1] = overlay = mesh;
        } catch (RuntimeException failure) {
            if (texture != null) texture.close();
            else if (image != null) image.close();
        }
    }
}
