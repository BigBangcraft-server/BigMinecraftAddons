package com.pedrodalben.bigminecraftaddons.wardrobe;

import com.cobblemon.mod.common.battles.BattleRegistry;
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
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FittingServer implements ModInitializer {
    private static final class Session {
        Map<String, String> worn = Map.of();
        int next;
        boolean pending;
    }
    private final Map<UUID, Session> sessions = new HashMap<>();
    private Map<String, String> slots;

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(FittingFrame.TYPE, FittingFrame.CODEC);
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
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> sessions.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
            dispatcher.register(Commands.literal("bmcprovador")
                .requires(src -> src.getEntity() instanceof ServerPlayer p && supported(p))
                .executes(ctx -> request(ctx.getSource().getPlayerOrException(), ""))
                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx ->
                    request(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id"))))));
    }

    private static boolean supported(ServerPlayer player) {
        return player.connection != null && ServerPlayNetworking.canSend(player, FittingFrame.TYPE);
    }

    private int request(ServerPlayer player, String toggle) {
        if (!supported(player) || !toggle.isEmpty() && !slots.containsKey(toggle)) return 0;
        var server = player.server;
        UUID id = player.getUUID();
        Session s = sessions.computeIfAbsent(id, key -> new Session());
        if (s.pending || server.getTickCount() < s.next) return 0;
        s.pending = true;
        s.next = server.getTickCount() + 10;
        CompletableFuture.supplyAsync(() -> FittingRoom.receipts(id)).orTimeout(5, TimeUnit.SECONDS)
            .whenComplete((rights, error) -> server.execute(() -> {
                if (sessions.get(id) != s) return;
                s.pending = false;
                if (server.getPlayerList().getPlayer(id) != player || !supported(player)) return;
                if (rights == null || error != null) {
                    s.worn = Map.of();
                    ServerPlayNetworking.send(player, new FittingFrame(java.util.List.of()));
                    player.sendSystemMessage(Component.literal("Não foi possível consultar a coleção."));
                    return;
                }
                var room = FittingRoom.refresh(slots, rights, s.worn, toggle);
                s.worn = room.worn();
                var items = slots.keySet().stream().sorted().map(item ->
                    new FittingFrame.Item(item, room.owned().contains(item), s.worn.containsValue(item))).toList();
                ServerPlayNetworking.send(player, new FittingFrame(items));
            }));
        return 1;
    }
}
