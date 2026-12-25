package com.pedrodalben.bigminecraftaddons.wings;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Optional server integrations. Resolve once, always read live state on the server thread.
 * A broken installed integration propagates to FlightZones, which denies flight until reload.
 */
final class ActivityGates {
    @FunctionalInterface
    interface Gate {
        boolean blocked(ServerPlayer player) throws ReflectiveOperationException;
    }

    private final List<Gate> gates = new ArrayList<>();

    ActivityGates() throws ReflectiveOperationException {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("bigbangessentials"))
            playerGate("com.pedrodalben.bigbangessentials.teleportation.CombatTracker", "isInCombat");
        var events = loader.getModContainer("bigbangeventos");
        if (events.isPresent() && !"0.4.0-SNAPSHOT".equals(
                events.get().getMetadata().getVersion().getFriendlyString())) {
            // The 0.4.0 core predates EventArena. Later versions also retain recovery locks.
            var arena = Class.forName("com.pedrodalben.bigbangeventos.fabric.arena.EventArena");
            var run = arena.getMethod("inRun", Player.class);
            gates.add(p -> denied(run.invoke(null, p)));
        }
        if (loader.isModLoaded("bigbanggyms")) {
            var hub = field(Class.forName("com.bigbangcraft.gyms.Hooks"), "hub");
            var local = field(hub.getType(), "local");
            var queued = method(local.getType(), "queued", UUID.class);
            gates.add(p -> {
                Object current = hub.get(null);
                return current == null || denied(queued.invoke(local.get(current), p.getUUID()));
            });
            playerGate("com.bigbangcraft.gyms.Hooks", "locked");
            playerGate("com.bigbangcraft.gyms.Hooks", "blockedTravel");
        }
        if (loader.isModLoaded("mirrortrainers")) {
            var ranked = "de.blackovergod.mirrortrainers.ranked.RankedManager";
            uuidGate(ranked, "inQueue");
            uuidGate(ranked, "inMatch");
        }
        if (loader.isModLoaded("bigbang_tournaments")) {
            String service = "com.bigbang_tournaments.service.";
            uuidGate(service + "TournamentBattleService", "isPlayerInBattleSession");
            var roster = Class.forName(service + "TournamentStateService")
                    .getMethod("isPartyLockedForTournament", MinecraftServer.class, UUID.class);
            gates.add(p -> denied(roster.invoke(null, p.server, p.getUUID())));
        }
        if (loader.isModLoaded("cobblemon_battle_tower")) {
            uuidGate("battle.tower.data.ActivePlayerTracker", "hasActiveSession");
            uuidGate("battle.tower.battle.BattleTowerManager", "hasActiveSession");
            uuidGate("battle.tower.battle.BattleTowerManager", "isPlayerInActiveBossEncounter");
        }
        if (loader.isModLoaded("cobblemonraiddens")) {
            var membership = Class.forName("com.necro.raid.dens.common.raids.helpers.RaidJoinHelper")
                    .getMethod("isParticipatingOrInQueue", Player.class, boolean.class);
            gates.add(p -> denied(membership.invoke(null, p, false)));
        }
        if (loader.isModLoaded("bigbangdungeon")) {
            uuidGate("com.bigbangcraft.dungeon.DungeonApi", "isInExpedition");
            // The public membership API excludes unregistered visitors to a loaded arena.
            var dungeon = Class.forName("com.bigbangcraft.dungeon.Dungeon");
            var live = field(dungeon, "live");
            var inside = method(dungeon, "inside", Level.class, BlockPos.class);
            gates.add(p -> denied(inside.invoke(live.get(null), p.level(), p.blockPosition())));
        }
        if (loader.isModLoaded("bigbangsafari")) {
            var safari = Class.forName("com.bigbangcraft.safari.BigBangSafari");
            var active = field(safari, "active");
            var config = field(safari, "config");
            var member = safari.getMethod("inRun", ServerPlayer.class);
            var inside = method(safari, "protectedArea", Level.class, Vec3.class);
            gates.add(p -> {
                Object service = active.get(null);
                return service == null || config.get(service) == null || denied(member.invoke(null, p))
                        || denied(inside.invoke(service, p.level(), p.position()));
            });
        }
        if (loader.isModLoaded("bigbangcobbleevents")) gates.add(worldEvent(loader));
    }

    boolean blocked(ServerPlayer p) throws ReflectiveOperationException {
        for (var gate : gates) if (gate.blocked(p)) return true;
        return false;
    }

    static boolean denied(Object value) {
        return !Boolean.FALSE.equals(value);
    }

    private void playerGate(String type, String name) throws ReflectiveOperationException {
        Method check = Class.forName(type).getMethod(name, ServerPlayer.class);
        gates.add(p -> denied(check.invoke(null, p)));
    }

    private void uuidGate(String type, String name) throws ReflectiveOperationException {
        Method check = Class.forName(type).getMethod(name, UUID.class);
        gates.add(p -> denied(check.invoke(null, p.getUUID())));
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        var result = type.getDeclaredField(name);
        result.setAccessible(true);
        return result;
    }

    private static Method method(Class<?> type, String name, Class<?>... args) throws ReflectiveOperationException {
        var result = type.getDeclaredMethod(name, args);
        result.setAccessible(true);
        return result;
    }

    // The 0.1.0 backend keeps a static WorldEvents service on its main entrypoint.
    // Do not fall back to that layout for unknown releases or an empty module list.
    static Object resolveWorldModule(Object mod, String version, String expected)
            throws ReflectiveOperationException {
        if ("0.1.0".equals(version)) {
            if (!java.lang.reflect.Modifier.isStatic(field(mod.getClass(), "events").getModifiers()))
                throw new NoSuchFieldException("Expected static WorldEvents on 0.1.0");
            return mod;
        }
        var modules = (List<?>) field(mod.getClass(), "modules").get(mod);
        return modules.stream().filter(m -> m.getClass().getName().equals(expected))
                .findFirst().orElseThrow();
    }

    // BigBangCobbleEvents uses its own journal outside BigBangEventos. It currently exposes
    // no public read API. Resolve the exact schema or deny. Never edit the journal.
    private static Gate worldEvent(FabricLoader loader) throws ReflectiveOperationException {
        String base = "br.com.bigbangcraft.cobbleevents.";
        var mod = loader.getEntrypointContainers("main", ModInitializer.class).stream()
                .filter(e -> e.getProvider().getMetadata().getId().equals("bigbangcobbleevents"))
                .findFirst().orElseThrow().getEntrypoint();
        var version = loader.getModContainer("bigbangcobbleevents").orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
        Object module = resolveWorldModule(mod, version, base + "WorldModule");
        var events = field(module.getClass(), "events");
        var service = events.getType();
        var faulted = field(service, "faulted");
        var journal = field(service, "journal");
        var active = method(journal.getType(), "active");
        var players = field(active.getReturnType(), "players");
        var profile = field(active.getReturnType(), "profile");
        var points = method(profile.getType(), "points");
        var near = method(service, "near", Entity.class, profile.getType(), Class.forName(base + "EventConfig$Point"));
        return p -> {
            Object state = events.get(module);
            if (state == null || faulted.getBoolean(state)) return true;
            var run = active.invoke(journal.get(state));
            if (run == null) return false;
            if (((Map<?, ?>) players.get(run)).containsKey(p.getUUID())) return true;
            var area = profile.get(run);
            var locations = (List<?>) points.invoke(area);
            if (locations.isEmpty()) return true;
            for (Object point : locations) if (denied(near.invoke(null, p, area, point))) return true;
            return false;
        };
    }
}
