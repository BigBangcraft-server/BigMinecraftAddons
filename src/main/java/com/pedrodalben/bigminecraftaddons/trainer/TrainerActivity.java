package com.pedrodalben.bigminecraftaddons.trainer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Verified server activity, shared by trainer progression features. */
record TrainerActivity(Kind kind, UUID resultId, ResourceLocation species, boolean shiny) {
    enum Kind implements StringRepresentable {
        CAPTURE, SHINY, VICTORY, EXPEDITION, RAID_WIN, RAID_ENTRY;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final int DEDUP_WINDOW = 32;
    static final int MAX_SPECIES = 4096;
    static final int MAX_COUNT = 1_000_000_000;

    record Result(Kind kind, UUID id) {
        static final Codec<Result> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(Result::kind),
                UUIDUtil.CODEC.fieldOf("id").forGetter(Result::id)
        ).apply(instance, Result::new));
    }

    record Log(Map<Kind, Integer> counts, Set<ResourceLocation> species, List<Result> recent) {
        static final Log EMPTY = new Log(Map.of(), Set.of(), List.of());
        static final Codec<Log> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(StringRepresentable.fromEnum(Kind::values), Codec.intRange(0, MAX_COUNT))
                        .optionalFieldOf("counts", Map.of()).forGetter(Log::counts),
                ResourceLocation.CODEC.listOf(0, MAX_SPECIES).xmap(Set::copyOf, List::copyOf)
                        .optionalFieldOf("species", Set.of()).forGetter(Log::species),
                Result.CODEC.listOf(0, DEDUP_WINDOW).optionalFieldOf("recent", List.of()).forGetter(Log::recent)
        ).apply(instance, Log::new));

        Log {
            counts = Map.copyOf(counts);
            species = Set.copyOf(species);
            recent = List.copyOf(recent);
        }

        int count(Kind kind) {
            return counts.getOrDefault(kind, 0);
        }

        Log record(TrainerActivity activity) {
            var key = new Result(activity.kind, activity.resultId);
            if (recent.contains(key)) return this;
            var updated = new EnumMap<Kind, Integer>(Kind.class);
            updated.putAll(counts);
            increment(updated, activity.kind);
            if (activity.shiny && activity.kind == Kind.CAPTURE) increment(updated, Kind.SHINY);

            Set<ResourceLocation> distinct = species;
            if (activity.kind == Kind.CAPTURE && activity.species != null
                    && distinct.size() < MAX_SPECIES && !distinct.contains(activity.species)) {
                distinct = new HashSet<>(distinct);
                distinct.add(activity.species);
            }
            var history = new ArrayList<>(recent);
            if (history.size() == DEDUP_WINDOW) history.removeFirst();
            history.add(key);
            return new Log(updated, distinct, history);
        }

        private static void increment(Map<Kind, Integer> counts, Kind kind) {
            counts.compute(kind, (key, value) -> value == null ? 1 : Math.min(MAX_COUNT, value + 1));
        }
    }
}
