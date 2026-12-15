package com.pedrodalben.bigminecraftaddons.radar;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RadarServer implements ModInitializer {
    private final RadarPolicy policy = new RadarPolicy();
    private final Map<UUID, Set<PokemonEntity>> tracked = new HashMap<>();
    private final Map<UUID, RadarFrame> sent = new HashMap<>();

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(RadarFrame.TYPE, RadarFrame.CODEC);
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof PokemonEntity pokemon) {
                tracked.computeIfAbsent(player.getUUID(), ignored -> new HashSet<>()).add(pokemon);
            }
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
            var entities = tracked.get(player.getUUID());
            if (entities != null) entities.remove(entity);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            sent.remove(handler.player.getUUID());
            sync(handler.player, System.currentTimeMillis());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            sent.remove(handler.player.getUUID());
            tracked.remove(handler.player.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            sent.clear();
            tracked.clear();
            policy.reset();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // Covers grants, revocations, forms changing in place and timed restrictions.
            if (server.getTickCount() % 10 == 0) refresh(server);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
            dispatcher.register(Commands.literal("bmaradar").requires(src -> src.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("dex").executes(ctx -> {
                    policy.reset();
                    return changed(ctx.getSource());
                }))
                .then(Commands.literal("bloquear").then(Commands.argument("minutos", IntegerArgumentType.integer(1, 1440))
                    .executes(ctx -> {
                        policy.hideAll(expiry(IntegerArgumentType.getInteger(ctx, "minutos")));
                        return changed(ctx.getSource());
                    })))
                .then(Commands.literal("ocultar").then(Commands.argument("especie", StringArgumentType.string())
                    .then(Commands.argument("minutos", IntegerArgumentType.integer(1, 1440))
                    .executes(ctx -> species(ctx.getSource(), StringArgumentType.getString(ctx, "especie"),
                            IntegerArgumentType.getInteger(ctx, "minutos"))))))
                .then(Commands.literal("liberar").then(Commands.argument("especie", StringArgumentType.string())
                    .executes(ctx -> species(ctx.getSource(), StringArgumentType.getString(ctx, "especie"), 0))))));
    }

    private static long expiry(int minutes) {
        return System.currentTimeMillis() + minutes * 60_000L;
    }

    private int species(CommandSourceStack source, String name, int minutes) {
        var species = PokemonSpecies.getByName(name);
        if (species == null) {
            source.sendFailure(Component.literal("Espécie desconhecida. Use o nome em inglês, por exemplo pikachu."));
            return 0;
        }
        var id = species.getResourceIdentifier();
        if (minutes == 0) policy.restore(id);
        else policy.hide(id, expiry(minutes));
        return changed(source);
    }

    private int changed(CommandSourceStack source) {
        refresh(source.getServer());
        return status(source);
    }

    private int status(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(policy.status(System.currentTimeMillis())), false);
        return 1;
    }

    private void refresh(MinecraftServer server) {
        long now = System.currentTimeMillis();
        policy.expire(now);
        for (var player : server.getPlayerList().getPlayers()) sync(player, now);
    }

    private void sync(ServerPlayer player, long now) {
        if (!ServerPlayNetworking.canSend(player, RadarFrame.TYPE)) return;
        var uuid = player.getUUID();
        var entities = tracked.get(uuid);
        Set<UUID> known = new HashSet<>(), unknown = new HashSet<>();
        if (entities != null && !entities.isEmpty()) {
            var dex = Cobblemon.INSTANCE.getPlayerDataManager().getPokedexData(player);
            entities.removeIf(entity -> entity.isRemoved() || entity.level() != player.level());
            for (var entity : entities) {
                if (known.size() + unknown.size() >= RadarFrame.LIMIT) break;
                ResourceLocation id = entity.getPokemon().getSpecies().getResourceIdentifier();
                switch (policy.resolve(id, dex.getHighestKnowledgeForSpecies(id), now)) {
                    case SPECIES -> known.add(entity.getUUID());
                    case UNKNOWN -> unknown.add(entity.getUUID());
                    case HIDDEN -> { }
                }
            }
        }
        var frame = new RadarFrame(known, unknown);
        if (!frame.equals(sent.get(uuid))) {
            ServerPlayNetworking.send(player, frame);
            sent.put(uuid, frame);
        }
    }
}
