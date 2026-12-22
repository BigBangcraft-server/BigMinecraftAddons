package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.tutorial.Tutorials;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class ServerMissionTrail {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, .68f, .04f), 1.65f);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(.06f, .56f, 1), 1.65f);
    private static final String RESOURCE = "/assets/bigminecraftaddons/porto.tsv";
    private final HashMap<UUID, Selection> selections = new HashMap<>();
    private final HashMap<UUID, MissionPackets.MapGuide> maps = new HashMap<>();
    private final java.util.HashSet<UUID> mapRefreshRequested = new java.util.HashSet<>();
    private PortoTrailMap map;
    private static final java.util.Map<String, String> PLACES = java.util.Map.of(
            "p01", "Praça dos Sinos", "p02", "Laboratório da Maré", "p03", "Centro Pokémon",
            "p05", "Mercado", "p08", "Estação de Expedições", "f01", "Farol", "g01", "Ginásio de Água");

    void reload() throws IOException {
        var file = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons/porto.tsv");
        if (Files.notExists(file)) {
            loadBundled();
        } else {
            try (var reader = Files.newBufferedReader(file)) {
                replace(PortoTrailMap.read(reader));
            }
        }
    }

    void loadBundled() throws IOException {
        try (var stream = ServerMissionTrail.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IOException("porto.tsv ausente no mod");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                replace(PortoTrailMap.read(reader));
            }
        }
    }

    private void replace(PortoTrailMap loaded) {
        map = loaded;
        selections.values().forEach(Selection::invalidateRoute);
    }

    void select(ServerPlayer player, String id) {
        if (id.isEmpty()) {
            // Keep the map snapshot/throttle; client focus invalidation hides the old route.
            selections.remove(player.getUUID());
            mapRefreshRequested.add(player.getUUID());
        } else if (id.matches("[a-z0-9_-]{1,48}") && ServerPlayNetworking.canSend(player, MissionPackets.TrailFocus.TYPE)) {
            selections.compute(player.getUUID(), (uuid, old) -> old != null && old.id.equals(id) ? old : new Selection(id));
            mapRefreshRequested.add(player.getUUID());
        }
    }

    void remove(UUID id) {
        selections.remove(id);
        maps.remove(id);
        mapRefreshRequested.remove(id);
    }

    void tick(ServerPlayer player, MissionCatalog catalog, MissionState state, String retry) {
        var selection = selections.get(player.getUUID());
        if (selection == null || !ServerPlayNetworking.canSend(player, MissionPackets.TrailFocus.TYPE)) return;
        var mission = catalog == null ? null : catalog.fixedById.get(selection.id);
        var target = map == null ? null : map.destination(selection.id);
        boolean leagueRetry = selection.id.equals(retry) && selection.id.matches("rota_5[0-4]");
        if (target == null || mission == null || mission.reward().count() == 0
                || !catalog.unlocked(state, mission) || (!leagueRetry && catalog.complete(state, mission.id()))
                || player.level().dimension() != Level.OVERWORLD || !player.isAlive() || player.isSpectator()
                || JourneyBridge.inExpedition(player)) {
            updateFocus(player, selection, null);
            return;
        }

        String guide = npc(selection.id);
        if (selection.id.equals("porto_dungeon") && Tutorials.needsFaroleiro(player)) {
            guide = "f03";
        }
        var live = guide.isEmpty() ? Optional.<PortoNpcLocations.Location>empty() : PortoNpcLocations.find(guide);
        if (live.isPresent() && !live.get().dimension().equals(player.level().dimension().location())) {
            updateFocus(player, selection, null);
            return;
        }

        Vec3 finish = live.isPresent() ? live.get().pos() : Vec3.atBottomCenterOf(target.finish());
        BlockPos finishBlock = BlockPos.containing(finish);
        updateFocus(player, selection, finishBlock);

        var start = player.blockPosition();
        if (start.getX() < 1800 || start.getX() > 2750 || start.getZ() < -2850 || start.getZ() > -2000) return;
        if (!finishBlock.equals(selection.finish) || !target.equals(selection.original)) {
            selection.finish = finishBlock;
            selection.original = target;
            selection.route = map.moved(target, finishBlock);
            selection.start = null;
        }
        int tick = player.getServer().getTickCount();
        var world = player.serverLevel();
        if (!start.equals(selection.start) || tick - selection.calculatedAt >= 60) {
            selection.start = start;
            selection.calculatedAt = tick;
            selection.path = map.route(world, start, selection.route);
        }

        var dust = mission.group().equals("intro") ? BLUE : GOLD;
        int lead = Math.floorMod(selection.pulse++, Math.clamp(selection.path.size(), 1, 14));
        for (int i = 0; i < Math.min(selection.path.size(), 14); i++) {
            var pos = selection.path.get(i);
            double height = map.particleHeight(world, pos);
            if (height < 0) break;
            double y = pos.getY() + height + .16;
            world.sendParticles(player, dust, false, pos.getX()+.5, y, pos.getZ()+.5, 1, 0, 0, 0, 0);
            if (i == lead) world.sendParticles(player, ParticleTypes.END_ROD, false,
                    pos.getX()+.5, y+.07, pos.getZ()+.5, 1, 0, 0, 0, 0);
        }
        if (player.distanceToSqr(finish) < 64 && world.hasChunkAt(finishBlock)) {
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI / 5 + tick * .03;
                world.sendParticles(player, dust, false, finish.x + Math.sin(angle), finish.y + .25,
                        finish.z + Math.cos(angle), 1, 0, 0, 0, 0);
            }
        }
    }

    /** Labels are independent of HUD pinning; routes follow supported pending objectives. */
    void tickMap(ServerPlayer player, boolean porto) {
        if (!ServerPlayNetworking.canSend(player, MissionPackets.MapGuide.TYPE)) return;
        var old = maps.get(player.getUUID());
        // At most one changed snapshot every three seconds; focus invalidation hides routes immediately.
        if (old != null && player.getServer().getTickCount() % 60 != 0) return;
        var start = player.blockPosition();
        boolean visible = porto && player.level().dimension() == Level.OVERWORLD
                && !JourneyBridge.inExpedition(player);
        boolean inPorto = start.getX() >= 1800 && start.getX() <= 2750 && start.getZ() >= -2850 && start.getZ() <= -2000;
        var places = new java.util.ArrayList<MissionPackets.Place>();
        if (visible) PLACES.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry ->
                PortoNpcLocations.find(entry.getKey()).filter(loc -> loc.dimension().equals(Level.OVERWORLD.location()))
                        .ifPresent(loc -> places.add(new MissionPackets.Place(entry.getKey(), entry.getValue(), BlockPos.containing(loc.pos())))));
        if (visible) PortoMapRoute.bridgeGuard(map).ifPresent(places::add);
        String objective = "";
        List<BlockPos> route = List.of();
        var selection = selections.get(player.getUUID());
        if (visible && inPorto && map != null && selection != null && !PortoMapRoute.title(selection.id).isEmpty()
                && selection.sent != null && selection.sent.pos().isPresent()) {
            var target = map.destination(selection.id);
            if (target != null) {
                objective = selection.id;
                route = map.mapRoute(player.serverLevel(), start, map.moved(target, selection.sent.pos().get()));
            }
        }
        var snapshot = new MissionPackets.MapGuide(objective, route, places);
        // A world/connection refresh can clear client state even when the coordinates did not change.
        boolean requested = mapRefreshRequested.remove(player.getUUID());
        if (requested || !snapshot.equals(old)) {
            ServerPlayNetworking.send(player, snapshot);
            maps.put(player.getUUID(), snapshot);
        }
    }

    private static void updateFocus(ServerPlayer player, Selection selection, BlockPos pos) {
        var focus = new MissionPackets.TrailFocus(selection.id, Optional.ofNullable(pos));
        if (!focus.equals(selection.sent)) {
            selection.sent = focus;
            ServerPlayNetworking.send(player, focus);
        }
        if (pos == null) selection.invalidateRoute();
    }

    private static String npc(String id) {
        return switch (id) {
            case "visita_inicial" -> "spawn";
            case "licenca_porto" -> "p02";
            case "safari", "porto_safari" -> "s01";
            case "mercado" -> "p09";
            case "cambio" -> "p04";
            default -> {
                if (id.startsWith("descoberta_")) yield id.substring(11);
                if (id.matches("porto_p0[1-9]")) yield id.substring(6);
                yield "";
            }
        };
    }

    private static final class Selection {
        final String id;
        MissionPackets.TrailFocus sent;
        BlockPos finish;
        BlockPos start;
        PortoTrailMap.Destination original;
        PortoTrailMap.Destination route;
        List<BlockPos> path = List.of();
        int pulse;
        int calculatedAt;

        Selection(String id) {
            this.id = id;
        }

        void invalidateRoute() {
            finish = null;
            start = null;
            path = List.of();
        }
    }
}
