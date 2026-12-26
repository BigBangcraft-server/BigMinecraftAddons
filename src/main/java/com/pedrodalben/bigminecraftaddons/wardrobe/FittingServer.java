package com.pedrodalben.bigminecraftaddons.wardrobe;

import com.cobblemon.mod.common.battles.BattleRegistry;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.ResourceLocation;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.pedrodalben.bigminecraftaddons.effects.EffectServer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FittingServer implements ModInitializer {
    // Persist preferences only. A saved ID can never grant ownership.
    private static final AttachmentType<Map<String, String>> CHOICE = AttachmentRegistry.create(
        ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "wardrobe_choices"),
        builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)).copyOnDeath());
    private final boolean multiplayer = Boolean.getBoolean("bigminecraftaddons.wardrobe.multiplayer");

    private static final class Session {
        Map<String, String> worn = Map.of();
        int next;
        boolean pending;
        ServerPlayer owner;
        long verifiedAt;
    }
    private final Map<UUID, Session> sessions = new HashMap<>();
    private Map<String, String> slots;

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(FittingFrame.TYPE, FittingFrame.CODEC);
        PayloadTypeRegistry.playS2C().register(AppearanceFrame.TYPE, AppearanceFrame.CODEC);
        if (!Boolean.getBoolean("bigminecraftaddons.wardrobe.preview")) return;
        try {
            slots = FittingRoom.catalog();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError missing) {
            org.slf4j.LoggerFactory.getLogger("bigminecraftaddons").warn("Provador indisponível", missing);
            return;
        }
        EffectServer.bind(p -> {
            Session s = sessions.get(p.getUUID());
            return s == null || s.worn.isEmpty() || BattleRegistry.getBattleByParticipatingPlayer(p) != null
                ? null : s.worn;
        });
        if (multiplayer) {
            bindHeadSelection();
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> restore(handler.player));
            var afterCopy = ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "after_wardrobe_copy");
            ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, afterCopy);
            ServerPlayerEvents.AFTER_RESPAWN.register(afterCopy, (old, player, alive) -> restore(player));
            EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
                if (entity instanceof ServerPlayer owner && viewer != owner) {
                    Session s = sessions.get(owner.getUUID());
                    if (s != null && !s.worn.isEmpty()) show(owner, viewer, s.worn);
                }
            });
            EntityTrackingEvents.STOP_TRACKING.register((entity, viewer) -> {
                if (entity instanceof ServerPlayer owner && viewer != owner) show(owner, viewer, Map.of());
            });
        }
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> sessions.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
            dispatcher.register(Commands.literal("bmcprovador")
                .requires(src -> src.getEntity() instanceof ServerPlayer p && supported(p))
                .executes(ctx -> request(ctx.getSource().getPlayerOrException(), ""))
                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx ->
                    request(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id"))))));
    }

    // Optional server bridge. Only a validated multiplayer session can supply a selection.
    private void bindHeadSelection() {
        try {
            var api = Class.forName("com.pedrodalben.bigbangessentials.economy.gems.shop.HeadSkillXp");
            java.util.function.Function<UUID, String> current = this::verifiedHead;
            if (!Boolean.getBoolean("bigbangessentials.gems.headXp.preview23")
                    || !Boolean.getBoolean("bigbangessentials.gems.headXp.enabled")) return;
            api.getMethod("bind", java.util.function.Function.class).invoke(null, current);
            // Stagger renewals so infrequent events do not always hit an expired snapshot.
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                if (server.getTickCount() % 20 != 0) return;
                long now = System.nanoTime();
                sessions.forEach((id, s) -> {
                    if (s.owner == null || s.pending || !s.worn.containsKey("head")) return;
                    if (now - s.verifiedAt < TimeUnit.SECONDS.toNanos(20 + Math.floorMod(id.hashCode(), 6))) return;
                    if (server.getPlayerList().getPlayer(id) == s.owner) request(s.owner, "", false);
                });
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            // A legacy Essentials still supports its existing fitting room.
        }
    }

    private String verifiedHead(UUID id) {
        Session s = sessions.get(id);
        if (s == null || s.pending || s.owner == null || !s.worn.containsKey("head")) return null;
        var player = s.owner;
        if (!player.server.isSameThread() || player.server.getPlayerList().getPlayer(id) != player
                || !supported(player)) return null;
        // Refresh on demand outside the tick thread. Discard XP eligibility while stale.
        if (System.nanoTime() - s.verifiedAt >= TimeUnit.SECONDS.toNanos(30)) {
            request(player, "", false);
            return null;
        }
        return s.worn.get("head");
    }

    private static void show(ServerPlayer owner, ServerPlayer viewer, Map<String, String> worn) {
        if (viewer.connection != null && ServerPlayNetworking.canSend(viewer, AppearanceFrame.TYPE))
            ServerPlayNetworking.send(viewer, AppearanceFrame.from(owner.getUUID(), worn));
    }

    private void publish(ServerPlayer player, Session session, Map<String, String> before) {
        if (!multiplayer) return;
        show(player, player, session.worn);
        // A private browse must not emit an observer packet, even for an empty collection.
        if (AppearanceFrame.from(player.getUUID(), before).equals(AppearanceFrame.from(player.getUUID(), session.worn))) return;
        for (var viewer : PlayerLookup.tracking(player))
            if (viewer != player) show(player, viewer, session.worn);
    }

    private void restore(ServerPlayer player) {
        Session old = sessions.remove(player.getUUID());
        if (!supported(player)) return;
        if (old != null && !old.worn.isEmpty()) publish(player, new Session(), old.worn);
        if (!player.getAttachedOrElse(CHOICE, Map.of()).isEmpty()) {
            // Silent restoration must not open the private menu.
            request(player, "", false);
        }
    }

    private boolean supported(ServerPlayer player) {
        return player.connection != null && ServerPlayNetworking.canSend(player, FittingFrame.TYPE)
            && (!multiplayer || ServerPlayNetworking.canSend(player, AppearanceFrame.TYPE));
    }

    private int request(ServerPlayer player, String toggle) {
        return request(player, toggle, true);
    }

    private int request(ServerPlayer player, String toggle, boolean open) {
        if (!supported(player) || !toggle.isEmpty() && !slots.containsKey(toggle)) return 0;
        var server = player.server;
        UUID id = player.getUUID();
        Session s = sessions.computeIfAbsent(id, key -> new Session());
        if (s.pending || server.getTickCount() < s.next) return 0;
        s.pending = true;
        s.owner = null;
        if (open) s.next = server.getTickCount() + 10;
        CompletableFuture.supplyAsync(() -> FittingRoom.receipts(id)).orTimeout(5, TimeUnit.SECONDS)
            .whenComplete((rights, error) -> server.execute(() -> {
                if (sessions.get(id) != s) return;
                s.pending = false;
                if (server.getPlayerList().getPlayer(id) != player || !supported(player)) return;
                var before = s.worn;
                if (rights == null || error != null) {
                    s.worn = Map.of();
                    publish(player, s, before);
                    if (!open) return;
                    ServerPlayNetworking.send(player, new FittingFrame(java.util.List.of()));
                    player.sendSystemMessage(Component.literal("Não foi possível consultar a coleção."));
                    return;
                }
                var previous = multiplayer ? player.getAttachedOrElse(CHOICE, Map.<String, String>of()) : s.worn;
                var room = FittingRoom.refresh(slots, rights, previous, toggle);
                s.worn = room.worn();
                s.owner = player;
                s.verifiedAt = System.nanoTime();
                if (multiplayer && !previous.equals(s.worn)) {
                    if (s.worn.isEmpty()) player.removeAttached(CHOICE);
                    else player.setAttached(CHOICE, s.worn);
                }
                publish(player, s, before);
                if (!open) return;
                var items = slots.keySet().stream().sorted().map(item ->
                    new FittingFrame.Item(item, room.owned().contains(item), s.worn.containsValue(item))).toList();
                ServerPlayNetworking.send(player, new FittingFrame(items));
            }));
        return 1;
    }
}
