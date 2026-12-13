package com.pedrodalben.bigminecraftaddons.trainer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

record TrainerFeats(Map<String, Integer> monotypeWins, int shinyParty, int dungeonGrades,
                    int rankedStreak, int seasons, int marketSales) {
    private static final Set<String> TYPES = Set.of("normal", "fire", "water", "grass", "electric", "ice",
            "fighting", "poison", "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
    private static final Codec<String> TYPE = Codec.STRING.validate(type -> TYPES.contains(type)
            ? DataResult.success(type) : DataResult.error(() -> "Invalid Pokémon type"));
    private static final Codec<Integer> COUNT = Codec.intRange(0, TrainerActivity.MAX_COUNT);
    static final TrainerFeats EMPTY = new TrainerFeats(Map.of(), 0, 0, 0, 0, 0);
    static final Codec<TrainerFeats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(TYPE, COUNT).optionalFieldOf("monotype", Map.of()).forGetter(TrainerFeats::monotypeWins),
            Codec.intRange(0, 6).optionalFieldOf("shiny_party", 0).forGetter(TrainerFeats::shinyParty),
            COUNT.optionalFieldOf("dungeon_grades", 0).forGetter(TrainerFeats::dungeonGrades),
            COUNT.optionalFieldOf("ranked_streak", 0).forGetter(TrainerFeats::rankedStreak),
            COUNT.optionalFieldOf("seasons", 0).forGetter(TrainerFeats::seasons),
            COUNT.optionalFieldOf("market_sales", 0).forGetter(TrainerFeats::marketSales)
    ).apply(instance, TrainerFeats::new));

    TrainerFeats {
        monotypeWins = Map.copyOf(monotypeWins);
    }

    int strongestType() {
        return monotypeWins.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    TrainerFeats wonWith(Iterable<Set<String>> party) {
        var shared = new HashSet<>(TYPES);
        boolean any = false;
        for (var member : party) {
            any = true;
            shared.retainAll(member);
            if (shared.isEmpty()) return this;
        }
        if (!any) return this;
        var updated = new HashMap<>(monotypeWins);
        for (var type : shared) {
            updated.compute(type, (key, value) -> value == null ? 1 : Math.min(TrainerActivity.MAX_COUNT, value + 1));
        }
        return new TrainerFeats(updated, shinyParty, dungeonGrades, rankedStreak, seasons, marketSales);
    }

    TrainerFeats reconcile(int shiny, int grades, int streak, int participation, int sales) {
        return new TrainerFeats(monotypeWins, Math.max(shinyParty, Math.clamp(shiny, 0, 6)),
                high(dungeonGrades, grades), high(rankedStreak, streak), high(seasons, participation),
                high(marketSales, sales));
    }

    private static int high(int previous, int candidate) {
        return Math.max(previous, Math.min(candidate, TrainerActivity.MAX_COUNT));
    }
}
