package com.pedrodalben.bigminecraftaddons.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

record MissionDefinition(String id, String title, Objective objective, Reward reward,
                         String group, String hint, List<String> requires, int minimum) {
    MissionDefinition(String id, String title, Objective objective, Reward reward) {
        this(id, title, objective, reward, "fixed", "", List.of(), 0);
    }

    int threshold() {
        return minimum == 0 ? requires.size() : minimum;
    }

    static final int MAX_ID_LENGTH = 48;
    static final int MAX_TITLE_LENGTH = 120;
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_-]{1," + MAX_ID_LENGTH + "}");
    static final Codec<String> ID = Codec.STRING.validate(id -> VALID_ID.matcher(id).matches()
            ? DataResult.success(id)
            : DataResult.error(() -> "Invalid mission id '" + id + "'"));
    static final Codec<MissionDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ID.fieldOf("id").forGetter(MissionDefinition::id),
            Codec.STRING.validate(title -> !title.isBlank() && title.length() <= MAX_TITLE_LENGTH && title.lines().count() == 1
                    ? DataResult.success(title)
                    : DataResult.error(() -> "Title must be a single line of at most " + MAX_TITLE_LENGTH + " characters"))
                    .fieldOf("title").forGetter(MissionDefinition::title),
            Objective.CODEC.fieldOf("objective").forGetter(MissionDefinition::objective),
            Reward.CODEC.fieldOf("reward").forGetter(MissionDefinition::reward),
            ID.optionalFieldOf("group", "fixed").forGetter(MissionDefinition::group),
            Codec.string(0, 240).optionalFieldOf("hint", "").forGetter(MissionDefinition::hint),
            ID.listOf(0, 16).optionalFieldOf("requires", List.of()).forGetter(MissionDefinition::requires),
            Codec.intRange(0, 16).optionalFieldOf("minimum", 0).forGetter(MissionDefinition::minimum)
    ).apply(instance, MissionDefinition::new));

    enum Kind implements StringRepresentable {
        CAPTURE, BATTLE_WIN, EVOLVE, HATCH, TRADE, FISH, MEGA, LEVEL_UP, RAID_ENTER,
        OPEN_DIARY, PARTY, READ, MILESTONE, SIGNAL, RAID_WIN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum Opponent implements StringRepresentable {
        ANY, WILD, NPC, PLAYER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Objective(Kind type, int count, Optional<ResourceLocation> species, Optional<String> pokemonType,
                     Opponent opponent) {
        static final Codec<Objective> CODEC = RecordCodecBuilder.<Objective>create(instance -> instance.group(
                StringRepresentable.fromEnum(Kind::values).fieldOf("type").forGetter(Objective::type),
                Codec.intRange(1, 100_000).fieldOf("count").forGetter(Objective::count),
                ResourceLocation.CODEC.optionalFieldOf("species").forGetter(Objective::species),
                Codec.STRING.optionalFieldOf("pokemon_type").forGetter(Objective::pokemonType),
                StringRepresentable.fromEnum(Opponent::values).optionalFieldOf("opponent", Opponent.ANY)
                        .forGetter(Objective::opponent)
        ).apply(instance, Objective::new)).validate(Objective::validate);

        private static DataResult<Objective> validate(Objective objective) {
            if (objective.type != Kind.CAPTURE && (objective.species.isPresent() || objective.pokemonType.isPresent())) {
                return DataResult.error(() -> "species and pokemon_type apply to capture objectives");
            }
            if (objective.type != Kind.BATTLE_WIN && objective.opponent != Opponent.ANY) {
                return DataResult.error(() -> "opponent applies to battle_win objectives");
            }
            if (switch (objective.type) {
                case READ, SIGNAL, MILESTONE, PARTY, OPEN_DIARY -> objective.count != 1;
                default -> false;
            }) {
                return DataResult.error(() -> "Single-use objectives must have count 1");
            }
            return DataResult.success(objective);
        }
    }

    record Reward(ResourceLocation item, int count) {
        static final Codec<Reward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Reward::item),
                Codec.intRange(0, 64).fieldOf("count").forGetter(Reward::count)
        ).apply(instance, Reward::new));
    }
}
