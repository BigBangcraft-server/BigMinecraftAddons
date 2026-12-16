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
    private static final int PIN_HEIGHT = 15;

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

        int height = STATS_TOP + rows.size() * ROW;
        if (!pins.isEmpty()) height += PIN_GAP + PIN_HEADING + pins.size() * PIN_HEIGHT;
        if (height + 56 > graphics.guiHeight()) {
            // Keep pinned progress readable on small windows. Omit secondary statistics first.
            int maxRows = Math.max(1, rows.size() - (height + 56 - graphics.guiHeight() + ROW - 1) / ROW);
            height -= (rows.size() - maxRows) * ROW;
            rows.subList(maxRows, rows.size()).clear();
        }
        if (height + 36 > graphics.guiHeight()) return;
        int left = MARGIN;
        boolean right = settings.corner().endsWith("right") && client.player.level().getScoreboard()
                .getDisplayObjective(DisplaySlot.SIDEBAR) == null;
        int bottom = Math.max(MARGIN, graphics.guiHeight() - height - 48);
        int y = switch (settings.corner()) {
            case "middle_right" -> Math.max(MARGIN, (graphics.guiHeight() - height) / 2);
            case "bottom_left", "bottom_right" -> bottom;
            default -> MARGIN;
        };
        if (settings.corner().equals("middle_right") && minimapVisible.getAsBoolean()) {
            // The modpack's upper-right map needs space for its labels below the frame.
            int belowMinimap = graphics.guiHeight() / 3 + 24;
            if (right && belowMinimap <= bottom) {
                y = Math.max(y, belowMinimap);
            } else {
                right = false;
                left += 44;
            }
        }
        int width = Math.min(settings.width(), graphics.guiWidth() / 2 - MARGIN - left);
        if (width < 96) return;
        int x = right ? graphics.guiWidth() - width - MARGIN : left;
        String server = status == null || status.title().isBlank() ? text("hud_server").getString()
                : ChatFormatting.stripFormatting(status.title());
        var names = server.split("\\s*\\|\\s*", 2);
        var title = Component.literal(fit(font, names[0], width - 8))
                .withStyle(ChatFormatting.BOLD);
        graphics.drawString(font, title, x, y, GOLD, true);
        String subtitle = names.length > 1 ? names[1] : client.player.getGameProfile().getName();
        graphics.drawString(font, fit(font, subtitle, width), x, y + ROW, MUTED, true);

        int lineY = y + STATS_TOP;
        for (var row : rows) {
            String value = fit(font, row.value(), width / 2);
            int valueWidth = font.width(value);
            graphics.drawString(font, fit(font, row.label(), width - valueWidth - 4), x, lineY, MUTED, true);
            graphics.drawString(font, value, x + width - valueWidth, lineY, CREAM, true);
            lineY += ROW;
        }
        if (!pins.isEmpty()) {
            lineY += PIN_GAP;
            graphics.drawString(font, fit(font, text("hud_pins").getString(), width), x, lineY, GOLD, true);
            lineY += PIN_HEADING;
            int trackColor = (settings.opacity() * 255 / 100 << 24) | TRACK;
            for (var entry : pins) {
                drawPin(graphics, font, entry, x, lineY, width, trackColor);
                lineY += PIN_HEIGHT;
            }
        }
    }

    private static void drawPin(GuiGraphics graphics, Font font, MissionPackets.Entry entry, int x, int y, int width,
                                int trackColor) {
        var count = entry.progress() + "/" + entry.goal();
        int countWidth = font.width(count);
        int color = entry.progress() >= entry.goal() ? GREEN : GOLD;
        graphics.drawString(font, fit(font, MissionClient.catalogText(entry.title()), width - countWidth - 6), x, y, CREAM, true);
        graphics.drawString(font, count, x + width - countWidth, y, color, true);
        int fill = Math.clamp((int) ((long) width * entry.progress() / Math.max(1, entry.goal())), 0, width);
        graphics.fill(x, y + 11, x + width, y + 12, trackColor);
        if (fill > 0) graphics.fill(x, y + 11, x + fill, y + 12, color);
    }

    private static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    private record Info(String label, String value) {}
}
