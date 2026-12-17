package com.pedrodalben.bigminecraftaddons.trainer;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.api.reactive.ObservableSubscription;
import com.cobblemon.mod.common.api.storage.PokemonStore;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.hunt.WeeklyHunts;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.season.SeasonProgression;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import kotlin.Unit;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.slf4j.LoggerFactory;

public final class TrainerProfiles {
    private static final AttachmentType<TrainerProfile> PROFILE = AttachmentRegistry.create(
            BigMinecraftAddons.id("trainer_profile"), builder -> builder.persistent(TrainerProfile.CODEC).copyOnDeath());
    private static final int ACHIEVEMENTS_PER_PAGE = 28;
    private static TrainerProfiles active;
    private final MinecraftServer server;
    private final Map<UUID, ObservableSubscription<Unit>> partyObservers = new HashMap<>();
    private final Map<UUID, Long> marketQueries = new HashMap<>();
    private AchievementCatalog achievements = AchievementCatalog.EMPTY;

    private TrainerProfiles(MinecraftServer server) {
        this.server = server;
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            active = new TrainerProfiles(server);
            try {
                active.reload();
            } catch (RuntimeException | IOException failure) {
                LoggerFactory.getLogger("bigminecraftaddons/trainers").warn("Could not load achievement configuration", failure);
                try {
                    active.achievements = AchievementCatalog.defaults();
                } catch (RuntimeException | IOException brokenTemplate) {
                    LoggerFactory.getLogger("bigminecraftaddons/trainers").error("Invalid bundled achievements", brokenTemplate);
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) {
                active.partyObservers.values().forEach(ObservableSubscription::unsubscribe);
                active = null;
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (Modules.ACHIEVEMENTS.enabled() && active != null && active.server == server) active.observeParty(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (active == null || active.server != server) return;
            var id = handler.player.getUUID();
            var subscription = active.partyObservers.remove(id);
            if (subscription != null) subscription.unsubscribe();
            active.marketQueries.remove(id);
        });
        UseEntityCallback.EVENT.register((viewer, level, hand, target, hit) -> {
            if (active == null || hand != InteractionHand.MAIN_HAND || !viewer.isShiftKeyDown()
                    || !viewer.getMainHandItem().isEmpty() || viewer.isSpectator()
                    || !(viewer instanceof ServerPlayer requesting) || !(target instanceof ServerPlayer owner)) {
                return InteractionResult.PASS;
            }
            if (!active.canView(requesting, owner)) return InteractionResult.PASS;
            return active.open(requesting, owner) > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("perfil").executes(context -> {
                if (!Modules.PROFILE.available(context.getSource())) return 0;
                var owner = context.getSource().getPlayerOrException();
                return active == null ? 0 : active.open(owner, owner);
            }).then(Commands.argument("treinador", EntityArgument.player()).executes(context -> {
                if (!Modules.PROFILE.available(context.getSource())) return 0;
                var viewer = context.getSource().getPlayerOrException();
                return active == null ? 0 : active.open(viewer, EntityArgument.getPlayer(context, "treinador"));
            })));
            dispatcher.register(Commands.literal("conquistas").executes(context -> {
                if (!Modules.ACHIEVEMENTS.available(context.getSource())) return 0;
                var owner = context.getSource().getPlayerOrException();
                if (active == null) return 0;
                active.achievements(owner, 0);
                return 1;
            }));
            dispatcher.register(Commands.literal("bmachievements").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("reload").executes(context -> {
                        try {
                            if (active == null) return 0;
                            active.reload();
                            context.getSource().sendSuccess(() -> Component.translatable(
                                    "screen.bigminecraftaddons.trainer.reload"), false);
                            return 1;
                        } catch (IOException | RuntimeException failure) {
                            context.getSource().sendFailure(Component.literal(failure.getMessage()));
                            return 0;
                        }
                    })));
        });
    }

    private void reload() throws IOException {
        var loaded = AchievementCatalog.load(FabricLoader.getInstance().getConfigDir()
                .resolve("bigminecraftaddons").resolve("achievements.json"));
        for (var definition : loaded.entries()) {
            var item = definition.reward().flatMap(AchievementCatalog.Prize::item);
            if (item.isPresent() && BuiltInRegistries.ITEM.get(item.orElseThrow()) == Items.AIR) {
                throw new IllegalArgumentException("Invalid achievement reward item " + item.orElseThrow());
            }
        }
        achievements = loaded;
    }

    public static boolean capture(ServerPlayer player, Pokemon pokemon) {
        if (!record(player, new TrainerActivity(TrainerActivity.Kind.CAPTURE, pokemon.getUuid(),
                pokemon.getSpecies().getResourceIdentifier(), pokemon.getShiny()))) return false;
        WeeklyHunts.capture(player, pokemon);
        SeasonProgression.capture(player, pokemon.getTypes());
        return true;
    }

    public static boolean victory(ServerPlayer player, UUID battle, boolean environmentOpponent, List<BattlePokemon> party) {
        if (!record(player, new TrainerActivity(TrainerActivity.Kind.VICTORY, battle, null, false))) return false;
        if (Modules.ACHIEVEMENTS.enabled()) recordMonotype(player, party);
        if (environmentOpponent) {
            WeeklyHunts.victory(player);
            SeasonProgression.victory(player);
        }
        return true;
    }

    private static void recordMonotype(ServerPlayer player, List<BattlePokemon> party) {
        var current = profile(player);
        var types = party.stream().map(member -> StreamSupport.stream(member.getOriginalPokemon().getTypes().spliterator(), false)
                .map(type -> type.getName().toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet())).toList();
        active.update(player, current, current.feats(current.feats().wonWith(types)));
    }

    /** Server hooks pass the persistent result ID from the source activity. */
    public static void expeditionWon(ServerPlayer player, UUID run) {
        if (record(player, new TrainerActivity(TrainerActivity.Kind.EXPEDITION, run, null, false))) {
            WeeklyHunts.expeditionWon(player);
            SeasonProgression.expedition(player);
        }
    }

    public static void raidWon(ServerPlayer player, UUID raid, int stars) {
        if (record(player, new TrainerActivity(TrainerActivity.Kind.RAID_WIN, raid, null, false))) {
            Missions.wonPaidRaid(player);
            WeeklyHunts.raidWon(player, stars);
            SeasonProgression.raid(player);
        }
    }

    public static void raidEntered(ServerPlayer player, UUID raid) {
        record(player, new TrainerActivity(TrainerActivity.Kind.RAID_ENTRY, raid, null, false));
    }

    private static boolean record(ServerPlayer player, TrainerActivity activity) {
        var service = active;
        if (service == null || !service.server.isSameThread() || !service.connected(player)) return false;
        TrainerProfile current = profile(player);
        TrainerProfile next = current.record(activity);
        return next != current && service.update(player, current, next);
    }

    private boolean update(ServerPlayer player, TrainerProfile current, TrainerProfile next) {
        if (!Modules.ACHIEVEMENTS.enabled()) {
            if (current != next) player.setAttached(PROFILE, next);
            return current != next;
        }
        var awarded = new java.util.ArrayList<AchievementCatalog.Definition>();
        var resulting = next;
        for (var definition : achievements.entries()) {
            if (!definition.unlocked(resulting)) continue;
            var registered = resulting.remember(definition.id());
            // An existing achievement is remembered during migration without awarding current-season XP again.
            if (registered != resulting && !definition.unlocked(current)) awarded.add(definition);
            resulting = registered;
        }
        if (current == resulting) return false;
        player.setAttached(PROFILE, resulting);
        for (var definition : awarded) {
            TrainerInbox.post(player, "achievement", definition.id(), definition.name() + " • " + definition.title());
            SeasonProgression.achievement(player);
        }
        return true;
    }

    private void observeParty(ServerPlayer player) {
        PokemonStore<?> party = Cobblemon.INSTANCE.getStorage().getParty(player);
        var prior = partyObservers.put(player.getUUID(), party.getAnyChangeObservable().subscribe(change -> observeShinyParty(player)));
        if (prior != null) prior.unsubscribe();
        observeShinyParty(player);
    }

    private void observeShinyParty(ServerPlayer player) {
        if (!server.isSameThread() || !connected(player)) return;
        var current = profile(player);
        if (current.feats().shinyParty() == 6) return;
        int shiny = 0;
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) if (pokemon.getShiny()) shiny++;
        var next = current.feats(current.feats().reconcile(shiny, 0, 0, 0, 0));
        if (next != current) update(player, current, next);
    }

    private void refreshFeats(ServerPlayer player) {
        observeShinyParty(player);
        var current = profile(player);
        update(player, current, current.feats(current.feats().reconcile(0, TrainerStatsBridge.dungeonGrades(player),
                TrainerStatsBridge.rankedStreak(player), SeasonProgression.participation(player), 0)));
    }

    private void refreshMarket(ServerPlayer player, Runnable redraw) {
        var id = player.getUUID();
        long now = System.nanoTime();
        var previous = marketQueries.get(id);
        if (previous != null && now - previous < TimeUnit.SECONDS.toNanos(30)) return;
        var request = TrainerStatsBridge.marketSales(id);
        if (request == null) return;
        marketQueries.put(id, now);
        var menu = player.containerMenu;
        var phone = PhoneMenus.currentOperationId(player);
        request.copy().orTimeout(5, TimeUnit.SECONDS).whenComplete((value, error) -> server.execute(() -> {
            if (error != null || !(value instanceof BigDecimal amount) || !connected(player)) return;
            var profile = profile(player);
            int proceeds = amount.max(BigDecimal.ZERO).min(BigDecimal.valueOf(TrainerActivity.MAX_COUNT)).intValue();
            var current = profile.feats(profile.feats().reconcile(0, 0, 0, 0, proceeds));
            boolean samePhone = phone == null ? PhoneMenus.currentOperationId(player) == null
                    : PhoneMenus.isCurrentOperation(player, phone);
            if (update(player, profile, current) && player.containerMenu == menu && samePhone) redraw.run();
        }));
    }

    private static TrainerProfile profile(ServerPlayer player) {
        return player.getAttachedOrElse(PROFILE, TrainerProfile.EMPTY);
    }

    private boolean connected(ServerPlayer player) {
        return player.getServer() == server && server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    private boolean canView(ServerPlayer viewer, ServerPlayer owner) {
        return Modules.PROFILE.enabled() && connected(owner) && profile(owner).canView(viewer.getUUID(), owner.getUUID());
    }

    private int open(ServerPlayer viewer, ServerPlayer owner) {
        if (!canView(viewer, owner)) {
            viewer.sendSystemMessage(text("private"));
            return 0;
        }

        var record = profile(owner);
        var page = new ServerPage(viewer, "trainer_profile", text("profile", owner.getGameProfile().getName()),
                () -> canView(viewer, owner));
        var style = SeasonProgression.style(owner);
        page.avatarStyle(style.frame(), style.backdrop());
        var head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, new ResolvableProfile(owner.getGameProfile()));
        var title = Modules.ACHIEVEMENTS.enabled() ? achievements.equipped(record) : null;
        page.card(4, head, Component.literal(owner.getGameProfile().getName()), null,
                title == null ? text("no_title") : Component.literal(title.title()),
                Component.literal(Missions.trainerRankSummary(owner)),
                Component.literal(Missions.trainerBadges(owner)));
        page.card(19, new ItemStack(Items.COMPASS), text("record"), null,
                text("captures", record.activity().count(TrainerActivity.Kind.CAPTURE), record.activity().species().size()),
                text("shinies", record.activity().count(TrainerActivity.Kind.SHINY)),
                text("victories", record.activity().count(TrainerActivity.Kind.VICTORY)),
                text("expeditions", record.activity().count(TrainerActivity.Kind.EXPEDITION)),
                text("raids", record.activity().count(TrainerActivity.Kind.RAID_WIN)),
                text("seasons", SeasonProgression.participation(owner)));
        Pokemon favorite = record.favorite().map(id -> favoriteOwned(owner, id)).orElse(null);
        boolean own = owner == viewer;
        page.card(21, new ItemStack(Items.NAME_TAG), text("favorite"), own ? () -> chooseFavorite(owner) : null,
                favorite == null ? text("no_favorite") : favorite.getSpecies().getTranslatedName());
        page.pokemon(21, favoriteForPhone(owner));
        if (own) {
            page.card(23, new ItemStack(Items.SHIELD), text(record.visible() ? "visibility_public" : "visibility_private"), () -> {
                owner.setAttached(PROFILE, profile(owner).toggleVisibility());
                open(owner, owner);
            }, text("visibility_hint"));
            if (Modules.ACHIEVEMENTS.enabled()) {
                page.card(25, new ItemStack(Items.GOLD_INGOT), text("achievements"), () -> achievements(owner, 0));
            }
            page.card(31, new ItemStack(Items.PAINTING), text("cosmetics"), () -> SeasonProgression.cosmetics(owner));
        }
        page.card(33, new ItemStack(Items.BOOK), text("season_history"),
                () -> SeasonProgression.history(viewer, owner, () -> canView(viewer, owner), () -> open(viewer, owner)));
        page.phone().open();
        return 1;
    }

    private static Pokemon favoriteOwned(ServerPlayer owner, UUID id) {
        var storage = Cobblemon.INSTANCE.getStorage();
        var party = storage.getParty(owner).get(id);
        return party == null ? storage.getPC(owner).get(id) : party;
    }

    /** Server-authored display identity; no favorite is represented by an empty string. */
    public static String favoriteForPhone(ServerPlayer owner) {
        Pokemon pokemon = profile(owner).favorite().map(id -> favoriteOwned(owner, id)).orElse(null);
        return phoneIdentity(pokemon);
    }

    public static String firstPartyForPhone(ServerPlayer owner) {
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(owner)) return phoneIdentity(pokemon);
        return "";
    }

    private static String phoneIdentity(Pokemon pokemon) {
        if (pokemon == null) return "";
        String aspects = pokemon.getAspects().stream().sorted().collect(java.util.stream.Collectors.joining(","));
        String value = pokemon.getSpecies().getResourceIdentifier() + (aspects.isEmpty() ? "" : "|" + aspects);
        return value.length() <= 240 ? value : pokemon.getSpecies().getResourceIdentifier().toString();
    }

    private void chooseFavorite(ServerPlayer player) {
        chooseFavorite(player, () -> open(player, player));
    }

    public static void chooseFavoriteFromPhone(ServerPlayer player) {
        var service = active;
        if (service == null || !Modules.PROFILE.enabled() || !service.connected(player)) {
            player.sendSystemMessage(Component.literal("O perfil está indisponível."));
            return;
        }
        service.chooseFavorite(player, () -> {
            if (!PhoneConfig.open(player, "bigminecraftaddons:home")) service.open(player, player);
        });
    }

    private void chooseFavorite(ServerPlayer player, Runnable back) {
        var page = new ServerPage(player, "trainer_favorite", text("favorite"), () -> connected(player));
        int slot = 10;
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            UUID id = pokemon.getUuid();
            page.card(slot++, new ItemStack(Items.NAME_TAG), pokemon.getSpecies().getTranslatedName(), () -> {
                if (Cobblemon.INSTANCE.getStorage().getParty(player).get(id) != null) {
                    player.setAttached(PROFILE, profile(player).favorite(Optional.of(id)));
                }
                back.run();
            });
        }
        if (slot == 10) page.card(13, new ItemStack(Items.PAPER), Component.literal("Sua equipe está vazia"), null,
                Component.literal("Coloque um Pokémon na equipe para escolhê-lo como favorito."));
        page.card(31, new ItemStack(Items.BARRIER), text("clear_favorite"), () -> {
            player.setAttached(PROFILE, profile(player).favorite(Optional.empty()));
            back.run();
        });
        page.back(back).phone().open();
    }

    private void achievements(ServerPlayer player, int index) {
        refreshFeats(player);
        var catalog = achievements;
        var record = profile(player);
        var page = new ServerPage(player, "trainer_achievements", text("achievements"),
                () -> connected(player) && achievements == catalog);
        int points = catalog.entries().stream().filter(definition -> definition.unlocked(record))
                .mapToInt(AchievementCatalog.Definition::points).sum();
        page.card(4, new ItemStack(Items.EXPERIENCE_BOTTLE), text("achievement_points", points), null);
        int first = index * ACHIEVEMENTS_PER_PAGE;
        for (int i = first; i < Math.min(first + ACHIEVEMENTS_PER_PAGE, catalog.entries().size()); i++) {
            var definition = catalog.entries().get(i);
            boolean unlocked = definition.unlocked(record);
            boolean equipped = definition.id().equals(record.title());
            Runnable select = unlocked ? () -> achievement(player, catalog, definition, index) : null;
            page.card(9 + i - first, new ItemStack(equipped ? Items.GOLD_NUGGET : unlocked ? Items.SUNFLOWER : Items.PAPER),
                    Component.literal(definition.name()), select,
                    text("achievement_progress", unlocked ? definition.goal() : definition.progress(record), definition.goal()),
                    text("achievement_title", definition.title()),
                    text(equipped ? "title_equipped" : unlocked ? "title_ready" : "title_locked"));
        }
        if (catalog.entries().size() > ACHIEVEMENTS_PER_PAGE) {
            page.paginate(index, index > 0 ? () -> achievements(player, index - 1) : null,
                    first + ACHIEVEMENTS_PER_PAGE < catalog.entries().size()
                            ? () -> achievements(player, index + 1) : null);
        }
        if (Modules.PROFILE.enabled()) page.back(() -> open(player, player));
        page.phone().open();
        refreshMarket(player, () -> achievements(player, index));
    }

    private void achievement(ServerPlayer player, AchievementCatalog catalog, AchievementCatalog.Definition definition, int index) {
        var current = profile(player);
        if (catalog != achievements || !definition.unlocked(current)) return;
        var page = new ServerPage(player, "trainer_achievement", Component.literal(definition.name()),
                () -> connected(player) && achievements == catalog);
        boolean equipped = definition.id().equals(current.title());
        page.card(19, new ItemStack(Items.NAME_TAG), text(equipped ? "remove_title" : "equip_title"), () -> {
            var profile = profile(player);
            if (definition.unlocked(profile)) {
                player.setAttached(PROFILE, profile.equip(definition.id().equals(profile.title()) ? "" : definition.id()));
            }
            achievement(player, catalog, definition, index);
        }, Component.literal(definition.title()));
        definition.reward().ifPresent(prize -> {
            boolean claimed = current.claimed().contains(definition.id());
            var icon = prize.item().map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id)))
                    .orElseGet(() -> new ItemStack(Items.ITEM_FRAME));
            var label = prize.cosmetic().<Component>map(Component::literal)
                    .orElseGet(() -> text("achievement_item", prize.count(), icon.getHoverName()));
            page.card(23, icon, text(claimed ? "prize_claimed" : "claim_prize"),
                    claimed ? null : () -> claim(player, catalog, definition, prize, index), label);
        });
        page.back(() -> achievements(player, index)).phone().open();
    }

    private void claim(ServerPlayer player, AchievementCatalog catalog, AchievementCatalog.Definition definition,
                       AchievementCatalog.Prize prize, int index) {
        if (catalog != achievements || !connected(player) || !Missions.permanentInventoryAvailable(player)) return;
        var current = profile(player);
        var next = current.prepareClaim(definition);
        if (current == next) return;
        boolean delivered = prize.item().map(id -> Missions.tryDeliverItem(player,
                        new ItemStack(BuiltInRegistries.ITEM.get(id), prize.count())))
                .orElseGet(() -> SeasonProgression.grantCosmetic(player, prize.cosmetic().orElseThrow()));
        if (!delivered) {
            player.displayClientMessage(text("prize_waiting"), true);
            return;
        }
        player.setAttached(PROFILE, next);
        achievement(player, catalog, definition, index);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.trainer." + key, args);
    }
}
