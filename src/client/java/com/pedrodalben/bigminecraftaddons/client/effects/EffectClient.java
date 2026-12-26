package com.pedrodalben.bigminecraftaddons.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pedrodalben.bigminecraftaddons.effects.Effect;
import com.pedrodalben.bigminecraftaddons.effects.EffectFrame;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class EffectClient implements ClientModInitializer {
    private record Spark(Effect effect, Vec3 origin, int start, int seed) {}
    private final List<Spark> live = new ArrayList<>(16);
    private ClientLevel world;
    private Vec3 last;
    private Effect aura, trail;
    private int time, expiry, sequence, nextPulse;
    private static boolean enabled = !Boolean.getBoolean("bigminecraftaddons.effects.disabled");
    public static void setEnabled(boolean value) { enabled = value; }

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(EffectFrame.TYPE, (frame, ctx) -> receive(ctx.client(), frame));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset(null));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(this::render);
    }

    private void reset(ClientLevel level) {
        world = level;
        aura = trail = null;
        last = null;
        live.clear();
        expiry = nextPulse = 0;
    }

    private static int limit(Minecraft mc) {
        if (!enabled || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()
                || mc.player.isInvisible() || mc.getCameraEntity() != mc.player) return 0;
        return switch (mc.options.particles().get()) {
            case MINIMAL -> 0;
            case DECREASED -> 5;
            default -> 16;
        };
    }

    private void receive(Minecraft mc, EffectFrame frame) {
        if (world != mc.level) reset(mc.level);
        int cap = limit(mc);
        if (world == null || cap == 0 || !world.dimension().location().equals(frame.world())) return;
        Effect a = Effect.lookup(frame.aura()), t = Effect.lookup(frame.trail());
        aura = a != null && a.slot == Effect.Slot.AURA ? a : null;
        trail = t != null && t.slot == Effect.Slot.TRAIL ? t : null;
        live.removeIf(s -> (s.effect.slot == Effect.Slot.AURA && s.effect != aura)
                || (s.effect.slot == Effect.Slot.TRAIL && s.effect != trail));
        expiry = time + 25;
        Effect pulse = Effect.lookup(frame.pulse());
        if (pulse != null && (pulse.slot == Effect.Slot.ARRIVAL || pulse.slot == Effect.Slot.CAPTURE)
                && time >= nextPulse) {
            nextPulse = time + 15;
            for (int i = 0; i < (cap == 5 ? 3 : 8) && live.size() < cap; i++)
                live.add(new Spark(pulse, mc.player.position(), time, i));
        }
        if (frame.pulse().equals("clear")) reset(world);
    }

    private void tick(Minecraft mc) {
        time++;
        int cap = limit(mc);
        if (world != mc.level || cap == 0 || time >= expiry) {
            reset(mc.level);
            return;
        }
        Vec3 pos = mc.player.position();
        live.removeIf(s -> time - s.start >= 18 || s.origin.distanceToSqr(pos) > 16);
        while (live.size() > cap) live.removeFirst();
        int period = cap == 5 ? 10 : 5;
        if (aura != null && time % period == 0 && live.size() < cap)
            live.add(new Spark(aura, pos, time, sequence++));
        if (trail != null && last != null && time % period == 2 && live.size() < cap) {
            double d = last.distanceToSqr(pos);
            if (d > .0025 && d < 1 && mc.player.onGround())
                live.add(new Spark(trail, last, time, sequence++));
        }
        last = pos;
    }

    private void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (live.isEmpty() || world != mc.level || limit(mc) == 0 || ctx.consumers() == null) return;
        PoseStack stack = ctx.matrixStack();
        float delta = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Spark s : live) {
            Vec3 anchor = s.effect.slot == Effect.Slot.AURA ? mc.player.getPosition(delta) : s.origin;
            Effect.Mote m = s.effect.pose(s.seed, (time - s.start + delta) / 18.0);
            Vec3 v = anchor.add(m.x(), m.y(), m.z()).subtract(ctx.camera().getPosition());
            if (v.lengthSqr() < .72 || v.lengthSqr() > 100) continue;
            var buffer = ctx.consumers().getBuffer(RenderType.entityTranslucent(
                    ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", s.effect.texture())));
            stack.pushPose();
            stack.translate(v.x, v.y, v.z);
            stack.mulPose(ctx.camera().rotation());
            stack.scale(m.size(), m.size(), m.size());
            int color = ((int)(255 * m.alpha()) << 24) | 0xffffff;
            corner(buffer, stack.last(), 0, 1, color);
            corner(buffer, stack.last(), 1, 1, color);
            corner(buffer, stack.last(), 1, 0, color);
            corner(buffer, stack.last(), 0, 0, color);
            stack.popPose();
        }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose p, int u, int v, int color) {
        out.addVertex(p, u - .5f, .5f - v, 0).setColor(color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xb000b0).setNormal(p, 0, 0, 1);
    }
}
