package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The hub can run without the server's optional mods. Never infer a win from a menu click. */
final class JourneyBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons/journey");
    private static final String API = "com.pedrodalben.bigbangessentials.api.";
    private static final String DUNGEON = "com.bigbangcraft.dungeon.DungeonApi";
    private static final boolean HAS_SAFARI = loaded("bigbangsafari");
    private static final boolean HAS_DUNGEON = loaded("bigbangdungeon");
    private static final boolean HAS_ESSENTIALS = loaded("bigbangessentials");
    private static final boolean HAS_GYMS = loaded("bigbanggyms");
    private static final Set<String> WARNED = new HashSet<>();

    private JourneyBridge() {}

    private static boolean loaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    private static void warn(String service, Throwable error) {
        if (WARNED.add(service)) LOGGER.warn("Could not reach {}. Check the installed API and season profile.", service, error);
    }

    static boolean inExpedition(ServerPlayer player) {
        if (HAS_SAFARI) {
            try {
                if ((boolean) Class.forName("com.bigbangcraft.safari.BigBangSafari").getMethod("inRun", ServerPlayer.class)
                        .invoke(null, player)) return true;
            } catch (ReflectiveOperationException | LinkageError error) {
                warn("BigBangSafari.inRun", error);
                return true;
            }
        }
        if (!HAS_DUNGEON) return false;
        try {
            return (boolean) Class.forName(DUNGEON).getMethod("isInExpedition", UUID.class)
                    .invoke(null, player.getUUID());
        } catch (ReflectiveOperationException | LinkageError error) {
            warn(DUNGEON, error);
            return true; // Never pay into an inventory that might be temporary.
        }
    }

    private static String rank(ServerPlayer player) {
        if (!HAS_ESSENTIALS) return "";
        try {
            Object provider = Class.forName(API + "rankup.RankupAPI").getMethod("get").invoke(null);
            Method current = Class.forName(API + "rankup.RankProgressionApi").getMethod("getCurrentRank", UUID.class);
            var definition = (Optional<?>) current.invoke(provider, player.getUUID());
            if (definition.isEmpty()) return "";
            Object value = definition.get();
            return (String) value.getClass().getMethod("id").invoke(value);
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("RankupAPI", error);
            return "";
        }
    }

    private static String gym(ServerPlayer player, String key) {
        if (!HAS_GYMS || !HAS_ESSENTIALS) return "";
        try {
            var get = Class.forName(API + "PlaceholderAPI").getMethod("getPlaceholderValue",
                    ServerPlayer.class, String.class, String.class);
            var value = (String) get.invoke(null, player, "bbg_" + key, "");
            return value == null || value.length() > 32 || value.contains("bbg_") ? "" : value;
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("GymsPlaceholders", error);
            return "";
        }
    }

    static String profile(ServerPlayer player) {
        String id = rank(player);
        String medals = gym(player, "medalhas");
        String elo = gym(player, "elo");
        StringBuilder profile = new StringBuilder();
        if (!id.isBlank() && id.length() <= 48) profile.append("Graduação ").append(id.replace('_', ' '));
        if (!medals.isBlank()) profile.append(profile.isEmpty() ? "" : "  •  ").append("Medalhas ").append(medals);
        if (!elo.isBlank()) profile.append(profile.isEmpty() ? "" : "  •  ").append("Elo ").append(elo);
        return player.getTags().contains("bbg_league_active") ? MissionPackets.LEAGUE_PROFILE + profile : profile.toString();
    }

    private static boolean teamHasClaims(ServerPlayer player) {
        if (!loaded("ftbchunks")) return false;
        String api = "dev.ftb.mods.ftbchunks.api.";
        try {
            Object chunks = Class.forName(api + "FTBChunksAPI").getMethod("api").invoke(null);
            var type = Class.forName(api + "FTBChunksAPI$API");
            if (!(boolean) type.getMethod("isManagerLoaded").invoke(chunks)) return false;
            Object manager = type.getMethod("getManager").invoke(chunks);
            Object data = Class.forName(api + "ClaimedChunkManager")
                    .getMethod("getOrCreateData", ServerPlayer.class).invoke(manager, player);
            var claimed = Class.forName(api + "ChunkTeamData").getMethod("getClaimedChunks").invoke(data);
            return claimed instanceof java.util.Collection<?> claims && !claims.isEmpty();
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("FTBChunksAPI", error);
            return false;
        }
    }

    private static boolean hasRankedResult(UUID id) {
        if (!loaded("mirrortrainers")) return false;
        try {
            var data = Class.forName("de.blackovergod.mirrortrainers.ranked.RankedData")
                    .getMethod("find", UUID.class).invoke(null, id);
            return data != null && (data.getClass().getField("wins").getInt(data) > 0
                    || data.getClass().getField("losses").getInt(data) > 0);
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("RankedData", error);
            return false;
        }
    }

    private static boolean wonInTower(UUID id) {
        if (!loaded("cobblemon_battle_tower")) return false;
        try {
            Object data = Class.forName("battle.tower.data.TowerDataManager")
                    .getMethod("getPlayerData", UUID.class).invoke(null, id);
            return data != null && (int) data.getClass().getMethod("getBestStreak").invoke(data) >= 3;
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("Battle Tower", error);
            return false;
        }
    }

    private static boolean inMonument(ServerPlayer player) {
        if (!loaded("legendarymonuments")) return false;
        var level = player.serverLevel();
        var pos = player.blockPosition();
        var structures = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var manager = level.structureManager();
        for (var structure : manager.getAllStructuresAt(pos).keySet()) {
            var key = structures.getKey(structure);
            if (key != null && key.getNamespace().equals("legendarymonuments")
                    && manager.getStructureAt(pos, structure).isValid()) return true;
        }
        return false;
    }

    // Reconcile durable records on open, including victories earned while the diary was closed.
    static void inspect(ServerPlayer player, MissionCatalog catalog, MissionState state) {
        sync(player, catalog, state);
        if (catalog.fixedById.containsKey("base") && !catalog.complete(state, "base") && teamHasClaims(player)) {
            Missions.recordMilestone(player, "base");
        }
        if (!catalog.complete(state, "ranked") && hasRankedResult(player.getUUID())) {
            Missions.recordMilestone(player, "ranked");
        }
        if (!catalog.complete(state, "torre") && wonInTower(player.getUUID())) {
            Missions.recordMilestone(player, "torre");
        }
        if (!catalog.complete(state, "monumento") && inMonument(player)) {
            Missions.recordMilestone(player, "monumento");
        }
        if (!catalog.complete(state, "cartas") && player.getInventory().items.stream().anyMatch(stack ->
                !stack.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())
                        .toString().equals("cobblemon-cards:booster_pack"))) {
            Missions.recordMilestone(player, "cartas");
        }
        if (HAS_GYMS && !catalog.complete(state, "medalha_local") && gym(player, "medalhas").matches("[1-9][0-9]*")) {
            Missions.recordMilestone(player, "medalha_local");
        }
        if (!HAS_DUNGEON || !catalog.complete(state, "insignia_agua") || inExpedition(player)) return;
        try {
            Method victories = Class.forName(DUNGEON).getMethod("victories", ServerPlayer.class, String.class, String.class);
            for (String grade : new String[]{"facil", "medio", "dificil", "impossivel"}) {
                String id = "farol_" + grade;
                if (!catalog.fixedById.containsKey(id) || catalog.complete(state, id)) continue;
                if ((int) victories.invoke(null, player, "farol", grade) < 1) break;
                Missions.recordMilestone(player, id);
            }
        } catch (ReflectiveOperationException | LinkageError error) {
            warn("DungeonApi.victories", error);
        }
    }

    // The Dungeon ledger is the sole issuer of the Farol key. recordBadge is idempotent.
    static void sync(ServerPlayer player, MissionCatalog catalog, MissionState state) {
        if (HAS_DUNGEON && catalog.complete(state, "insignia_agua") && !inExpedition(player)) {
            try {
                Class.forName(DUNGEON).getMethod("recordBadge", ServerPlayer.class, String.class)
                        .invoke(null, player, "agua");
            } catch (ReflectiveOperationException | LinkageError error) {
                warn("DungeonApi.recordBadge", error);
            }
        }
        // Essentials listens to advancement awards for the CURRENT step of its ladder.
        String target = switch (rank(player)) {
            case "iniciante" -> "aprendiz";
            case "aprendiz" -> "desafiante";
            case "desafiante" -> "veterano";
            case "veterano" -> "campeao";
            default -> "";
        };
        if (target.isEmpty() || !catalog.complete(state, "rank_" + target)) return;
        var holder = player.getServer().getAdvancements().get(BigMinecraftAddons.id("jornada/" + target));
        if (holder != null && !player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, "completo");
        }
    }
}
