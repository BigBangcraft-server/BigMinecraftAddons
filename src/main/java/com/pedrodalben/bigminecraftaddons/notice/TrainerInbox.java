package com.pedrodalben.bigminecraftaddons.notice;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.mission.JourneyRewards;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.phone.PhoneText;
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
        if (old.delivery(type) == InboxState.Delivery.ACTION_BAR
                && !(type == InboxState.Category.MISSION && JourneyRewards.supports(recipient))) {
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
            var mission = notice.category() == InboxState.Category.MISSION
                    ? Missions.noticeDetail(viewer, notice.id()) : java.util.Optional.<Missions.NoticeDetail>empty();
            String kind = notice.category() == InboxState.Category.MISSION
                    ? mission.map(detail -> detail.visit() ? "Visita registrada" : "Missão concluída")
                            .orElse("Aviso de missão")
                    : text("category." + notice.category().getSerializedName()).getString();
            page.card(9 + i - first, new ItemStack(notice.read() ? Items.PAPER : Items.WRITTEN_BOOK),
                    Component.literal(shortTitle(viewer, notice.text())), () -> openNotice(viewer, notice.category(), notice.id(), pageNumber),
                    Component.literal(kind), Component.literal(DATE.format(Instant.ofEpochMilli(notice.createdAt()))),
                    Component.literal(notice.read() ? "Lido • clique para ver" : "Novo • clique para ver"));
        }
        if (max > 0) {
            page.paginate(pageNumber, pageNumber > 0 ? () -> open(viewer, pageNumber - 1) : null,
                    pageNumber < max ? () -> open(viewer, pageNumber + 1) : null);
        }
        page.phone().open();
    }

    private static String shortTitle(ServerPlayer player, String value) {
        int end = value.length();
        while (end > 0) {
            String text = value.substring(0, end) + (end < value.length() ? "…" : "");
            if (PhoneText.encode(Component.literal(text), player.registryAccess()).length() <= 85) return text;
            end = value.offsetByCodePoints(end, -1);
        }
        return "Aviso";
    }

    private static int textCards(ServerPage page, ServerPlayer player, int firstSlot, String heading, String value) {
        int start = 0, slot = firstSlot;
        while (start < value.length()) {
            int end = start, accepted = start;
            while (end < value.length()) {
                end = value.offsetByCodePoints(end, 1);
                if (PhoneText.encode(Component.literal(value.substring(start, end)), player.registryAccess()).length() > 170) break;
                accepted = end;
            }
            if (accepted == start) break;
            if (accepted < value.length()) {
                int space = value.lastIndexOf(' ', accepted - 1);
                if (space > start + 20) accepted = space;
            }
            String part = value.substring(start, accepted).strip();
            page.card(slot++, new ItemStack(Items.PAPER), Component.literal(slot == firstSlot + 1 ? heading : "Continuação"), null,
                    Component.literal(part));
            start = accepted;
            while (start < value.length() && value.charAt(start) == ' ') start++;
        }
        return slot;
    }

    private static void openNotice(ServerPlayer viewer, InboxState.Category category, String id, int pageNumber) {
        var current = inbox(viewer);
        var notice = current.items().stream().filter(item -> item.category() == category && item.id().equals(id))
                .findFirst().orElse(null);
        if (notice == null) { open(viewer, pageNumber); return; }
        viewer.setAttached(INBOX, current.mark(category, id));
        var page = new ServerPage(viewer, "trainer_inbox_detail", Component.literal("Detalhes do aviso"), () -> online(viewer));
        String title = shortTitle(viewer, notice.text());
        page.card(0, new ItemStack(Items.WRITTEN_BOOK), Component.literal(title), null,
                Component.literal(DATE.format(Instant.ofEpochMilli(notice.createdAt()))));
        if (!title.equals(notice.text())) textCards(page, viewer, 1, "Nome completo", notice.text());
        if (category == InboxState.Category.MISSION) {
            var details = Missions.noticeDetail(viewer, id);
            if (details.isPresent()) {
                var mission = details.orElseThrow();
                textCards(page, viewer, 9, mission.visit() ? "Sobre o local" : "O que fazer", mission.description());
                textCards(page, viewer, 18, "Situação", mission.status());
            } else {
                page.card(9, new ItemStack(Items.PAPER), Component.literal("Detalhes indisponíveis"), null,
                        Component.literal("Esta missão pode ter mudado ou saído do catálogo. Confira a Jornada para ver os objetivos atuais."));
            }
            page.card(27, new ItemStack(Items.BOOK), Component.literal("Abrir Jornada"), () -> PhoneConfig.openJourney(viewer),
                    Component.literal(JourneyRewards.orient(viewer,
                            "Diárias em /jornada → Hoje. Recompensas em /jornada → Prêmios → Resgatar.")));
        } else {
            textCards(page, viewer, 9, text("category." + category.getSerializedName()).getString(), notice.text());
        }
        page.back(() -> open(viewer, pageNumber)).phone().open();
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
