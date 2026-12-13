package com.pedrodalben.bigminecraftaddons.season;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

record SeasonPlan(List<Community> community, List<Pass> passes) {
    static final int MAX_SEASONS = 16;
    private static final class Fields {
        private static final Codec<String> ID = Codec.STRING.validate(value -> value.matches("[a-z0-9_-]{1,40}")
                ? DataResult.success(value) : DataResult.error(() -> "Invalid season ID"));
        private static final Codec<String> NAME = Codec.STRING.validate(value -> !value.isBlank()
                && value.length() <= 80 && value.chars().noneMatch(Character::isISOControl)
                ? DataResult.success(value) : DataResult.error(() -> "Invalid season name"));
        private static final Codec<Instant> INSTANT = Codec.STRING.comapFlatMap(value -> {
            try {
                return DataResult.success(java.time.OffsetDateTime.parse(value).toInstant());
            } catch (java.time.DateTimeException failure) {
                return DataResult.error(() -> "Expected an ISO 8601 time with a UTC offset");
            }
        }, Instant::toString);
    }

    static final Codec<SeasonPlan> CODEC = RecordCodecBuilder.<SeasonPlan>create(instance -> instance.group(
            Community.CODEC.listOf(0, MAX_SEASONS).optionalFieldOf("community", List.of()).forGetter(SeasonPlan::community),
            Pass.CODEC.listOf(0, MAX_SEASONS).optionalFieldOf("passes", List.of()).forGetter(SeasonPlan::passes)
    ).apply(instance, SeasonPlan::new)).validate(plan -> {
        var ids = new HashSet<String>();
        for (var goal : plan.community) if (!ids.add(goal.id)) return DataResult.error(() -> "Duplicate season: " + goal.id);
        for (var pass : plan.passes) if (!ids.add(pass.id)) return DataResult.error(() -> "Duplicate season: " + pass.id);
        return DataResult.success(plan);
    });

    record Window(Instant starts, Instant ends, Instant claimUntil) {
        static final Codec<Window> CODEC = RecordCodecBuilder.<Window>create(instance -> instance.group(
                Fields.INSTANT.fieldOf("starts_at").forGetter(Window::starts),
                Fields.INSTANT.fieldOf("ends_at").forGetter(Window::ends),
                Fields.INSTANT.fieldOf("claim_until").forGetter(Window::claimUntil)
        ).apply(instance, Window::new)).validate(window -> window.starts.isBefore(window.ends)
                && !window.claimUntil.isBefore(window.ends) ? DataResult.success(window)
                : DataResult.error(() -> "Season dates must be ordered"));

        boolean scoring(Instant now) {
            return !now.isBefore(starts) && now.isBefore(ends);
        }

        boolean claiming(Instant now) {
            return !now.isBefore(starts) && now.isBefore(claimUntil);
        }
    }

    public enum Kind implements StringRepresentable {
        CAPTURE, VICTORY, EXPEDITION, RAID_WIN, MISSION, ACHIEVEMENT;
        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Stage(int required, Optional<ResourceLocation> item, int count, Optional<String> cosmetic) {
        static final Codec<Stage> CODEC = RecordCodecBuilder.<Stage>create(instance -> instance.group(
                Codec.intRange(1, 10_000_000).fieldOf("required").forGetter(Stage::required),
                ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Stage::item),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Stage::count),
                Fields.NAME.optionalFieldOf("cosmetic").forGetter(Stage::cosmetic)
        ).apply(instance, Stage::new)).validate(stage -> stage.item.isPresent() != stage.cosmetic.isPresent()
                ? DataResult.success(stage) : DataResult.error(() -> "A stage requires one item or cosmetic reward"));
    }

    record Community(String id, String name, Window window, Kind kind, Optional<String> pokemonType,
                     int goal, int minimum, List<Stage> stages) {
        private static final Codec<String> TYPE = Codec.STRING.validate(type -> java.util.Set.of(
                "normal","fire","water","grass","electric","ice","fighting","poison","ground","flying",
                "psychic","bug","rock","ghost","dragon","dark","steel","fairy").contains(type)
                ? DataResult.success(type) : DataResult.error(() -> "Unknown contribution type"));

        static final Codec<Community> CODEC = RecordCodecBuilder.<Community>create(instance -> instance.group(
                Fields.ID.fieldOf("id").forGetter(Community::id),
                Fields.NAME.fieldOf("name").forGetter(Community::name),
                Window.CODEC.fieldOf("period").forGetter(Community::window),
                StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(Community::kind),
                TYPE.optionalFieldOf("pokemon_type").forGetter(Community::pokemonType),
                Codec.intRange(1, 10_000_000).fieldOf("goal").forGetter(Community::goal),
                Codec.intRange(1, 1000).optionalFieldOf("minimum_contribution", 1).forGetter(Community::minimum),
                Stage.CODEC.listOf(1, 12).fieldOf("stages").forGetter(Community::stages)
        ).apply(instance, Community::new)).validate(goal -> {
            if (goal.pokemonType.isPresent() && goal.kind != Kind.CAPTURE || goal.minimum > goal.goal
                    || goal.stages.getLast().required != goal.goal || !ordered(goal.stages)) {
                return DataResult.error(() -> "Invalid community milestones for " + goal.id);
            }
            return DataResult.success(goal);
        });
    }

    record Pass(String id, String name, Window window, Map<Kind, Integer> experience, List<Stage> levels,
                List<Stage> cosmeticLevels) {
        static final Codec<Pass> CODEC = RecordCodecBuilder.<Pass>create(instance -> instance.group(
                Fields.ID.fieldOf("id").forGetter(Pass::id),
                Fields.NAME.fieldOf("name").forGetter(Pass::name),
                Window.CODEC.fieldOf("period").forGetter(Pass::window),
                Codec.unboundedMap(StringRepresentable.fromEnum(Kind::values), Codec.intRange(1, 1000))
                        .fieldOf("xp").forGetter(Pass::experience),
                Stage.CODEC.listOf(1, 50).fieldOf("levels").forGetter(Pass::levels),
                Stage.CODEC.listOf(0, 50).optionalFieldOf("cosmetic_levels", List.of()).forGetter(Pass::cosmeticLevels)
        ).apply(instance, Pass::new)).validate(pass -> {
            if (pass.experience.isEmpty() || !ordered(pass.levels) || !ordered(pass.cosmeticLevels)) {
                return DataResult.error(() -> "Pass needs XP sources and increasing thresholds");
            }
            int maximum = pass.levels.getLast().required;
            if (pass.cosmeticLevels.stream().anyMatch(stage -> stage.cosmetic.isEmpty() || stage.required > maximum)) {
                return DataResult.error(() -> "Cosmetic track requires cosmetic prizes within the pass XP range");
            }
            return DataResult.success(pass);
        });
    }

    static boolean ordered(List<Stage> stages) {
        int previous = 0;
        for (Stage stage : stages) {
            if (stage.required <= previous) return false;
            previous = stage.required;
        }
        return true;
    }
}
