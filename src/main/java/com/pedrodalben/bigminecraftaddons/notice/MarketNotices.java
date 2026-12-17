package com.pedrodalben.bigminecraftaddons.notice;

import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/** Displays the native PokéMarket mailbox without copying ownership or claim state. */
final class MarketNotices {
    private static final int PER_PAGE = 24;
    private static final int MAX_PAGE = 99;
    private static final String PACKAGE = "com.pedrodalben.bigbangessentials.pokemarket.";
    private static final Api API = load();
    private static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Rate> RATE =
            net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
                    com.pedrodalben.bigminecraftaddons.BigMinecraftAddons.id("market_notices_rate"));

    private record Api(Method manager, Method ready, Method repository, Method find, Method mark,
                       Method owner, Method id, Method type, Method status) {}
    private record Entry(UUID id, String type, boolean read) {}
    private record Rate(int tick, boolean pending) {}

    private MarketNotices() {}

    static boolean available() {
        if (API == null) return false;
        try {
            return repository() != null;
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return false;
        }
    }

    private static boolean mayQuery(ServerPlayer viewer) {
        int tick = viewer.getServer().getTickCount();
        var rate = viewer.getAttached(RATE);
        if (rate != null && (rate.pending || tick - rate.tick < 20)) return false;
        viewer.setAttached(RATE, new Rate(tick, true));
        return true;
    }

    static void open(ServerPlayer viewer, int index) {
        var server = viewer.getServer();
        if (API == null || server == null || index < 0 || index > MAX_PAGE
                || !TrainerInbox.marketEnabled(viewer) || !mayQuery(viewer)) return;
        var currentMenu = viewer.containerMenu;
        var currentPhone = PhoneMenus.currentOperationId(viewer);
        UUID player = viewer.getUUID();
        try {
            Object repository = repository();
            if (repository == null) {
                done(viewer);
                viewer.displayClientMessage(text("market_unavailable"), true);
                return;
            }
            var request = (CompletableFuture<?>) API.find.invoke(repository, player, index, PER_PAGE);
            request.copy().orTimeout(5, TimeUnit.SECONDS).whenComplete((result, error) -> server.execute(() -> {
                if (!server.isSameThread() || server.getPlayerList().getPlayer(player) != viewer) return;
                done(viewer);
                if (viewer.containerMenu != currentMenu || !samePhone(viewer, currentPhone)
                        || !TrainerInbox.marketEnabled(viewer)) return;
                if (error != null || !(result instanceof List<?> entries)) {
                    viewer.displayClientMessage(text("market_unavailable"), true);
                    return;
                }
                show(viewer, index, index < MAX_PAGE && entries.size() >= PER_PAGE, ownEntries(player, entries));
            }));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            done(viewer);
            viewer.displayClientMessage(text("market_unavailable"), true);
            LoggerFactory.getLogger("bigminecraftaddons/inbox").debug("Could not read the PokéMarket inbox", failure);
        }
    }

    private static List<Entry> ownEntries(UUID player, List<?> rows) {
        var entries = new ArrayList<Entry>();
        for (int i = 0; i < Math.min(PER_PAGE, rows.size()); i++) {
            var row = rows.get(i);
            if (row == null) continue;
            try {
                if (player.equals(API.owner.invoke(row))) {
                    if (API.id.invoke(row) instanceof UUID id && API.type.invoke(row) instanceof String type) {
                        entries.add(new Entry(id, type, "READ".equals(String.valueOf(API.status.invoke(row)))));
                    }
                }
            } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
                // An incompatible record shape is omitted.
            }
        }
        return List.copyOf(entries);
    }

    private static void show(ServerPlayer viewer, int index, boolean more, List<Entry> entries) {
        var page = new ServerPage(viewer, "market_inbox", text("market"), () -> TrainerInbox.marketEnabled(viewer));
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            String key = switch (entry.type) {
                case "LISTING_CREATED" -> "listing_created";
                case "LISTING_SOLD" -> "listing_sold";
                case "PURCHASE_COMPLETED" -> "purchase_completed";
                case "MONEY_CLAIM_AVAILABLE" -> "money_available";
                case "POKEMON_CLAIM_AVAILABLE" -> "pokemon_available";
                default -> "market_update";
            };
            page.card(9 + i, new ItemStack(entry.read ? Items.PAPER : Items.WRITTEN_BOOK), text(key),
                    entry.read ? null : () -> mark(viewer, entry.id, index), text(entry.read ? "read" : "mark_read"));
        }
        if (index > 0 || more) {
            page.paginate(index, index > 0 ? () -> open(viewer, index - 1) : null, more ? () -> open(viewer, index + 1) : null);
        }
        page.back(() -> TrainerInbox.open(viewer, 0)).phone().open();
    }

    private static void mark(ServerPlayer viewer, UUID notice, int index) {
        var server = viewer.getServer();
        if (server == null || !TrainerInbox.marketEnabled(viewer) || !mayQuery(viewer)) return;
        var currentMenu = viewer.containerMenu;
        var currentPhone = PhoneMenus.currentOperationId(viewer);
        var player = viewer.getUUID();
        try {
            Object repository = repository();
            if (repository == null) {
                done(viewer);
                return;
            }
            var request = (CompletableFuture<?>) API.mark.invoke(repository, player, notice);
            request.copy().orTimeout(5, TimeUnit.SECONDS).whenComplete((result, error) -> server.execute(() -> {
                if (!server.isSameThread() || server.getPlayerList().getPlayer(player) != viewer) return;
                if (error != null || currentMenu != viewer.containerMenu || !samePhone(viewer, currentPhone)
                        || !TrainerInbox.marketEnabled(viewer)) {
                    done(viewer);
                    return;
                }
                viewer.removeAttached(RATE);
                open(viewer, index);
            }));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            done(viewer);
            viewer.displayClientMessage(text("market_unavailable"), true);
        }
    }

    private static void done(ServerPlayer viewer) {
        viewer.setAttached(RATE, new Rate(viewer.getServer().getTickCount(), false));
    }

    private static boolean samePhone(ServerPlayer viewer, String expected) {
        return expected == null ? PhoneMenus.currentOperationId(viewer) == null
                : PhoneMenus.isCurrentOperation(viewer, expected);
    }

    private static Object repository() throws ReflectiveOperationException {
        var manager = API.manager.invoke(null);
        return Boolean.TRUE.equals(API.ready.invoke(manager)) ? API.repository.invoke(manager) : null;
    }

    private static Api load() {
        if (!FabricLoader.getInstance().isModLoaded("bigbangessentials")) return null;
        try {
            var manager = Class.forName(PACKAGE + "PokeMarketManager");
            var repository = Class.forName(PACKAGE + "repository.PokeMarketNotificationRepository");
            var row = Class.forName(PACKAGE + "model.PokeMarketNotification");
            return new Api(manager.getMethod("getInstance"), manager.getMethod("isInitialized"),
                    manager.getMethod("notificationRepository"), repository.getMethod("find", UUID.class, int.class, int.class),
                    repository.getMethod("markRead", UUID.class, UUID.class), row.getMethod("playerUuid"),
                    row.getMethod("id"), row.getMethod("type"), row.getMethod("status"));
        } catch (ReflectiveOperationException | LinkageError oldVersion) {
            return null;
        }
    }

    private static Component text(String key) {
        return Component.translatable("screen.bigminecraftaddons.inbox." + key);
    }
}
