package com.pedrodalben.bigminecraftaddons.effects;

import com.cobblemon.mod.common.api.events.CobblemonEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.level.ServerPlayer;
import static com.pedrodalben.bigminecraftaddons.effects.Effect.Slot.*;

public final class EffectServer implements ModInitializer {
    /** Server thread only. Null until receipt cache is ready or while effects are forbidden. */
    public interface Authority {
        Map<String, String> permittedSelections(ServerPlayer player);
    }
    private static final boolean OBSERVERS = Boolean.getBoolean("bigminecraftaddons.wardrobe.preview")
        && Boolean.getBoolean("bigminecraftaddons.wardrobe.multiplayer");
    private static Authority authority = player -> null;
    public static void bind(Authority source) { authority = java.util.Objects.requireNonNull(source); }

    private static final Map<UUID, Session> sessions = new HashMap<>();
    private static final class Session {
        final EffectTiming timing = new EffectTiming();
        int pulseUntil, refresh, nextObserver;
        boolean showing;
    }

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(ObservedEffect.TYPE, ObservedEffect.CODEC);
        PayloadTypeRegistry.playS2C().register(EffectFrame.TYPE, EffectFrame.CODEC);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> sessions.remove(handler.player.getUUID()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> arrived(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> arrived(p));
        CobblemonEvents.POKEMON_CAPTURED.subscribe(event -> {
            ServerPlayer p = event.getPlayer();
            if (p.getServer() != null) p.server.execute(() -> {
                if (p.server.getPlayerList().getPlayer(p.getUUID()) == p) update(p, true);
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) update(p, false);
        });
    }

    /** Also called after a successful same-level warp, never for position corrections. */
    public static void arrived(ServerPlayer p) {
        Session s = sessions.computeIfAbsent(p.getUUID(), id -> new Session());
        int now = p.server.getTickCount();
        s.timing.arrived(now);
        s.refresh = now;
    }

    private static String id(Map<String, String> selected, Effect.Slot slot) {
        if (selected == null) return "";
        Effect e = Effect.lookup(selected.get(slot.key()));
        return e != null && e.slot == slot ? e.id : "";
    }

    private static void update(ServerPlayer p, boolean capture) {
        Session s = sessions.get(p.getUUID());
        if (s == null) return;
        int now = p.server.getTickCount();
        if (!capture && now < s.refresh) return;
        s.refresh = now + 5;
        if (!ServerPlayNetworking.canSend(p, EffectFrame.TYPE)) return;
        Map<String, String> selected = null;
        if (p.isAlive() && !p.isSpectator() && !p.isInvisible()) {
            try { selected = authority.permittedSelections(p); }
            catch (RuntimeException unavailable) { /* fail closed */ }
        }
        String aura = id(selected, AURA), trail = id(selected, TRAIL), pulse = "";
        if (capture && s.timing.capture(now)) {
            pulse = id(selected, CAPTURE);
        } else if (!capture && selected != null && s.timing.consumeArrival(now)) {
            pulse = id(selected, ARRIVAL);
        }
        if (!pulse.isEmpty()) s.pulseUntil = now + 20;
        if (selected == null) s.pulseUntil = 0;
        boolean active = now < s.pulseUntil || !aura.isEmpty() || !trail.isEmpty();
        if (active || s.showing || !pulse.isEmpty()) {
            var visual = new EffectFrame(p.level().dimension().location(), aura, trail, active ? pulse : "clear");
            ServerPlayNetworking.send(p, visual);
            if (OBSERVERS && (now >= s.nextObserver || !pulse.isEmpty() || !active)) {
                s.nextObserver = now + 15;
                var event = new ObservedEffect(p.getUUID(), visual);
                for (var viewer : PlayerLookup.tracking(p)) {
                    if (viewer != p && viewer.distanceToSqr(p) <= 100 && ServerPlayNetworking.canSend(viewer, ObservedEffect.TYPE))
                        ServerPlayNetworking.send(viewer, event);
                }
            }
        }
        s.showing = active;
    }
}
