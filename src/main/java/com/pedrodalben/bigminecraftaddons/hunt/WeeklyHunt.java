package com.pedrodalben.bigminecraftaddons.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Configured criteria evaluated against facts collected in the server's event handlers. */
record WeeklyHunt(String id, String name, Difficulty difficulty, int goal, Objective objective, Reward reward) {
    enum Difficulty implements StringRepresentable {
        COMMON, RARE, EPIC, LEGENDARY;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum Kind implements StringRepresentable {
        CAPTURE, VICTORY, RAID_WIN, EXPEDITION;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final Codec<WeeklyHunt> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.validate(id -> id.matches("[a-z0-9_-]{1,48}")
                    ? DataResult.success(id) : DataResult.error(() -> "Invalid hunt ID"))
                    .fieldOf("id").forGetter(WeeklyHunt::id),
            Codec.STRING.validate(name -> !name.isBlank() && name.length() <= 96 && name.chars().noneMatch(Character::isISOControl)
                    ? DataResult.success(name) : DataResult.error(() -> "Invalid hunt name"))
                    .fieldOf("name").forGetter(WeeklyHunt::name),
            StringRepresentable.fromEnum(Difficulty::values).fieldOf("difficulty").forGetter(WeeklyHunt::difficulty),
            Codec.intRange(1, 1000).fieldOf("goal").forGetter(WeeklyHunt::goal),
            Objective.CODEC.fieldOf("objective").forGetter(WeeklyHunt::objective),
            Reward.CODEC.fieldOf("reward").forGetter(WeeklyHunt::reward)
    ).apply(instance, WeeklyHunt::new));

    record Event(Kind kind, ResourceLocation species, Set<String> types, boolean shiny, float size, int perfectIvs,
                 int stars) {
        Event {
            types = Set.copyOf(types);
        }

        static Event activity(Kind kind, int stars) {
            return new Event(kind, null, Set.of(), false, 0, 0, stars);
        }
    }

    record Objective(Kind kind, Optional<ResourceLocation> species, Optional<String> type, boolean shiny,
                     float size, int perfectIvs, int stars, boolean distinct) {
        private static final Set<String> TYPES = Set.of("normal", "fire", "water", "grass", "electric", "ice", "fighting",
                "poison", "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
        static final Codec<Objective> CODEC = RecordCodecBuilder.<Objective>create(instance -> instance.group(
                StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(Objective::kind),
                ResourceLocation.CODEC.optionalFieldOf("species").forGetter(Objective::species),
                Codec.STRING.validate(value -> TYPES.contains(value) ? DataResult.success(value)
                        : DataResult.error(() -> "Unknown Pokémon type")).optionalFieldOf("type").forGetter(Objective::type),
                Codec.BOOL.optionalFieldOf("shiny", false).forGetter(Objective::shiny),
                Codec.floatRange(0, 5).optionalFieldOf("minimum_size", 0f).forGetter(Objective::size),
                Codec.intRange(0, 6).optionalFieldOf("perfect_ivs", 0).forGetter(Objective::perfectIvs),
                Codec.intRange(0, 7).optionalFieldOf("minimum_stars", 0).forGetter(Objective::stars),
                Codec.BOOL.optionalFieldOf("distinct_species", false).forGetter(Objective::distinct)
        ).apply(instance, Objective::new)).validate(objective -> {
            boolean captureOnly = objective.species.isPresent() || objective.type.isPresent() || objective.shiny
                    || objective.size > 0 || objective.perfectIvs > 0 || objective.distinct;
            if (captureOnly && objective.kind != Kind.CAPTURE || objective.stars > 0 && objective.kind != Kind.RAID_WIN) {
                return DataResult.error(() -> "Hunt filters do not match the event kind");
            }
            return DataResult.success(objective);
        });

        boolean matches(Event event) {
            return kind == event.kind && species.map(id -> id.equals(event.species)).orElse(true)
                    && type.map(event.types::contains).orElse(true) && (!shiny || event.shiny)
                    && event.size >= size && event.perfectIvs >= perfectIvs && event.stars >= stars;
        }
    }

    record Reward(Optional<ResourceLocation> item, int count, Optional<String> cosmetic, int coins) {
        Reward(ResourceLocation item, int count) {
            this(Optional.of(item), count, Optional.empty(), 0);
        }

        static final Codec<Reward> CODEC = RecordCodecBuilder.<Reward>create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Reward::item),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Reward::count),
                Codec.STRING.validate(name -> !name.isBlank() && name.length() <= 80
                        && name.chars().noneMatch(Character::isISOControl) ? DataResult.success(name)
                        : DataResult.error(() -> "Invalid cosmetic reward name"))
                        .optionalFieldOf("cosmetic").forGetter(Reward::cosmetic),
                Codec.intRange(1, 10_000_000).optionalFieldOf("coins").xmap(value -> value.orElse(0),
                        amount -> amount > 0 ? Optional.of(amount) : Optional.empty()).forGetter(Reward::coins)
        ).apply(instance, Reward::new)).validate(reward -> {
            int types = (reward.item.isPresent() ? 1 : 0) + (reward.cosmetic.isPresent() ? 1 : 0) + (reward.coins > 0 ? 1 : 0);
            return types == 1 ? DataResult.success(reward) : DataResult.error(() -> "A hunt reward needs one item, cosmetic or amount of coins");
        });
    }
}
