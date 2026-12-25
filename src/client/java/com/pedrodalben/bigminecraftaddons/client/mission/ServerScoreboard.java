package com.pedrodalben.bigminecraftaddons.client.mission;

import static com.pedrodalben.bigminecraftaddons.client.mission.MissionClient.text;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionHud;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.DisplaySlot;

final class ServerScoreboard {
    private static final int GOLD = 0xFFEBC57B;
    private static final int CREAM = 0xFFFFF3DA;
    private static final int MUTED = 0xFFE0E8DD;
    private static final int GREEN = 0xFF92D8A7;
    private static final int TRACK = 0x17261F;
    private static final int ROW = 10;
    private static final int MARGIN = 10;
    private static final int STATS_TOP = 24;
    private static final int PIN_GAP = 5;
    private static final int PIN_HEADING = 11;
    private static final int PIN_BAR_SPACE = 5;

    private ServerScoreboard() {}

    record Progress(int dailyCompleted, int dailyTotal, int badgesEarned, int badgesTotal) {
        static Progress from(MissionPackets.Board board) {
            int dailyCompleted = 0;
            int dailyTotal = 0;
            int badgesEarned = 0;
            int badgesTotal = 0;
            for (var entry : board.missions()) {
                if (entry.daily()) {
                    dailyTotal++;
                    if (entry.progress() >= entry.goal()) dailyCompleted++;
                } else if (entry.id().startsWith("insignia_")) {
                    badgesTotal++;
                    if (entry.progress() >= entry.goal()) badgesEarned++;
                }
            }
            return new Progress(dailyCompleted, dailyTotal, badgesEarned, badgesTotal);
        }
    }

