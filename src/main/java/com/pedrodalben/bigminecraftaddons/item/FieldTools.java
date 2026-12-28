package com.pedrodalben.bigminecraftaddons.item;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.influence.SpawningInfluence;
import com.cobblemon.mod.common.api.spawning.position.SpawnablePosition;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.JsonOps;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.raid.RaidLocator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

public final class FieldTools {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons").resolve("field_items.json");
    private static final Path BOX_FILE = FILE.resolveSibling("mystery_box.json");
    static MysteryLoot boxes = MysteryLoot.LEGACY;
    private static final long INCENSE_MILLIS = Duration.ofMinutes(10).toMillis();
    private static final long AMULET_MILLIS = Duration.ofMinutes(10).toMillis();
    private static final long FISHING_MILLIS = Duration.ofMinutes(20).toMillis();
    private static final double RADAR_RANGE = 48;
    private static final AttachmentType<FieldPreferences> STATE = AttachmentRegistry.create(
            BigMinecraftAddons.id("field_preferences"), builder -> builder.persistent(FieldPreferences.CODEC).copyOnDeath());
    private static final ConcurrentHashMap<UUID, Incense> INCENSE = new ConcurrentHashMap<>();
    private static FieldOptions options = FieldOptions.DEFAULT;

    record Incense(String type, ResourceLocation dimension, long expires) {
        boolean applies(ResourceLocation candidate, long now) {
            return now < expires && dimension.equals(candidate);
        }

        float weight(float normal, String spawnType) {
            return type.equalsIgnoreCase(spawnType) ? normal * 1.5f : normal;
        }
    }

