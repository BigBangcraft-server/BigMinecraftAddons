package com.pedrodalben.bigminecraftaddons.hunt;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.season.SeasonProgression;
import com.pedrodalben.bigminecraftaddons.item.FieldTools;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

public final class WeeklyHunts {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons").resolve("weekly_hunts.json");
    private static final AttachmentType<HuntBoard> BOARD = AttachmentRegistry.create(
            BigMinecraftAddons.id("weekly_hunts"), builder -> builder.persistent(HuntBoard.CODEC).copyOnDeath());
    private static final DateTimeFormatter RESET = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.ROOT);
    private static final List<Stats> IV_STATS = List.of(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK,
            Stats.SPECIAL_DEFENCE, Stats.SPEED);
    private static WeeklyHunts active;
    private static final AttachmentType<Long> NEXT_CREDIT = AttachmentRegistry.create(BigMinecraftAddons.id("next_hunt_credit"));
    private final Set<UUID> pendingCredits = new HashSet<>();
    private final MinecraftServer server;
    private List<WeeklyHunt> catalog = List.of();
    private final Rotation savedRotation;

    private WeeklyHunts(MinecraftServer server) {
        this.server = server;
        savedRotation = server.overworld().getDataStorage()
                .computeIfAbsent(Rotation.FACTORY, "bigminecraftaddons_hunt_rotation");
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!Modules.WEEKLY_HUNTS.enabled()) return;
            active = new WeeklyHunts(server);
            try {
                active.catalog = load();
            } catch (IOException | RuntimeException failure) {
                LoggerFactory.getLogger("bigminecraftaddons/hunts").warn("Could not load weekly hunts", failure);
                try {
                    active.catalog = HuntCatalog.decode(template());
                } catch (IOException | RuntimeException invalidTemplate) {
                    LoggerFactory.getLogger("bigminecraftaddons/hunts").error("Invalid weekly hunt template", invalidTemplate);
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) active = null;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("pesquisas").executes(context -> {
                if (!Modules.WEEKLY_HUNTS.available(context.getSource())) return 0;
                if (active == null) return 0;
                active.open(context.getSource().getPlayerOrException());
                return 1;
            }));
            dispatcher.register(Commands.literal("bmahunts").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("reload").executes(context -> {
                        try {
                            if (active == null) return 0;
                            active.catalog = load();
                            context.getSource().sendSuccess(() -> text("reload"), false);
                            return 1;
                        } catch (IOException | RuntimeException failure) {
                            context.getSource().sendFailure(Component.literal(failure.getMessage()));
                            return 0;
                        }
                    })));
        });
    }

    private static List<WeeklyHunt> load() throws IOException {
        if (Files.notExists(FILE)) {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, template(), java.nio.file.StandardOpenOption.CREATE_NEW);
        }
        if (Files.size(FILE) > 128 * 1024) throw new IOException("Weekly hunt configuration exceeds 128 KiB");
        return HuntCatalog.decode(Files.readString(FILE));
    }

    private static String template() throws IOException {
        try (var stream = WeeklyHunts.class.getResourceAsStream("/data/bigminecraftaddons/weekly_hunt_defaults.json")) {
            if (stream == null) throw new IOException("Missing weekly hunt template");
            return new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private HuntBoard current(ServerPlayer player, Instant now) {
        long week = HuntBoard.weekOf(now);
        var old = player.getAttachedOrElse(BOARD, HuntBoard.EMPTY);
        if (old.week() >= week) return old;
        if (savedRotation.board.week() < week) {
            FabricLoader fabric = FabricLoader.getInstance();
            savedRotation.board = HuntCatalog.rotate(catalog, week, hunt ->
                    (hunt.reward().coins() == 0 || HuntEconomy.available()) && switch (hunt.objective().kind()) {
                case RAID_WIN -> fabric.isModLoaded("cobblemonraiddens");
                case EXPEDITION -> fabric.isModLoaded("bigbangdungeon");
                default -> true;
            });
            savedRotation.setDirty();
        }
        player.setAttached(BOARD, savedRotation.board);
        return savedRotation.board;
    }

    public static void capture(ServerPlayer player, Pokemon pokemon) {
        var types = new HashSet<String>();
        pokemon.getTypes().forEach(type -> types.add(type.getName().toLowerCase(Locale.ROOT)));
        int perfect = 0;
        for (var stat : IV_STATS) {
            if (Integer.valueOf(31).equals(pokemon.getIvs().get(stat))) perfect++;
        }
        observe(player, new WeeklyHunt.Event(WeeklyHunt.Kind.CAPTURE, pokemon.getSpecies().getResourceIdentifier(),
                types, pokemon.getShiny(), pokemon.getScaleModifier(), perfect, 0));
    }

    public static void victory(ServerPlayer player) {
        observe(player, WeeklyHunt.Event.activity(WeeklyHunt.Kind.VICTORY, 0));
    }

    public static void expeditionWon(ServerPlayer player) {
        observe(player, WeeklyHunt.Event.activity(WeeklyHunt.Kind.EXPEDITION, 0));
    }

    public static void raidWon(ServerPlayer player, int stars) {
        observe(player, WeeklyHunt.Event.activity(WeeklyHunt.Kind.RAID_WIN, stars));
    }

    private static void observe(ServerPlayer player, WeeklyHunt.Event event) {
        var service = active;
        if (service == null || !service.server.isSameThread() || !service.online(player)) return;
        var now = Instant.now();
        var current = service.current(player, now);
        if (current.week() != HuntBoard.weekOf(now)) return;
        var next = current.observe(event);
        if (next == current) return;
        player.setAttached(BOARD, next);
        for (int i = 0; i < next.entries().size(); i++) {
            var progress = next.entries().get(i);
            if (progress.ready() && !current.entries().get(i).ready()) {
                TrainerInbox.post(player, "reward", "hunt/" + next.week() + "/" + progress.hunt().id(),
                        progress.hunt().name());
            }
        }
    }

    private boolean online(ServerPlayer player) {
        return player.getServer() == server && server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    private void open(ServerPlayer player) {
        var board = current(player, Instant.now());
        var page = new ServerPage(player, "weekly_hunts", text("title"), () -> online(player));
        page.card(4, new ItemStack(Items.CLOCK), text("reset",
                RESET.format(HuntBoard.resetsAt(board.week()).atZone(HuntBoard.ZONE))), null, text("reset_zone"));
        int slot = 19;
        for (var entry : board.entries()) {
            var hunt = entry.hunt();
            var reward = hunt.reward();
            ItemStack icon = reward.item().map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id), reward.count()))
                    .orElseGet(() -> new ItemStack(reward.coins() > 0 ? Items.GOLD_NUGGET : Items.ITEM_FRAME));
            Component prize = reward.cosmetic().<Component>map(Component::literal)
                    .orElseGet(() -> reward.coins() > 0 ? text("coins", reward.coins())
                            : text("reward", reward.count(), icon.getHoverName()));
            page.card(slot, icon, Component.literal(hunt.name()),
                    entry.ready() ? () -> claim(player, board.week(), hunt.id()) : null,
                    text(hunt.difficulty().getSerializedName()), text("progress", entry.count(), hunt.goal()),
                    prize,
                    text(entry.claimed() ? "claimed" : entry.ready() ? "ready" : "pending"));
            slot += 2;
        }
        page.phone().open();
    }

    private void claim(ServerPlayer player, long week, String id) {
        var now = Instant.now();
        var board = current(player, now);
        var entry = board.pending(week, HuntBoard.weekOf(now), id);
        if (entry == null || !Missions.permanentInventoryAvailable(player)) {
            player.sendSystemMessage(text("unavailable"));
            return;
        }
        if (entry.hunt().reward().coins() > 0) {
            claimCoins(player, week, entry);
            return;
        }
        var next = board.claim(week, HuntBoard.weekOf(now), id, reward -> reward.item()
                .map(item -> Missions.tryDeliverItem(player,
                        FieldTools.bonusReward(player, new ItemStack(BuiltInRegistries.ITEM.get(item), reward.count()))))
                .orElseGet(() -> SeasonProgression.grantCosmetic(player, reward.cosmetic().orElseThrow())));
        if (next != board) player.setAttached(BOARD, next);
        player.sendSystemMessage(text(next == board ? "unavailable" : "claimed"));
        open(player);
    }

    private void claimCoins(ServerPlayer player, long week, HuntBoard.Entry entry) {
        var owner = player.getUUID();
        long now = System.nanoTime();
        var earliest = player.getAttached(NEXT_CREDIT);
        if (earliest != null && now - earliest < 0 || pendingCredits.contains(owner)) return;
        int attempt = entry.coinAttempt();
        if (!HuntEconomy.available() || attempt >= HuntBoard.Entry.MAX_ATTEMPTS) {
            player.sendSystemMessage(text("unavailable"));
            return;
        }
        pendingCredits.add(owner);
        player.setAttached(NEXT_CREDIT, now + TimeUnit.SECONDS.toNanos(3));
        var menu = player.containerMenu;
        var phone = PhoneMenus.currentOperationId(player);
        var id = entry.hunt().id();
        var request = HuntEconomy.credit(owner, entry.hunt().reward().coins(), HuntEconomy.key(week, id, owner, attempt));
        request.orTimeout(10, TimeUnit.SECONDS).whenComplete((result, failure) -> server.execute(() -> {
            pendingCredits.remove(owner);
            if (active != this || !online(player)) return;
            var current = player.getAttachedOrElse(BOARD, HuntBoard.EMPTY);
            if (failure != null) {
                player.sendSystemMessage(text("unavailable"));
                return;
            }
            var next = current.confirmCoins(week, id, attempt, result);
            if (next != current) player.setAttached(BOARD, next);
            player.sendSystemMessage(text(result == HuntEconomy.Result.CREDITED ? "claimed" : "unavailable"));
            boolean samePhone = phone == null ? PhoneMenus.currentOperationId(player) == null
                    : PhoneMenus.isCurrentOperation(player, phone);
            if (player.containerMenu == menu && samePhone) open(player);
        }));
    }

    private static final class Rotation extends SavedData {
        private static final Factory<Rotation> FACTORY = new Factory<>(Rotation::new, Rotation::load, null);
        private HuntBoard board = HuntBoard.EMPTY;

        private static Rotation load(CompoundTag nbt, HolderLookup.Provider lookup) {
            var rotation = new Rotation();
            if (nbt.contains("board")) rotation.board = HuntBoard.CODEC.parse(NbtOps.INSTANCE, nbt.get("board"))
                    .getOrThrow(IllegalArgumentException::new);
            return rotation;
        }

        @Override public CompoundTag save(CompoundTag nbt, HolderLookup.Provider lookup) {
            nbt.put("board", HuntBoard.CODEC.encodeStart(NbtOps.INSTANCE, board).getOrThrow());
            return nbt;
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.hunts." + key, args);
    }
}