    static void render(Minecraft client, GuiGraphics graphics, ObjectivePins settings, MissionPackets.Board board,
                       Progress progress, List<MissionPackets.Entry> pins, BooleanSupplier minimapVisible) {
        var connection = client.getConnection();
        var status = MissionClient.serverStatus();
        if (client.player == null || connection == null || (status == null && board == null) || !settings.visible()
                || client.options.hideGui || client.screen != null || client.getDebugOverlay().showDebugScreen()
                || ExpeditionHud.active() || settings.hideInBattle() && CobblemonClient.INSTANCE.getBattle() != null) {
            return;
        }

        var font = client.font;
        var profile = board == null ? "" : board.profile();
        var trail = MissionClient.trail();
        var trainer = connection.getPlayerInfo(client.player.getUUID());
        int ping = trainer == null ? -1 : trainer.getLatency();
        int online = status == null ? connection.getListedOnlinePlayers().size() : status.online();
        var rows = new ArrayList<Info>(7);
        var population = status == null ? Integer.toString(online) : online + "/" + status.capacity();
        rows.add(new Info(text("hud_online").getString(), population));
        if (ping >= 0 && !client.hasSingleplayerServer()) rows.add(new Info(text("hud_latency").getString(), ping + " ms"));
        if (progress != null && progress.dailyTotal() > 0) {
            String count = MissionClient.secondsUntilReset() > 0 ? progress.dailyCompleted() + "/" + progress.dailyTotal() : "—";
            rows.add(new Info(text("daily").getString(), count));
        }
        if (progress != null && progress.badgesTotal() > 0) {
            rows.add(new Info(text("hud_badges").getString(), progress.badgesEarned() + "/" + progress.badgesTotal()));
        }
        if (board != null && CampaignGuide.licensed(board) && pins.isEmpty())
            rows.add(new Info("Jornada", CampaignGuide.chapter(board)));
        if (trail != null) {
            for (String section : trail.status().split(" • ")) {
                if (section.startsWith("Limite ")) rows.add(new Info(text("hud_level_cap").getString(), section.substring(7)));
            }
        }
        if (!profile.isBlank()) {
            for (String section : profile.split(" {2}• {2}")) {
                int split = section.indexOf(' ');
                if (split > 0) {
                    String label = section.substring(0, split);
                    if (label.equals("Rank")) label = text("hud_rank").getString();
                    rows.add(new Info(label, section.substring(split + 1)));
                }
            }
        }

        // Keep local mission pins and navigation when Essentials owns the statistics.
        if (NativeSidebar.managed(client)) {
            if (pins.isEmpty() || client.level.getScoreboard().getObjective("bbe_pins") != null) return;
            rows.clear();
        }
        int screenHeight = graphics.guiHeight();
        int halfWidth = graphics.guiWidth() / 2;
        int left = MARGIN;
        int width = Math.min(settings.width(), halfWidth - MARGIN - left);
        if (width < 96 || screenHeight <= 36) return;
        var layout = measure(font, pins, width, screenHeight, rows.size());
        boolean right = !rows.isEmpty() && settings.corner().endsWith("right") && client.player.level().getScoreboard()
                .getDisplayObjective(DisplaySlot.SIDEBAR) == null;
        boolean reserveMinimap = settings.corner().equals("middle_right") && minimapVisible.getAsBoolean();
        // The modpack's upper-right map needs space for its labels below the frame.
        int belowMinimap = screenHeight / 3 + 24;
        if (reserveMinimap && (!right || belowMinimap > screenHeight - layout.height() - 48)) {
            right = false;
            left += 44;
            int leftWidth = Math.min(width, halfWidth - MARGIN - left);
            if (leftWidth < 96) return;
            if (leftWidth != width) {
                width = leftWidth;
                layout = measure(font, pins, width, screenHeight, rows.size());
            }
        }
        float scale = Math.min(1f, (screenHeight - 36f) / layout.height());
        int height = Mth.ceil(layout.height() * scale);
        int bottom = Math.max(MARGIN, screenHeight - height - 48);
        int y = switch (settings.corner()) {
            case "middle_right" -> Math.max(MARGIN, (screenHeight - height) / 2);
            case "bottom_left", "bottom_right" -> bottom;
            default -> MARGIN;
        };
        if (reserveMinimap && right) y = Math.max(y, belowMinimap);
        int x = right ? graphics.guiWidth() - Mth.ceil(width * scale) - MARGIN : left;
        String server = status == null || status.title().isBlank() ? text("hud_server").getString()
                : ChatFormatting.stripFormatting(status.title());
        var names = server.split("\\s*\\|\\s*", 2);
        String subtitle = names.length > 1 ? names[1] : client.player.getGameProfile().getName();

        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1f);
            int trackColor = (settings.opacity() * 255 / 100 << 24) | TRACK;
            drawContents(graphics, font, names[0], subtitle, rows, layout, width, trackColor);
        } finally {
            pose.popPose();
        }
    }

    private static String instruction(MissionPackets.Entry entry) {
        if (entry.canClaim() && !entry.reading()) return "\n" + MissionClient.claimRoute(entry);
        if (com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(entry.id())) return "\nConverse com o guia";
        if (!CampaignGuide.story(entry)) return "";
        return switch (entry.id()) {
            case "boas_vindas" -> "\nCelular (" + com.pedrodalben.bigminecraftaddons.client.BigMinecraftAddonsClient.phoneKeyName() + ") → Jornada";
            case "parceiro" -> "\nM • Escolha o inicial";
            case "visita_inicial" -> "\nBotão direito na guia";
            case "primeira_captura" -> "\nUse uma Poké Bola";
            case "porto_dungeon" -> "\n/warp dungeon";
            case "porto_safari" -> "\n/warp safari";
            case "licenca_porto" -> "\n/warp laboratorio";
            case "treino_lago" -> "\nClique no Vigia";
            case "treino_50", "treino_100" -> "\nTreine sua equipe";
            default -> entry.id().startsWith("rota_") && !entry.id().startsWith("rota_5") ? "\nVitória • Celular → Jornada"
                    : entry.id().startsWith("porto_") ? "\nBotão direito no NPC" : "\nDesafie o treinador";
        };
    }

    private static Layout measure(Font font, List<MissionPackets.Entry> pins, int width, int screenHeight, int rowCount) {
        var missions = new ArrayList<PinnedMission>(pins.size());
        int fixedHeight = rowCount == 0 ? 0 : STATS_TOP;
        if (!pins.isEmpty()) fixedHeight += PIN_GAP + PIN_HEADING;
        for (var entry : pins) {
            String count = entry.progress() + "/" + entry.goal();
            int countWidth = font.width(count);
            var lines = font.split(Component.literal(MissionClient.catalogText(entry.title()) + instruction(entry)), width);
            int countRow = Math.max(0, lines.size() - 1);
            if (!lines.isEmpty() && font.width(lines.getLast()) + countWidth + 6 > width) countRow++;
            var pin = new PinnedMission(entry, lines, count, countWidth, countRow);
            missions.add(pin);
            fixedHeight += pin.height();
        }
        // Keep pinned titles intact. Drop secondary statistics before scaling on short windows.
        int visibleRows = Math.clamp((screenHeight - 56 - fixedHeight) / ROW, Math.min(1, rowCount), rowCount);
        return new Layout(fixedHeight + visibleRows * ROW, visibleRows, missions);
    }

    private static void drawContents(GuiGraphics graphics, Font font, String server, String subtitle,
                                     List<Info> rows, Layout layout, int width, int trackColor) {
        if (!rows.isEmpty()) {
            var title = Component.literal(fit(font, server, width - 8)).withStyle(ChatFormatting.BOLD);
            graphics.drawString(font, title, 0, 0, GOLD, true);
            graphics.drawString(font, fit(font, subtitle, width), 0, ROW, MUTED, true);
        }
        int lineY = rows.isEmpty() ? 0 : STATS_TOP;
        for (var row : rows.subList(0, layout.visibleRows())) {
            String value = fit(font, row.value(), width / 2);
            int valueWidth = font.width(value);
            graphics.drawString(font, fit(font, row.label(), width - valueWidth - 4), 0, lineY, MUTED, true);
            graphics.drawString(font, value, width - valueWidth, lineY, CREAM, true);
            lineY += ROW;
        }
        if (!layout.pins().isEmpty()) {
            lineY += PIN_GAP;
            graphics.drawString(font, fit(font, text("hud_pins").getString(), width), 0, lineY, GOLD, true);
            lineY += PIN_HEADING;
            for (var pin : layout.pins()) {
                drawPin(graphics, font, pin, lineY, width, trackColor);
                lineY += pin.height();
            }
        }
    }

    private static void drawPin(GuiGraphics graphics, Font font, PinnedMission pin, int y, int width,
                                int trackColor) {
        var entry = pin.entry();
        int color = entry.progress() >= entry.goal() ? GREEN : GOLD;
        int titleY = y;
        for (var line : pin.lines()) {
            graphics.drawString(font, line, 0, titleY, CREAM, true);
            titleY += ROW;
        }
        int countY = y + pin.countRow() * ROW;
        graphics.drawString(font, pin.count(), width - pin.countWidth(), countY, color, true);
        int fill = Math.clamp((int) ((long) width * entry.progress() / Math.max(1, entry.goal())), 0, width);
        int barY = countY + ROW + 1;
        graphics.fill(0, barY, width, barY + 1, trackColor);
        if (fill > 0) graphics.fill(0, barY, fill, barY + 1, color);
    }

    private static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    private record Info(String label, String value) {}

    private record Layout(int height, int visibleRows, List<PinnedMission> pins) {}

    private record PinnedMission(MissionPackets.Entry entry, List<FormattedCharSequence> lines, String count,
                                 int countWidth, int countRow) {
        int height() {
            return (countRow + 1) * ROW + PIN_BAR_SPACE;
        }
    }
}