    private FieldTools() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try {
                boxes = MysteryLoot.read(BOX_FILE, true);
            } catch (IOException | RuntimeException error) {
                boxes = MysteryLoot.LEGACY;
                LoggerFactory.getLogger("bigminecraftaddons/items").error("Usando padrões para " + BOX_FILE, error);
            }
            try {
                options = read();
            } catch (IOException | RuntimeException error) {
                options = FieldOptions.DEFAULT;
                LoggerFactory.getLogger("bigminecraftaddons/items").warn("Invalid field item configuration", error);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> INCENSE.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> INCENSE.remove(handler.player.getUUID()));
        CobblemonEvents.POKEROD_CAST_PRE.subscribe(event -> {
            if (event.getBobber().getOwner() instanceof ServerPlayer player && !fishingAllowed(player, player.blockPosition())) {
                event.cancel();
                player.sendSystemMessage(text("fishing_required"));
            }
        });
        CobblemonEvents.BOBBER_SPAWN_POKEMON_PRE.subscribe(event -> {
            if (event.getBobber().getOwner() instanceof ServerPlayer player
                    && !fishingAllowed(player, event.getBobber().blockPosition())) event.cancel();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var config = Commands.literal("bmaitens").requires(source -> Modules.FIELD_ITEMS.enabled());
            config.then(Commands.literal("incenso").then(Commands.argument("tipo", StringArgumentType.word()).executes(context -> {
                var player = context.getSource().getPlayerOrException();
                String type = StringArgumentType.getString(context, "tipo").toLowerCase(Locale.ROOT);
                if (!FieldPreferences.TYPES.contains(type)) {
                    fail(player, "unknown_type");
                    return 0;
                }
                player.setAttached(STATE, preferences(player).incense(type));
                player.sendSystemMessage(text("incense_selected", type));
                return 1;
            })));
            config.then(Commands.literal("radar").then(Commands.argument("especie", StringArgumentType.word()).executes(context -> {
                var player = context.getSource().getPlayerOrException();
                String choice = StringArgumentType.getString(context, "especie").toLowerCase(Locale.ROOT);
                var id = ResourceLocation.tryParse(choice.contains(":") ? choice : "cobblemon:" + choice);
                var species = id == null ? null : PokemonSpecies.getByIdentifier(id);
                if (species == null) {
                    fail(player, "unknown_species");
                    return 0;
                }
                player.setAttached(STATE, preferences(player).radar(id));
                player.sendSystemMessage(text("radar_selected", species.getTranslatedName()));
                return 1;
            })));
            config.then(Commands.literal("iv").then(Commands.argument("atributo", StringArgumentType.word()).executes(context -> {
                var player = context.getSource().getPlayerOrException();
                String attribute = StringArgumentType.getString(context, "atributo");
                var stat = java.util.Arrays.stream(FieldPreferences.Iv.values())
                        .filter(value -> value.getSerializedName().equals(attribute)).findFirst();
                if (stat.isEmpty()) {
                    fail(player, "unknown_stat");
                    return 0;
                }
                player.setAttached(STATE, preferences(player).chooseIv(stat.orElseThrow()));
                player.sendSystemMessage(text("iv_selected", attribute));
                return 1;
            })));
            config.then(Commands.literal("reload").requires(source -> source.hasPermission(2)).executes(context -> {
                try {
                    var next = read();
                    var loot = MysteryLoot.read(BOX_FILE, false);
                    options = next;
                    boxes = loot;
                    context.getSource().sendSuccess(() -> text("reload"), false);
                    return 1;
                } catch (IOException | RuntimeException failure) {
                    context.getSource().sendFailure(Component.literal("field_items.json / mystery_box.json mantidos — " + failure.getMessage()));
                    return 0;
                }
            }));
            dispatcher.register(config);
        });
    }

    private static FieldOptions read() throws IOException {
        if (Files.notExists(FILE)) {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, "{}\n", java.nio.file.StandardOpenOption.CREATE_NEW);
        }
        if (Files.size(FILE) > 16 * 1024) throw new IOException("Field item configuration exceeds 16 KiB");
        return FieldOptions.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(FILE)))
                .getOrThrow(IllegalArgumentException::new);
    }

    static boolean incense(ServerPlayer player, ItemStack stack) {
        long now = System.currentTimeMillis();
        var id = player.getUUID();
        var current = INCENSE.get(id);
        if (current != null && current.expires > now) return fail(player, "already_active");
        String type = preferences(player).incenseType();
        if (!FieldPreferences.TYPES.contains(type)) return fail(player, "unknown_type");
        INCENSE.put(id, new Incense(type, player.level().dimension().location(), now + INCENSE_MILLIS));
        player.sendSystemMessage(text("incense_active", type));
        return true;
    }

    public static SpawningInfluence influence(UUID player) {
        return new SpawningInfluence() {
            @Override public float affectWeight(SpawnDetail detail, SpawnablePosition position, float normal) {
                var active = INCENSE.get(player);
                if (active == null || !active.applies(position.getWorld().dimension().location(), System.currentTimeMillis())
                        || !(detail instanceof PokemonSpawnDetail pokemon)) return normal;
                var properties = pokemon.getPokemon();
                String name = properties.getSpecies();
                if (name == null) return normal;
                var species = PokemonSpecies.getByName(name);
                if (species == null) {
                    var id = ResourceLocation.tryParse(name);
                    if (id != null) species = PokemonSpecies.getByIdentifier(id);
                }
                if (species == null) return normal;
                var form = properties.getForm() == null ? null : species.getFormByName(properties.getForm());
                if (form == null && !properties.getAspects().isEmpty()) form = species.getForm(properties.getAspects());
                var types = form == null ? species.getTypes() : form.getTypes();
                for (var type : types) {
                    var weight = active.weight(normal, type.getName());
                    if (weight != normal) return weight;
                }
                return normal;
            }
        };
    }

    static boolean amulet(ServerPlayer player, ItemStack stack) {
        var preferences = preferences(player);
        long now = System.currentTimeMillis();
        if (preferences.amuletUntil() > now) return fail(player, "already_active");
        player.setAttached(STATE, preferences.amulet(now + AMULET_MILLIS));
        player.sendSystemMessage(text("amulet_active"));
        return true;
    }

    public static ItemStack bonusReward(ServerPlayer player, ItemStack reward) {
        if (!Modules.FIELD_ITEMS.enabled()) return reward;
        var id = BuiltInRegistries.ITEM.getKey(reward.getItem());
        boolean eligible = id.getNamespace().equals("cobblemon")
                && (id.getPath().endsWith("_ball") && !id.getPath().equals("master_ball") || id.getPath().endsWith("_berry"));
        int base = reward.getCount();
        int count = FieldPreferences.bonusCount(eligible && preferences(player).amuletUntil() > System.currentTimeMillis(), base);
        return count == base ? reward : reward.copyWithCount(count);
    }

    static boolean radar(ServerPlayer player, ItemStack stack) {
        var species = preferences(player).radarSpecies();
        if (species.isEmpty()) return fail(player, "radar_missing");
        var spot = player.position();
        var target = player.serverLevel().getEntitiesOfClass(PokemonEntity.class, player.getBoundingBox().inflate(RADAR_RANGE, 28, RADAR_RANGE),
                pokemon -> pokemon.isAlive() && !pokemon.isInvisibleTo(player) && pokemon.getPokemon().getOwnerUUID() == null
                        && pokemon.distanceToSqr(player) <= RADAR_RANGE * RADAR_RANGE
                        && species.orElseThrow().equals(pokemon.getPokemon().getSpecies().getResourceIdentifier())).stream()
                .min(java.util.Comparator.comparingDouble(pokemon -> pokemon.distanceToSqr(player))).orElse(null);
        if (target == null) {
            player.getCooldowns().addCooldown(stack.getItem(), 60);
            return fail(player, "radar_empty");
        }
        player.displayClientMessage(text("bearing", target.getPokemon().getSpecies().getTranslatedName(),
                bearing(spot, target.position()), Math.round(player.distanceTo(target))), true);
        return true;
    }

    static boolean raidCompass(ServerPlayer player, ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("cobblemonraiddens")) return fail(player, "raids_missing");
        var target = RaidLocator.find(player);
        if (target.isEmpty()) {
            player.getCooldowns().addCooldown(stack.getItem(), 80);
            return fail(player, "raid_empty");
        }
        var point = target.orElseThrow();
        player.displayClientMessage(text("bearing", text("raid_found", point.stars()),
                bearing(player.position(), point.position()), Math.round(player.position().distanceTo(point.position()))), true);
        return true;
    }

    static Component bearing(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        if (Math.abs(dx) < 1 && Math.abs(dz) < 1) return text("here");
        double angle = Math.atan2(-dx, dz);
        int octant = Math.floorMod((int) Math.round(angle / (Math.PI / 4)), 8);
        return text(new String[]{"s","sw","w","nw","n","ne","e","se"}[octant]);
    }

    static boolean improveIv(ServerPlayer player, ItemStack stack) {
        if (BattleRegistry.getBattleByParticipatingPlayer(player) != null) return fail(player, "battle");
        var pokemon = Cobblemon.INSTANCE.getStorage().getParty(player).get(0);
        if (pokemon == null || !pokemon.belongsTo(player)) return fail(player, "no_pokemon");
        Stats stat = Stats.valueOf(preferences(player).iv().name());
        Integer present = pokemon.getIvs().get(stat);
        if (present == null || present < 0 || present >= 31) return fail(player, "iv_max");
        pokemon.setIV(stat, present + 1);
        player.sendSystemMessage(text("iv_done", stat.name(), present + 1));
        return true;
    }

    static boolean fishingPass(ServerPlayer player, ItemStack stack) {
        if (options.fishing().isEmpty()) return fail(player, "fishing_unconfigured");
        var preferences = preferences(player);
        long now = System.currentTimeMillis();
        if (preferences.fishingUntil() > now) return fail(player, "already_active");
        player.setAttached(STATE, preferences.fishing(now + FISHING_MILLIS));
        player.sendSystemMessage(text("fishing_active"));
        return true;
    }

    private static boolean fishingAllowed(ServerPlayer player, net.minecraft.core.BlockPos location) {
        if (!Modules.FIELD_ITEMS.enabled()) return true;
        return options.fishing().filter(zone -> zone.contains(player.level().dimension().location(), location)).isEmpty()
                || preferences(player).fishingUntil() > System.currentTimeMillis() && !player.isSpectator();
    }

    static boolean expeditionTicket(ServerPlayer player, ItemStack stack) {
        if (player.getUsedItemHand() != InteractionHand.MAIN_HAND
                || !FabricLoader.getInstance().isModLoaded("bigbangdungeon")) return fail(player, "ticket_unavailable");
        try {
            return (boolean) Class.forName("com.bigbangcraft.dungeon.DungeonApi")
                    .getMethod("redeemTicket", ServerPlayer.class, String.class)
                    .invoke(null, player, options.expeditionMap());
        } catch (ReflectiveOperationException | LinkageError failure) {
            LoggerFactory.getLogger("bigminecraftaddons/items").warn("Could not redeem expedition ticket", failure);
            return fail(player, "ticket_unavailable");
        }
    }

    private static FieldPreferences preferences(ServerPlayer player) {
        return player.getAttachedOrElse(STATE, FieldPreferences.EMPTY);
    }

    private static boolean fail(ServerPlayer player, String key) {
        player.displayClientMessage(text(key), true);
        return false;
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("message.bigminecraftaddons.field." + key, values);
    }
}
