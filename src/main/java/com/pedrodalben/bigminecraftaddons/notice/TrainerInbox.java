package com.pedrodalben.bigminecraftaddons.notice;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TrainerInbox {
    private static final AttachmentType<InboxState> INBOX = AttachmentRegistry.create(
            BigMinecraftAddons.id("trainer_inbox"), builder -> builder.persistent(InboxState.CODEC).copyOnDeath());
    private static final int PER_PAGE = 27;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.ROOT)
            .withZone(ZoneId.of("America/Sao_Paulo"));

    private TrainerInbox() {}

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!Modules.INBOX.enabled()) return;
            var player = handler.player;
            var before = inbox(player);
            var after = OfflineNotices.get(server).deliver(player.getUUID(), before, System.currentTimeMillis());
            if (before != after) player.setAttached(INBOX, after);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("avisos").executes(context -> {
                    if (!Modules.INBOX.available(context.getSource())) return 0;
                    open(context.getSource().getPlayerOrException(), 0);
                    return 1;
                })));
    }

    /** Called only by trusted server providers after the corresponding action succeeds. */
    public static void post(ServerPlayer recipient, String category, String eventId, String literalMessage) {
        if (!Modules.INBOX.enabled() || recipient == null || category == null) return;
        var server = recipient.getServer();
        if (server == null || !server.isSameThread() || !online(recipient)) return;
        InboxState.Category type;
        try {
            type = InboxState.Category.valueOf(category.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException failure) {
            return;
        }
        var old = inbox(recipient);
        var notice = InboxState.Notice.of(eventId, type, System.currentTimeMillis(), literalMessage);
        var next = old.post(notice);
        if (old == next) return;
        recipient.setAttached(INBOX, next);
        if (old.delivery(type) == InboxState.Delivery.ACTION_BAR) {
            recipient.displayClientMessage(Component.literal(notice.text()), true);
        }
    }

    /** A trusted server provider can notify a UUID even when the recipient is offline. */
    public static void postTo(MinecraftServer server, UUID recipient, String category, String eventId, String message) {
        if (!Modules.INBOX.enabled() || server == null || recipient == null || category == null || !server.isSameThread()) return;
        var player = server.getPlayerList().getPlayer(recipient);
        if (player != null) {
            post(player, category, eventId, message);
            return;
        }
        try {
            var type = InboxState.Category.valueOf(category.toUpperCase(Locale.ROOT));
            long now = System.currentTimeMillis();
            OfflineNotices.get(server).queue(recipient, InboxState.Notice.of(eventId, type, now, message), now);
        } catch (IllegalArgumentException invalidCategory) {
            // A provider for an unknown category cannot write to the inbox.
        }
    }

    private static InboxState inbox(ServerPlayer viewer) {
        return viewer.getAttachedOrElse(INBOX, InboxState.EMPTY);
    }

    public static String unreadForPhone(ServerPlayer viewer) {
        if (!Modules.INBOX.enabled()) return "Indisponível";
        long count = inbox(viewer).items().stream().filter(notice -> !notice.read()).count();
        return count + (count == 1 ? " aviso não lido" : " avisos não lidos");
    }

    private static boolean online(ServerPlayer viewer) {
        return viewer.getServer() != null && viewer.getServer().getPlayerList().getPlayer(viewer.getUUID()) == viewer;
    }

    static boolean marketEnabled(ServerPlayer viewer) {
        return inbox(viewer).delivery(InboxState.Category.MARKET) != InboxState.Delivery.OFF;
    }

    static void open(ServerPlayer viewer, int index) {
        var state = inbox(viewer);
        int max = Math.max(0, (state.items().size() - 1) / PER_PAGE);
        int pageNumber = Math.clamp(index, 0, max);
        int first = pageNumber * PER_PAGE;
        var page = new ServerPage(viewer, "trainer_inbox", text("title"), () -> online(viewer));
        long unread = state.items().stream().filter(notice -> !notice.read()).count();
        page.card(0, new ItemStack(Items.COMPARATOR), text("preferences"), () -> preferences(viewer));
        page.card(4, new ItemStack(Items.PAPER), text("unread", unread), null);
        if (marketEnabled(viewer) && MarketNotices.available()) {
            page.card(8, new ItemStack(Items.EMERALD), text("market"), () -> MarketNotices.open(viewer, 0));
        }
        for (int i = first; i < Math.min(first + PER_PAGE, state.items().size()); i++) {
            var notice = state.items().get(i);
            page.card(9 + i - first, new ItemStack(notice.read() ? Items.PAPER : Items.WRITTEN_BOOK),
                    text("category." + notice.category().getSerializedName()), notice.read() ? null : () -> {
                        var current = inbox(viewer);
                        viewer.setAttached(INBOX, current.mark(notice.category(), notice.id()));
                        open(viewer, pageNumber);
                    }, Component.literal(notice.text()), Component.literal(DATE.format(Instant.ofEpochMilli(notice.createdAt()))),
                    text(notice.read() ? "read" : "mark_read"));
        }
        if (max > 0) {
            page.paginate(pageNumber, pageNumber > 0 ? () -> open(viewer, pageNumber - 1) : null,
                    pageNumber < max ? () -> open(viewer, pageNumber + 1) : null);
        }
        page.phone().open();
    }

    private static void preferences(ServerPlayer viewer) {
        var page = new ServerPage(viewer, "inbox_preferences", text("preferences"), () -> online(viewer));
        int slot = 10;
        for (var category : InboxState.Category.values()) {
            var delivery = inbox(viewer).delivery(category);
            var indicator = switch (delivery) {
                case SILENT -> Items.BOOK;
                case ACTION_BAR -> Items.BELL;
                case OFF -> Items.GRAY_DYE;
            };
            page.card(slot++, new ItemStack(indicator), text("category." + category.getSerializedName()), () -> {
                var current = inbox(viewer);
                viewer.setAttached(INBOX, current.set(category, current.delivery(category).next()));
                preferences(viewer);
            }, text("delivery." + delivery.getSerializedName()));
        }
        page.back(() -> open(viewer, 0)).phone().open();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.inbox." + key, args);
    }
}
