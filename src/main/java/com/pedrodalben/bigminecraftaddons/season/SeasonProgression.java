package com.pedrodalben.bigminecraftaddons.season;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.event.EventCalendar;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.LoggerFactory;

public final class SeasonProgression {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons").resolve("seasons.json");
    private static final AttachmentType<PlayerSeasonState> ACCOUNT = AttachmentRegistry.create(
            BigMinecraftAddons.id("season_account"), builder -> builder.persistent(PlayerSeasonState.CODEC).copyOnDeath());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm", Locale.ROOT)
            .withZone(ZoneId.of("America/Sao_Paulo"));
    private static final int PER_PAGE = 27;
    private static SeasonProgression active;
    private final MinecraftServer server;
    private final Goals saved;
    private SeasonPlan plan = new SeasonPlan(List.of(), List.of());

    private SeasonProgression(MinecraftServer server) {
        this.server = server;
        saved = server.overworld().getDataStorage().computeIfAbsent(Goals.FACTORY, "bigminecraftaddons_community");
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            active = new SeasonProgression(server);
            try {
                active.load();
            } catch (IOException | RuntimeException failure) {
                LoggerFactory.getLogger("bigminecraftaddons/seasons").warn("Could not load the season plan", failure);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) active = null;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("comunidade").executes(context -> {
                if (!Modules.COMMUNITY.available(context.getSource())) return 0;
                if (active == null) return 0;
                active.menu(context.getSource().getPlayerOrException(), true);
                return 1;
            }));
            dispatcher.register(Commands.literal("passe").executes(context -> {
                if (!Modules.SEASON_PASS.available(context.getSource())) return 0;
                if (active == null) return 0;
                active.menu(context.getSource().getPlayerOrException(), false);
                return 1;
            }));
            dispatcher.register(Commands.literal("bmaseasons").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("reload").executes(context -> {
                        try {
                            if (active == null) return 0;
                            active.load();
                            context.getSource().sendSuccess(() -> text("reload"), false);
                            return 1;
                        } catch (IOException | RuntimeException failure) {
                            context.getSource().sendFailure(Component.literal(failure.getMessage()));
                            return 0;
                        }
                    })));
        });
    }

    private void load() throws IOException {
        if (Files.notExists(FILE)) {
            Files.createDirectories(FILE.getParent());
            try (var template = SeasonProgression.class.getResourceAsStream("/data/bigminecraftaddons/season_defaults.json")) {
                if (template == null) throw new IOException("Missing season template");
                Files.copy(template, FILE);
            }
        }
        if (Files.size(FILE) > 384 * 1024) throw new IOException("Season configuration exceeds 384 KiB");
        var next = SeasonPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(FILE)))
                .getOrThrow(IllegalArgumentException::new);
        for (var goal : next.community()) validateRewards(goal.stages());
        for (var pass : next.passes()) validateRewards(pass.levels());
        plan = next;
    }

    private static void validateRewards(List<SeasonPlan.Stage> rewards) {
        for (var reward : rewards) {
            if (reward.item().isPresent() && BuiltInRegistries.ITEM.get(reward.item().orElseThrow()) == Items.AIR) {
                throw new IllegalArgumentException("Invalid reward item " + reward.item().orElseThrow());
            }
        }
    }

    public static void capture(ServerPlayer player, Iterable<com.cobblemon.mod.common.api.types.ElementalType> types) {
        var names = new HashSet<String>();
        types.forEach(type -> names.add(type.getName().toLowerCase(Locale.ROOT)));
        observe(player, SeasonPlan.Kind.CAPTURE, names);
    }

    public static void victory(ServerPlayer player) {
        observe(player, SeasonPlan.Kind.VICTORY, Set.of());
    }

    public static void expedition(ServerPlayer player) {
        observe(player, SeasonPlan.Kind.EXPEDITION, Set.of());
    }

    public static void raid(ServerPlayer player) {
        observe(player, SeasonPlan.Kind.RAID_WIN, Set.of());
    }

    public static void achievement(ServerPlayer player) {
        observe(player, SeasonPlan.Kind.ACHIEVEMENT, Set.of());
    }

    public static void mission(ServerPlayer player) {
        observe(player, SeasonPlan.Kind.MISSION, Set.of());
    }

    private static void observe(ServerPlayer player, SeasonPlan.Kind kind, Set<String> types) {
        var service = active;
        if (service == null || player.getServer() != service.server || !service.server.isSameThread()
                || service.server.getPlayerList().getPlayer(player.getUUID()) != player) return;
        service.score(player, Instant.now(), kind, types);
    }

    private void score(ServerPlayer player, Instant now, SeasonPlan.Kind kind, Set<String> types) {
        var id = player.getUUID();
        for (var goal : plan.community()) {
            if (!Modules.COMMUNITY.enabled() || goal.kind() != kind || !goal.window().scoring(now)
                    || goal.pokemonType().map(type -> !types.contains(type)).orElse(false)) continue;
            var tally = saved.goals.computeIfAbsent(key(goal.id(), goal.window()), ignored -> new CommunityProgress());
            if (tally.contribute(id)) {
                saved.setDirty();
                if (tally.total() == goal.goal()) EventCalendar.communityGoalReached(server, goal.id());
            }
        }
        var state = account(player);
        var updated = state;
        for (var pass : plan.passes()) {
            int points = pass.experience().getOrDefault(kind, 0);
            if (!Modules.SEASON_PASS.enabled() || points == 0 || !pass.window().scoring(now)) continue;
            String key = key(pass.id(), pass.window());
            var progress = updated.at(key, false);
            int xp = Math.min(pass.levels().getLast().required(), progress.xp() + points);
            if (xp > progress.xp()) updated = updated.update(key, false,
                    progress.withXp(xp), null);
        }
        if (updated != state) player.setAttached(ACCOUNT, updated);
    }

    private void menu(ServerPlayer player, boolean community) {
        var loaded = plan;
        var page = new ServerPage(player, "season_catalog", text(community ? "community" : "pass"), () -> loaded == plan);
        if (community) {
            for (int i = 0; i < plan.community().size(); i++) {
                var goal = plan.community().get(i);
                page.card(9 + i, new ItemStack(Items.BELL), Component.literal(goal.name()),
                        () -> community(player, goal), text("ends", DATE.format(goal.window().ends())));
            }
        } else {
            page.card(4, new ItemStack(Items.ITEM_FRAME), text("cosmetics"), () -> cosmetics(player, 0));
            for (int i = 0; i < plan.passes().size(); i++) {
                var pass = plan.passes().get(i);
                page.card(9 + i, new ItemStack(Items.BOOK), Component.literal(pass.name()),
                        () -> pass(player, pass, 0, false), text("ends", DATE.format(pass.window().ends())));
            }
        }
        page.phone().open();
    }

    private void community(ServerPlayer player, SeasonPlan.Community goal) {
        var loaded = plan;
        if (!loaded.community().contains(goal)) return;
        var key = key(goal.id(), goal.window());
        var tally = saved.goals.get(key);
        if (tally == null) tally = new CommunityProgress();
        var stats = tally;
        var record = account(player).at(key, true);
        var page = new ServerPage(player, "community_goal", Component.literal(goal.name()), () -> loaded == plan);
        page.card(4, new ItemStack(Items.COMPASS), text("total", stats.total(), goal.goal()), null,
                text("personal", stats.count(player.getUUID()), stats.place(player.getUUID())),
                text("minimum", goal.minimum()), text("ends", DATE.format(goal.window().ends())),
                text("claim_until", DATE.format(goal.window().claimUntil())));
        for (int i = 0; i < goal.stages().size(); i++) {
            final int stage = i;
            var reward = goal.stages().get(i);
            var ready = goal.window().claiming(Instant.now()) && stats.eligible(player.getUUID(), reward.required(), goal.minimum());
            rewardCard(page, 9 + i, reward, record.claimed(i), ready, () -> {
                var current = saved.goals.get(key);
                if (current != null) {
                    claim(player, key, true, false, goal.window(), stage, reward,
                            current.eligible(player.getUUID(), reward.required(), goal.minimum()));
                }
                community(player, goal);
            });
        }
        page.back(() -> menu(player, true)).phone().open();
    }

    private void pass(ServerPlayer player, SeasonPlan.Pass pass, int index, boolean bonus) {
        var loaded = plan;
        if (!loaded.passes().contains(pass)) return;
        String key = key(pass.id(), pass.window());
        var progress = account(player).at(key, false);
        var stages = bonus ? pass.cosmeticLevels() : pass.levels();
        if (stages.isEmpty()) return;
        var title = bonus ? text("cosmetic_track") : Component.literal(pass.name());
        var page = new ServerPage(player, "season_pass", title, () -> loaded == plan);
        int level = (int) stages.stream().filter(stage -> stage.required() <= progress.xp()).count();
        int first = index * PER_PAGE;
        int end = Math.min(first + PER_PAGE, stages.size());
        long newlyUnlocked = progress.unseen(first, end, level, bonus);
        page.card(4, new ItemStack(Items.EXPERIENCE_BOTTLE), text("level", level, stages.size()), null,
                text("xp", progress.xp()), text("ends", DATE.format(pass.window().ends())),
                text("claim_until", DATE.format(pass.window().claimUntil())));
        if (!bonus && !pass.cosmeticLevels().isEmpty()) {
            page.card(8, new ItemStack(Items.PAINTING), text("cosmetic_track"), () -> pass(player, pass, 0, true));
        }
        for (int i = first; i < end; i++) {
            int stage = i;
            int slot = 9 + (i % PER_PAGE);
            if ((newlyUnlocked & 1L << i) != 0) page.highlight(slot);
            var reward = stages.get(i);
            boolean ready = pass.window().claiming(Instant.now()) && progress.xp() >= reward.required();
            rewardCard(page, slot, reward, progress.claimed(i, bonus), ready, () -> {
                claim(player, key, false, bonus, pass.window(), stage, reward, account(player).at(key, false).xp() >= reward.required());
                pass(player, pass, index, bonus);
            });
        }
        if (stages.size() > PER_PAGE) {
            page.paginate(index, index > 0 ? () -> pass(player, pass, index - 1, bonus) : null,
                    (index + 1) * PER_PAGE < stages.size() ? () -> pass(player, pass, index + 1, bonus) : null);
        }
        var priorMenu = player.containerMenu;
        page.back(bonus ? () -> pass(player, pass, 0, false) : () -> menu(player, false)).phone().open();
        if (newlyUnlocked != 0 && player.containerMenu != priorMenu) {
            var state = account(player);
            player.setAttached(ACCOUNT, state.update(key, false, progress.view(newlyUnlocked, bonus), null));
        }
    }

    private static void rewardCard(ServerPage page, int slot, SeasonPlan.Stage stage, boolean claimed, boolean ready,
                                   Runnable click) {
        var item = stage.item().map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id))).orElseGet(() -> new ItemStack(Items.ITEM_FRAME));
        Component caption = stage.cosmetic().<Component>map(Component::literal)
                .orElseGet(() -> text("item", stage.count(), item.getHoverName()));
        page.card(slot, item, caption, ready && !claimed ? click : null, text("required", stage.required()),
                text(claimed ? "claimed" : ready ? "ready" : "locked"));
    }

    private static void claim(ServerPlayer player, String key, boolean community, boolean bonus, SeasonPlan.Window window, int index,
                              SeasonPlan.Stage stage, boolean eligible) {
        var state = account(player);
        if (!Missions.permanentInventoryAvailable(player)) return;
        var next = state.prepareClaim(key, community, bonus, window, Instant.now(), index, stage, eligible);
        if (next == state) return;
        if (stage.item().isPresent() && !Missions.tryDeliverItem(player,
                new ItemStack(BuiltInRegistries.ITEM.get(stage.item().orElseThrow()), stage.count()))) {
            player.sendSystemMessage(text("inventory_full"));
            return;
        }
        player.setAttached(ACCOUNT, next);
        player.sendSystemMessage(text("claimed"));
        stage.cosmetic().ifPresent(cosmetic -> TrainerInbox.post(player, "reward", "season/" + key + (bonus ? "/cosmetic/" : "/") + index, cosmetic));
    }

    public static boolean communityGoalReached(MinecraftServer server, String id) {
        if (!Modules.COMMUNITY.enabled()) return false;
        var service = active;
        if (service == null || service.server != server || !server.isSameThread()) return false;
        for (var goal : service.plan.community()) {
            if (!goal.id().equals(id)) continue;
            var progress = service.saved.goals.get(key(goal.id(), goal.window()));
            return progress != null && progress.total() >= goal.goal();
        }
        return false;
    }

    public static boolean grantCosmetic(ServerPlayer player, String cosmetic) {
        var server = player.getServer();
        if (server == null || !server.isSameThread() || server.getPlayerList().getPlayer(player.getUUID()) != player) return false;
        var state = account(player);
        if (state.cosmetics().contains(cosmetic)) return true;
        var updated = state.grant(cosmetic);
        if (state == updated) return false;
        player.setAttached(ACCOUNT, updated);
        return true;
    }

    public static int participation(ServerPlayer player) {
        return (int) account(player).passes().values().stream().filter(progress -> progress.xp() > 0).count();
    }

    public static void history(ServerPlayer viewer, ServerPlayer owner, BooleanSupplier visible, Runnable back) {
        if (visible.getAsBoolean()) history(viewer, owner, visible, back, 0);
    }

    private static void history(ServerPlayer viewer, ServerPlayer owner, BooleanSupplier visible, Runnable back, int pageNumber) {
        var service = active;
        if (service == null || !visible.getAsBoolean()) return;
        var records = account(owner).passes().entrySet().stream()
                .filter(entry -> entry.getValue().xp() > 0 && startOf(entry.getKey()) != null)
                .sorted(Comparator.<Map.Entry<String, PlayerSeasonState.Progress>, Instant>comparing(entry -> startOf(entry.getKey()))
                        .reversed().thenComparing(Map.Entry::getKey)).toList();
        var page = new ServerPage(viewer, "season_history", text("history"), visible);
        int first = pageNumber * PER_PAGE;
        for (int i = first; i < Math.min(first + PER_PAGE, records.size()); i++) {
            var record = records.get(i);
            String key = record.getKey();
            var name = service.plan.passes().stream().filter(pass -> key(pass.id(), pass.window()).equals(key))
                    .map(SeasonPlan.Pass::name).findFirst().orElseGet(() -> key.substring(0, key.lastIndexOf('/')));
            page.card(9 + (i % PER_PAGE), new ItemStack(Items.BOOK), Component.literal(name), null,
                    text("history_start", DATE.format(startOf(key))), text("xp", record.getValue().xp()),
                    text("history_rewards", Long.bitCount(record.getValue().claimed()) + Long.bitCount(record.getValue().cosmeticClaims())));
        }
        if (records.size() > PER_PAGE) {
            page.paginate(pageNumber, pageNumber > 0 ? () -> history(viewer, owner, visible, back, pageNumber - 1) : null,
                    first + PER_PAGE < records.size() ? () -> history(viewer, owner, visible, back, pageNumber + 1) : null);
        }
        page.back(back).phone().open();
    }

    private static Instant startOf(String key) {
        if (!key.matches("[a-z0-9_-]{1,40}/-?[0-9]{1,18}")) return null;
        try {
            return Instant.ofEpochSecond(Long.parseLong(key.substring(key.lastIndexOf('/') + 1)));
        } catch (java.time.DateTimeException | NumberFormatException invalid) {
            return null;
        }
    }

    public static void cosmetics(ServerPlayer player) {
        if (active != null && player.getServer() == active.server) active.cosmetics(player, 0);
    }

    public record ProfileStyle(int frame, int backdrop) {}

    public static ProfileStyle style(ServerPlayer player) {
        var account = account(player);
        int frame = account.frame().filter(account.cosmetics()::contains).map(SeasonProgression::color).orElse(0);
        int backdrop = account.backdrop().filter(account.cosmetics()::contains).map(SeasonProgression::color).orElse(0);
        return new ProfileStyle(frame, backdrop);
    }

    private static int color(String name) {
        int[] colors = {0xEBC57B, 0x75C5D0, 0xDF9C98, 0xADD894, 0xD9AAE6};
        return colors[Math.floorMod(name.hashCode(), colors.length)];
    }

    private void cosmetics(ServerPlayer player, int index) {
        var unlocked = account(player).cosmetics().stream().sorted().toList();
        var page = new ServerPage(player, "season_cosmetics", text("cosmetics"), () -> true);
        for (int i = index * PER_PAGE; i < Math.min((index + 1) * PER_PAGE, unlocked.size()); i++) {
            String cosmetic = unlocked.get(i);
            page.card(9 + i % PER_PAGE, new ItemStack(Items.ITEM_FRAME), Component.literal(cosmetic),
                    () -> styleMenu(player, cosmetic, index));
        }
        if (unlocked.size() > PER_PAGE) {
            page.paginate(index, index > 0 ? () -> cosmetics(player, index - 1) : null,
                    (index + 1) * PER_PAGE < unlocked.size() ? () -> cosmetics(player, index + 1) : null);
        }
        page.back(() -> menu(player, false)).phone().open();
    }

    private void styleMenu(ServerPlayer player, String cosmetic, int index) {
        var page = new ServerPage(player, "season_cosmetic", Component.literal(cosmetic),
                () -> account(player).cosmetics().contains(cosmetic));
        var state = account(player);
        page.card(19, new ItemStack(Items.ITEM_FRAME),
                text(state.frame().filter(cosmetic::equals).isPresent() ? "remove_frame" : "equip_frame"), () -> {
                    player.setAttached(ACCOUNT, account(player).equip(cosmetic, true));
                    styleMenu(player, cosmetic, index);
                });
        page.card(21, new ItemStack(Items.PAINTING),
                text(state.backdrop().filter(cosmetic::equals).isPresent() ? "remove_backdrop" : "equip_backdrop"), () -> {
                    player.setAttached(ACCOUNT, account(player).equip(cosmetic, false));
                    styleMenu(player, cosmetic, index);
                });
        page.back(() -> cosmetics(player, index)).phone().open();
    }

    private static String key(String id, SeasonPlan.Window window) {
        return id + "/" + window.starts().getEpochSecond();
    }

    private static PlayerSeasonState account(ServerPlayer player) {
        return player.getAttachedOrElse(ACCOUNT, PlayerSeasonState.EMPTY);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.season." + key, args);
    }

    private static final class Goals extends SavedData {
        private static final Factory<Goals> FACTORY = new Factory<>(Goals::new, Goals::load, null);
        private static final Codec<Map<String, CommunityProgress>> CODEC = Codec.unboundedMap(Codec.STRING, CommunityProgress.CODEC);
        private final Map<String, CommunityProgress> goals = new HashMap<>();

        private static Goals load(CompoundTag tag, HolderLookup.Provider lookup) {
            var goals = new Goals();
            if (tag.contains("goals")) goals.goals.putAll(CODEC.parse(NbtOps.INSTANCE, tag.get("goals")).getOrThrow());
            return goals;
        }

        @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.put("goals", CODEC.encodeStart(NbtOps.INSTANCE, goals).getOrThrow());
            return tag;
        }
    }
}
