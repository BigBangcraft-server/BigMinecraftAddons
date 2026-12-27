package com.pedrodalben.bigminecraftaddons.client.wings;

import com.mojang.blaze3d.platform.NativeImage;
import com.pedrodalben.bigminecraftaddons.content.WingCache;
import com.pedrodalben.bigminecraftaddons.content.WingRelease;
import com.pedrodalben.bigminecraftaddons.content.WingTransport.Frame;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** All session and graphics transitions run on the client thread. */
public final class WingOverlay implements net.fabricmc.api.ClientModInitializer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "bigminecraftaddons","dynamic/wing_pilot_v1");
    private static final int INDEX = Wings.index("wing_01");
    private static final ExecutorService IO = new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1),Thread.ofPlatform().daemon().name("wing-cache").factory());
    private static volatile Session current;
    private static WingMesh overlay;
    private static long expiry;
    private static final class Session {
        final long start = System.nanoTime();
        boolean offered;
        WingCache cache;
        WingRelease.Offer waiting;
        boolean live() { return current == this && System.nanoTime()-start < TimeUnit.SECONDS.toNanos(10); }
    }
    static WingMesh model(int index) {
        if (index < 0 || index >= WingMesh.MODELS.length) return null;
        return index == INDEX && overlay != null ? overlay : WingMesh.MODELS[index];
    }
    private static void clear(Minecraft client) {
        current = null;
        if (overlay != null) {
            overlay = null;
            try { client.getTextureManager().release(TEXTURE); }
            catch (RuntimeException unavailable) { /* renderer already closed */ }
        }
    }
    private static long now() { return Instant.now().getEpochSecond(); }

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("bigminecraftaddons.content.client")) return;
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client) -> {
            clear(client);
            var server = client.getCurrentServer();
            if (Boolean.getBoolean("bigminecraftaddons.content.client") && server != null
                    && "127.0.0.1:25565".equals(server.ip) && INDEX == 1) current = new Session();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> clear(client));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (current != null && !current.live()) current = null;
            if (overlay != null && expiry <= now()) clear(client);
        });
        ClientPlayNetworking.registerGlobalReceiver(Frame.TYPE,(frame,context) -> {
            Session session = current;
            if (session == null || !session.live()) return;
            Minecraft client = context.client();
            byte[] data = frame.data();
            try {
                if (!session.offered) {
                    session.offered = true;
                    if (data.length != WingRelease.HEADER) return;
                    IO.execute(() -> negotiate(client,session,data));
                } else if (session.waiting != null) {
                    var offer = session.waiting;
                    session.waiting = null;
                    if (data.length != 1+offer.json()+offer.png() || data[0] != 1) return;
                    IO.execute(() -> receive(client,session,offer,Arrays.copyOfRange(data,1,data.length)));
                }
            } catch (RejectedExecutionException busy) { current = null; }
        });
    }
    private static void negotiate(Minecraft client, Session session, byte[] header) {
        try {
            var cache = new WingCache(FabricLoader.getInstance().getGameDir(),WingRelease.anchor());
            var plan = cache.plan(header,now());
            client.execute(() -> {
                if (!session.live()) return;
                if (plan.hit() != null) { install(client,session,plan.hit()); return; }
                try {
                    if (!ClientPlayNetworking.canSend(Frame.TYPE)) return;
                    session.cache = cache;
                    session.waiting = plan.offer();
                    ClientPlayNetworking.send(new Frame(plan.offer().totalHash()));
                } catch (RuntimeException closed) { current = null; }
            });
        } catch (Exception invalid) { /* keep base */ }
    }
    private static void receive(Minecraft client, Session session, WingRelease.Offer offer, byte[] body) {
        try {
            var valid = WingRelease.verify(offer,body,now());
            if (!session.live()) return;
            var saved = session.cache.commit(valid,now());
            client.execute(() -> install(client,session,saved));
        } catch (Exception invalid) { /* keep base */ }
    }
    private static void install(Minecraft client, Session session, WingRelease.Verified entry) {
        if (!session.live() || !entry.offer().current(now())) return;
        clear(client);
        if (entry.art() == null) return;
        NativeImage image = null;
        try {
            image = new NativeImage(40,48,false);
            int[] pixels = entry.art().abgr();
            for (int i=0; i<pixels.length; i++) image.setPixelRGBA(i%40,i/40,pixels[i]);
            var mesh = new WingMesh();
            mesh.texture = TEXTURE;
            mesh.bake(image,entry.art().depth());
            client.getTextureManager().register(TEXTURE,new DynamicTexture(image));
            expiry = entry.offer().expires();
            overlay = mesh;
        } catch (RuntimeException failure) { if (image != null) image.close(); }
    }
}
