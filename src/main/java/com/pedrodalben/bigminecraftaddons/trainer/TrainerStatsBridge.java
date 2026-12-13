package com.pedrodalben.bigminecraftaddons.trainer;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.LoggerFactory;

final class TrainerStatsBridge {
    private static final List<String> FAROL_GRADES = List.of("facil", "medio", "dificil", "impossivel");
    private static final Method DUNGEON_VICTORIES = method("bigbangdungeon", "com.bigbangcraft.dungeon.DungeonApi",
            "victories", ServerPlayer.class, String.class, String.class);
    private static final Method RANKED_PLAYER = method("mirrortrainers", "de.blackovergod.mirrortrainers.ranked.RankedData",
            "find", UUID.class);
    private static final String MARKET = "com.pedrodalben.bigbangessentials.pokemarket.PokeMarketManager";
    private static final Method MARKET_SUM = method("bigbangessentials", MARKET, "completedSales", UUID.class);

    private TrainerStatsBridge() {}

    static int dungeonGrades(ServerPlayer player) {
        if (DUNGEON_VICTORIES == null) return 0;
        try {
            int won = 0;
            for (var grade : FAROL_GRADES) {
                if ((int) DUNGEON_VICTORIES.invoke(null, player, "farol", grade) > 0) won++;
            }
            return won;
        } catch (ReflectiveOperationException | LinkageError failure) {
            log("DungeonApi", failure);
            return 0;
        }
    }

    static int rankedStreak(ServerPlayer player) {
        if (RANKED_PLAYER == null) return 0;
        try {
            var scores = RANKED_PLAYER.invoke(null, player.getUUID());
            return scores == null ? 0 : scores.getClass().getField("bestStreak").getInt(scores);
        } catch (ReflectiveOperationException | LinkageError failure) {
            log("RankedData", failure);
            return 0;
        }
    }

    static CompletableFuture<?> marketSales(UUID owner) {
        if (MARKET_SUM == null) return null;
        try {
            return (CompletableFuture<?>) MARKET_SUM.invoke(null, owner);
        } catch (ReflectiveOperationException | LinkageError failure) {
            log("PokéMarket", failure);
            return null;
        }
    }

    private static Method method(String mod, String name, String member, Class<?>... parameters) {
        if (!FabricLoader.getInstance().isModLoaded(mod)) return null;
        try {
            var type = Class.forName(name, false, TrainerStatsBridge.class.getClassLoader());
            return type.getMethod(member, parameters);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            log(mod, unavailable);
            return null;
        }
    }

    private static void log(String provider, Throwable error) {
        LoggerFactory.getLogger("bigminecraftaddons/trainers").debug("Could not read statistics from {}", provider, error);
    }
}
