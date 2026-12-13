package com.pedrodalben.bigminecraftaddons.trainer;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

record AchievementCatalog(List<Definition> entries) {
    static final int MAX_ENTRIES = 96;
    private static final class Fields {
        static final Codec<String> ID = Codec.STRING.validate(value -> value.matches("[a-z0-9_-]{1,48}")
                ? DataResult.success(value) : DataResult.error(() -> "Invalid achievement ID"));
        static final Codec<String> CAPTION = Codec.STRING.validate(value -> !value.isBlank() && value.length() <= 80
                && value.chars().noneMatch(Character::isISOControl)
                ? DataResult.success(value) : DataResult.error(() -> "Invalid achievement caption"));
    }

    static final Codec<AchievementCatalog> CODEC = Definition.CODEC.listOf(0, MAX_ENTRIES)
            .validate(list -> {
                var ids = new HashSet<String>();
                for (Definition definition : list) {
                    if (!ids.add(definition.id())) return DataResult.error(() -> "Duplicate achievement " + definition.id());
                }
                return DataResult.success(list);
            }).xmap(AchievementCatalog::new, AchievementCatalog::entries).fieldOf("achievements").codec();
    static final AchievementCatalog EMPTY = new AchievementCatalog(List.of());

    AchievementCatalog {
        entries = List.copyOf(entries);
    }

    enum Metric implements StringRepresentable {
        CAPTURES, SHINIES, SPECIES, VICTORIES, EXPEDITIONS, RAIDS_WON, RAIDS_ENTERED,
        MONOTYPE_WINS, SHINY_PARTY, DUNGEON_GRADES, RANKED_STREAK, SEASONS, MARKET_SALES;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        int progress(TrainerProfile profile) {
            var statistics = profile.activity();
            var feats = profile.feats();
            return switch (this) {
                case CAPTURES -> statistics.count(TrainerActivity.Kind.CAPTURE);
                case SHINIES -> statistics.count(TrainerActivity.Kind.SHINY);
                case SPECIES -> statistics.species().size();
                case VICTORIES -> statistics.count(TrainerActivity.Kind.VICTORY);
                case EXPEDITIONS -> statistics.count(TrainerActivity.Kind.EXPEDITION);
                case RAIDS_WON -> statistics.count(TrainerActivity.Kind.RAID_WIN);
                case RAIDS_ENTERED -> statistics.count(TrainerActivity.Kind.RAID_ENTRY);
                case MONOTYPE_WINS -> feats.strongestType();
                case SHINY_PARTY -> feats.shinyParty();
                case DUNGEON_GRADES -> feats.dungeonGrades();
                case RANKED_STREAK -> feats.rankedStreak();
                case SEASONS -> feats.seasons();
                case MARKET_SALES -> feats.marketSales();
            };
        }
    }

    record Prize(Optional<ResourceLocation> item, int count, Optional<String> cosmetic) {
        static final Codec<Prize> CODEC = RecordCodecBuilder.<Prize>create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Prize::item),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Prize::count),
                Fields.CAPTION.optionalFieldOf("cosmetic").forGetter(Prize::cosmetic)
        ).apply(instance, Prize::new)).validate(prize -> prize.item().isPresent() != prize.cosmetic().isPresent()
                ? DataResult.success(prize) : DataResult.error(() -> "Each achievement reward needs one item or one cosmetic"));
    }

    record Definition(String id, String name, String title, Metric metric, int goal, int points, Optional<Prize> reward) {
        static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Fields.ID.fieldOf("id").forGetter(Definition::id),
                Fields.CAPTION.fieldOf("name").forGetter(Definition::name),
                Fields.CAPTION.fieldOf("title").forGetter(Definition::title),
                StringRepresentable.fromEnum(Metric::values).fieldOf("metric").forGetter(Definition::metric),
                Codec.intRange(1, 1_000_000).fieldOf("goal").forGetter(Definition::goal),
                Codec.intRange(0, 1000).optionalFieldOf("points", 10).forGetter(Definition::points),
                Prize.CODEC.optionalFieldOf("reward").forGetter(Definition::reward)
        ).apply(instance, Definition::new));

        int progress(TrainerProfile profile) {
            return metric.progress(profile);
        }

        boolean unlocked(TrainerProfile profile) {
            return profile.earned().contains(id) || profile.claimed().contains(id) || progress(profile) >= goal;
        }
    }

    Definition equipped(TrainerProfile profile) {
        return entries.stream().filter(definition -> definition.id().equals(profile.title()) && definition.unlocked(profile))
                .findFirst().orElse(null);
    }

    static AchievementCatalog load(Path file) throws IOException {
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            try (var template = template()) {
                Files.copy(template, file);
            }
        }
        if (Files.size(file) > 64 * 1024) throw new IOException("Achievements configuration exceeds 64 KiB");
        return decode(Files.readString(file));
    }

    static AchievementCatalog defaults() throws IOException {
        try (var reader = new InputStreamReader(template(), StandardCharsets.UTF_8)) {
            return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow(IllegalArgumentException::new);
        }
    }

    static AchievementCatalog decode(String json) {
        return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow(IllegalArgumentException::new);
    }

    private static java.io.InputStream template() throws IOException {
        var stream = AchievementCatalog.class.getResourceAsStream("/data/bigminecraftaddons/achievement_defaults.json");
        if (stream == null) throw new IOException("Missing achievements template");
        return stream;
    }
}
