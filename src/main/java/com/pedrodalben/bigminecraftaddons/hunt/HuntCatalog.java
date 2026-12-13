package com.pedrodalben.bigminecraftaddons.hunt;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

final class HuntCatalog {
    private HuntCatalog() {}

    static List<WeeklyHunt> decode(String json) {
        return WeeklyHunt.CODEC.listOf(0, 128).fieldOf("hunts").codec().validate(entries -> {
            var ids = new HashSet<String>();
            for (var hunt : entries) {
                if (!ids.add(hunt.id())) return DataResult.error(() -> "Duplicate hunt " + hunt.id());
                if (hunt.reward().item().filter(id -> BuiltInRegistries.ITEM.get(id) == Items.AIR).isPresent()) {
                    return DataResult.error(() -> "Unknown reward for " + hunt.id());
                }
            }
            return DataResult.success(List.copyOf(entries));
        }).parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow(IllegalArgumentException::new);
    }

    static HuntBoard rotate(List<WeeklyHunt> catalog, long week, Predicate<WeeklyHunt> supported) {
        var selected = new ArrayList<HuntBoard.Entry>();
        for (var difficulty : WeeklyHunt.Difficulty.values()) {
            var pool = catalog.stream().filter(hunt -> hunt.difficulty() == difficulty && supported.test(hunt)).toList();
            if (pool.isEmpty()) continue;
            int index = Math.floorMod(Math.floorDiv(week, 7) + difficulty.ordinal(), pool.size());
            selected.add(new HuntBoard.Entry(pool.get(index), 0, java.util.Set.of(), false));
        }
        return new HuntBoard(week, selected);
    }

}
