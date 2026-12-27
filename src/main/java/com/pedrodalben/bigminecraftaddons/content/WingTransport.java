package com.pedrodalben.bigminecraftaddons.content;

import java.time.Instant;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.slf4j.LoggerFactory;

/** One unsolicited signed header, at most one requested reply, per play connection. */
public final class WingTransport implements net.fabricmc.api.ModInitializer {
    private static final WingRequests<ServerGamePacketListenerImpl> pending = new WingRequests<>();
    private static WingRelease.Verified release;

    public record Frame(byte[] data) implements CustomPacketPayload {
        public static final Type<Frame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                "bigminecraftaddons","content/wing_v1"));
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
    // Only affects subsequent joins. One bounded file read at server start or admin reload.
    private static void refresh() {
        pending.clear();
        if (!Boolean.getBoolean("bigminecraftaddons.content.server") || !allowed()) {
            release = null;
            return;
        }
        try {
            var path = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons-wing-v1.bin");
            var next = WingCache.parse(WingCache.read(path),WingRelease.anchor(),Instant.now().getEpochSecond());
            if (release == null || release.offer().permits(next.offer())) release = next;
            else LoggerFactory.getLogger("bigminecraftaddons/content").warn("Refused stale wing release");
        } catch (Exception unavailable) {
            LoggerFactory.getLogger("bigminecraftaddons/content").warn("No valid change to wing content");
        }
    }

    @Override public void onInitialize() {
        boolean serving = Boolean.getBoolean("bigminecraftaddons.content.server");
        if (!serving && !Boolean.getBoolean("bigminecraftaddons.content.client")) return;
        PayloadTypeRegistry.playS2C().register(Frame.TYPE,codec(WingRelease.LIMIT+1));
        PayloadTypeRegistry.playC2S().register(Frame.TYPE,codec(32));
        if (!serving) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            release = null;
            refresh();
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server,resources,success) -> {
            if (success) refresh();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            pending.clear();
            release = null;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server) -> pending.disconnect(handler));
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server) -> {
            if (release == null || !release.offer().current(Instant.now().getEpochSecond())) return;
            try {
                if (!ServerPlayNetworking.canSend(handler.player,Frame.TYPE)) return;
                pending.offer(handler,System.nanoTime());
                ServerPlayNetworking.send(handler.player,new Frame(release.offer().header()));
            } catch (RuntimeException disconnected) { pending.disconnect(handler); }
        });
        ServerPlayNetworking.registerGlobalReceiver(Frame.TYPE,(frame,context) -> {
            byte[] response = pending.claim(context.player().connection,frame.data(),release,
                    System.nanoTime(),Instant.now().getEpochSecond());
            if (response == null) return;
            try {
                ServerPlayNetworking.send(context.player(),new Frame(response));
            } catch (RuntimeException disconnected) { /* optional */ }
        });
    }
}
