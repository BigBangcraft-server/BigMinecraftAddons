package com.pedrodalben.bigminecraftaddons.mission;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

record MissionConfig(ZoneId timezone, LocalTime resetTime, List<MissionDefinition> fixed, List<MissionDefinition> daily,
                     int dailyRaidKeys) {
    MissionConfig(ZoneId zone, LocalTime time, List<MissionDefinition> fixed, List<MissionDefinition> daily) {
        this(zone, time, fixed, daily, 0);
    }

    static final int DAILY_COUNT = 3;
    static final int MAX_FIXED = 192;
    private static final Codec<ZoneId> ZONE = Codec.STRING.comapFlatMap(text -> parse(text, ZoneId::of), ZoneId::getId);
    private static final Codec<LocalTime> TIME = Codec.STRING.comapFlatMap(
            text -> parse(text, LocalTime::parse), LocalTime::toString);
    static final Codec<MissionConfig> CODEC = RecordCodecBuilder.<MissionConfig>create(instance -> instance.group(
            ZONE.fieldOf("timezone").forGetter(MissionConfig::timezone),
            TIME.fieldOf("reset_time").forGetter(MissionConfig::resetTime),
            MissionDefinition.CODEC.listOf(0, MAX_FIXED).optionalFieldOf("fixed", List.of()).forGetter(MissionConfig::fixed),
            MissionDefinition.CODEC.listOf(DAILY_COUNT, 256).fieldOf("daily").forGetter(MissionConfig::daily),
            Codec.intRange(0, 2).optionalFieldOf("daily_raid_keys", 0).forGetter(MissionConfig::dailyRaidKeys)
    ).apply(instance, MissionConfig::new)).validate(MissionConfig::validate);
    private static final String TEMPLATE = "/data/" + BigMinecraftAddons.MOD_ID + "/mission_defaults.json";

    static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(BigMinecraftAddons.MOD_ID).resolve("missions.json");
    }

    static MissionConfig load() throws IOException {
        Path file = path();
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            try (InputStream bundled = template()) {
                Files.copy(bundled, file);
            } catch (FileAlreadyExistsException ignored) {
                // Another process created the config while starting the server.
            }
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            return read(reader);
        } catch (JsonParseException error) {
            throw new IOException(error.getMessage(), error);
        }
    }

    static MissionConfig defaults() throws IOException {
        try (Reader reader = new InputStreamReader(template(), StandardCharsets.UTF_8)) {
            return read(reader);
        }
    }

    private static InputStream template() throws IOException {
        InputStream source = MissionConfig.class.getResourceAsStream(TEMPLATE);
        if (source == null) {
            throw new IOException("Missing bundled missions.json");
        }
        return source;
    }

    private static MissionConfig read(Reader source) throws IOException {
        try {
            var document = JsonParser.parseReader(source);
            if (document.equals(Legacy.DEFAULT)) {
                // Never overwrite an existing server configuration.
                return defaults();
            }
            MissionConfig config = CODEC.parse(JsonOps.INSTANCE, document)
                    .getOrThrow(IllegalArgumentException::new);
            for (MissionDefinition mission : Stream.concat(config.fixed.stream(), config.daily.stream()).toList()) {
                validateRegistryEntries(mission);
            }
            return config;
        } catch (IllegalArgumentException | JsonParseException error) {
            throw new IOException(error.getMessage(), error);
        }
    }

    private static class Legacy {
        static final com.google.gson.JsonElement DEFAULT = readOriginal();

        private static com.google.gson.JsonElement readOriginal() {
            try (var stream = MissionConfig.class.getResourceAsStream("/data/bigminecraftaddons/mission_v1.json")) {
                if (stream != null) {
                    try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                        return JsonParser.parseReader(reader);
                    }
                }
            } catch (IOException | JsonParseException ignored) {
                // The legacy template is optional.
            }
            return null;
        }
    }

    private static DataResult<MissionConfig> validate(MissionConfig config) {
        var ids = new HashSet<String>();
        for (MissionDefinition mission : Stream.concat(config.fixed.stream(), config.daily.stream()).toList()) {
            if (!ids.add(mission.id())) {
                return DataResult.error(() -> "Duplicate mission id '" + mission.id() + "'");
            }
        }
        // Ordering makes the dependency graph acyclic and allows a single pass for milestones.
        var earlier = new HashSet<String>();
        var groups = Set.of("intro", "league", "guide", "pokemon", "extras", "fixed");
        for (var mission : config.fixed) {
            if (!groups.contains(mission.group())) {
                return DataResult.error(() -> "Unknown mission group: " + mission.group());
            }
            var prerequisites = mission.requires();
            if (mission.minimum() > prerequisites.size() || !earlier.containsAll(prerequisites)
                    || new HashSet<>(prerequisites).size() != prerequisites.size()) {
                return DataResult.error(() -> "Expected distinct, earlier fixed prerequisites for " + mission.id());
            }
            boolean reading = mission.objective().type() == MissionDefinition.Kind.READ;
            if (reading != (mission.reward().count() == 0) || (reading && mission.hint().isBlank())) {
                return DataResult.error(() -> "Only a reading with a hint must have zero reward: " + mission.id());
            }
            if (mission.objective().type() == MissionDefinition.Kind.MILESTONE && prerequisites.isEmpty()) {
                return DataResult.error(() -> "Milestone needs prerequisites: " + mission.id());
            }
            // Client reading acknowledgments cannot unlock gameplay or rewards.
            if (!reading) earlier.add(mission.id());
        }
        var fixedOnly = Set.of(MissionDefinition.Kind.READ, MissionDefinition.Kind.MILESTONE,
                MissionDefinition.Kind.OPEN_DIARY, MissionDefinition.Kind.PARTY, MissionDefinition.Kind.SIGNAL);
        for (var mission : config.daily) {
            if (!mission.requires().isEmpty() || mission.minimum() != 0 || fixedOnly.contains(mission.objective().type())
                    || mission.reward().count() == 0) {
                return DataResult.error(() -> "Daily missions must be repeatable and independent: " + mission.id());
            }
        }
        for (MissionDefinition.Kind kind : List.of(MissionDefinition.Kind.CAPTURE, MissionDefinition.Kind.BATTLE_WIN)) {
            if (config.daily.stream().noneMatch(mission -> mission.objective().type() == kind)) {
                return DataResult.error(() -> "Daily pool needs a " + kind.getSerializedName() + " mission");
            }
        }
        return DataResult.success(config);
    }

    private static void validateRegistryEntries(MissionDefinition mission) {
        if (BuiltInRegistries.ITEM.get(mission.reward().item()) == Items.AIR) {
            throw new IllegalArgumentException(mission.id() + ": Unknown or empty reward item " + mission.reward().item());
        }
        mission.objective().species().ifPresent(id -> {
            if (PokemonSpecies.getByIdentifier(id) == null) {
                throw new IllegalArgumentException(mission.id() + ": Unknown Pokémon species " + id);
            }
        });
        mission.objective().pokemonType().ifPresent(type -> {
            if (ElementalTypes.get(type) == null) {
                throw new IllegalArgumentException(mission.id() + ": Unknown Pokémon type " + type);
            }
        });
    }

    private static <T> DataResult<T> parse(String text, Function<String, T> parser) {
        try {
            return DataResult.success(parser.apply(text));
        } catch (DateTimeException error) {
            return DataResult.error(error::getMessage);
        }
    }
}
