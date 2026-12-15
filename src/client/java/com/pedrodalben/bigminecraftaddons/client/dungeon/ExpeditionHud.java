package com.pedrodalben.bigminecraftaddons.client.dungeon;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.dungeon.DungeonDisplay;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Expedition panel. The server owns every counter. Nothing is read from chat or titles. */
public final class ExpeditionHud {
    private static final ResourceLocation ART = BigMinecraftAddons.id("textures/gui/expedition.png");
    private static final int GOLD = 0xfff5c478, WHITE = 0xfff5f0df, DIM = 0xffadbfbe;
    private static final int TIDE = 0xff69e3d2, CORAL = 0xffff9075;
    private static final int WIDTH = 176;
    private static CompoundTag state;
    private static long received;
    private static int receivedTick;
    private static String clock;

    private ExpeditionHud() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(DungeonDisplay.ChestCapability.TYPE, (packet, context) -> {});
        ClientPlayNetworking.registerGlobalReceiver(DungeonDisplay.Status.TYPE, (packet, context) -> {
            state = packet.data().isEmpty() ? null : packet.data();
            received = Util.getMillis();
            var player = Minecraft.getInstance().player;
            receivedTick = player == null ? 0 : player.tickCount;
            int seconds = packet.data().getInt("seconds");
            clock = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state = null);
        HudRenderCallback.EVENT.register((graphics, delta) -> draw(graphics, Minecraft.getInstance()));
    }

    public static boolean active() {
        return state != null && Util.getMillis() - received < 8000;
    }

    public static float bandageProgress(int tick, float partialTick) {
        if (!active() || !state.contains("healing")) return 0;
        int duration = Math.max(1, state.getInt("healDuration"));
        float remaining = state.getInt("healing") - Math.max(0, tick - receivedTick + partialTick);
        return Math.clamp(1 - remaining / duration, 0f, 1f);
    }

    private static void text(GuiGraphics g, Font font, String value, int left, int top, int width, int color) {
        if (width < 8) return;
        if (font.width(value) > width) value = font.plainSubstrByWidth(value, width - font.width("…")) + "…";
        g.drawString(font, value, left, top, color, false);
    }

    private static int right(GuiGraphics g, Font font, String value, int y, int color) {
        int x = WIDTH - 8 - font.width(value);
        g.drawString(font, value, x, y, color, false);
        return x;
    }

    private static void gauge(GuiGraphics g, int y, long amount, long maximum, int color) {
        int span = WIDTH - 16;
        int pixels = maximum <= 0 ? span : (int) Math.round(span * Math.clamp((double) amount / maximum, 0, 1));
        g.fill(8, y, WIDTH - 8, y + 4, 0xff364950);
        g.fill(8, y, 8 + pixels, y + 4, color);
        g.fill(8, y, 8 + pixels, y + 1, 0x55ffffff);
        g.fill(8, y + 3, 8 + pixels, y + 4, 0x55051422);
        for (int x = 24; x < WIDTH - 8; x += 16) g.fill(x, y, x + 1, y + 4, 0x880a1b28);
    }

    private static void frame(GuiGraphics g, int height) {
        g.fill(2, 0, WIDTH - 2, height, 0xe0091822);
        g.fill(0, 2, 2, height - 2, 0xe0091822);
        g.fill(WIDTH - 2, 2, WIDTH, height - 2, 0xe0091822);
        g.fillGradient(2, 2, WIDTH - 2, 27, 0xee254651, 0xbb122d3a);
        g.fill(4, 0, WIDTH - 4, 1, 0xffb68650);
        g.fill(4, height - 1, WIDTH - 4, height, 0xff88643e);
        g.fill(6, 27, WIDTH - 6, 28, 0xff4d5650);
        for (int x : new int[]{1, WIDTH - 4}) {
            g.fill(x, 1, x + 3, 4, GOLD);
            g.fill(x, height - 4, x + 3, height - 1, GOLD);
        }
        g.blit(ART, 6, 3, 0, 0, 22, 22, 64, 32);
    }

    @SuppressWarnings("deprecation")
    private static void draw(GuiGraphics g, Minecraft client) {
        if (!active() || client.player == null || client.options.hideGui || client.screen != null
                || client.getDebugOverlay().showDebugScreen() || CobblemonClient.INSTANCE.getBattle() != null) return;
        CompoundTag s = state;
        String phase = s.getString("phase");
        if (phase.equals("BATTLE")) return;
        Font f = client.font;
        if (s.contains("healing")) {
            float progress = bandageProgress(client.player.tickCount, 0);
            int cx = g.guiWidth() / 2, y = g.guiHeight() / 2 + 18;
            g.fill(cx - 40, y, cx + 40, y + 3, 0xcc091822);
            g.fill(cx - 40, y, cx - 40 + Math.round(80 * progress), y + 3, TIDE);
            g.drawCenteredString(f, "Aplicando curativo", cx, y + 6, WHITE);
        }
        boolean partner = s.getInt("maxHp") > 0;
        int height = partner ? 112 : 92;
        // Keep clear of the party column on short displays and the minimap on the right.
        int x = g.guiHeight() < 450 ? 68 : 8;
        g.pose().pushPose();
        g.pose().translate(x, 5, 0);
        if (g.guiWidth() < 384 || g.guiHeight() < 280) {
            compact(g, f, s, phase);
            g.pose().popPose();
            return;
        }
        frame(g, height);
        int seconds = s.getInt("seconds");
        int time = right(g, f, clock, 7, seconds <= 60 ? CORAL : GOLD);
        text(g, f, s.getString("map"), 32, 7, time - 36, WHITE);
        int grade = right(g, f, s.getString("grade"), 18, TIDE);
        text(g, f, phase.equals("LOBBY") ? "Preparação" : phase.equals("WON") ? "Vitória" : s.getString("room"),
                32, 18, grade - 36, DIM);

        long earned = s.getLong("earned");
        int target = s.getInt("target");
        text(g, f, "Nível " + s.getInt("level"), 8, 33, 65, GOLD);
        right(g, f, target == 0 ? "Nível máximo" : earned + " / " + target + " XP", 33, WHITE);
        gauge(g, 44, earned, target, TIDE);

        int waves = s.getInt("waves");
        g.blit(ART, 7, 53, 24, 0, 10, 10, 64, 32);
        String stage = s.getBoolean("extra") ? "Desafio" : "Horda " + s.getInt("horde") + "/" + s.getInt("hordes");
        text(g, f, stage, 20, 54, 72, WHITE);
        right(g, f, waves > 0 ? "Onda " + s.getInt("wave") + "/" + waves
                : "Baús " + s.getInt("opened") + "/" + s.getInt("hordes"), 54, GOLD);

        String objective = s.getString("objective");
        if (waves > 0) {
            int left = s.getInt("remaining");
            int total = s.getInt("total");
            gauge(g, 66, total - left, total, GOLD);
            if (phase.equals("WAVE")) {
                objective = left == 1 ? "1 inimigo restante" : left + " inimigos restantes";
            }
        } else if (phase.equals("GUARDIAN")) {
            gauge(g, 66, s.getInt("boss"), s.getInt("maxBoss"), CORAL);
            objective += "  " + s.getInt("boss") + "/" + s.getInt("maxBoss") + " HP";
        } else {
            gauge(g, 66, s.getInt("opened"), s.getInt("hordes"), GOLD);
        }
        int limit = WIDTH - 8;
        if (phase.equals("WAVE")) {
            limit = right(g, f, Integer.toString(s.getInt("kills")), 76, GOLD) - 12;
            g.blit(ART, limit, 75, 36, 0, 10, 10, 64, 32);
        }
        text(g, f, objective, 8, 76, limit - 10, DIM);
        if (partner) {
            int hp = s.getInt("hp"), maxHp = s.getInt("maxHp");
            int color = hp * 4 <= maxHp ? CORAL : TIDE;
            int end = right(g, f, hp + "/" + maxHp + " HP", 90, color);
            g.blit(ART, 7, 89, s.getBoolean("advance") ? 24 : 48, 0, 10, 10, 64, 32);
            text(g, f, s.getString("partner"), 20, 90, end - 24, WHITE);
            gauge(g, 101, hp, maxHp, color);
        }
        g.pose().popPose();
    }

    private static void compact(GuiGraphics g, Font f, CompoundTag s, String phase) {
        int w = Math.min(WIDTH, g.guiWidth() - 200);
        int hp = s.getInt("maxHp");
        int h = hp > 0 ? 78 : 64;
        g.fill(0, 0, w, h, 0xe0091822);
        g.fill(0, 0, w, 1, GOLD);
        g.fill(0, h - 1, w, h, 0xff88643e);
        text(g, f, s.getString("room"), 5, 5, w - 39, WHITE);
        g.drawString(f, clock, w - 5 - f.width(clock), 5, GOLD, false);
        int target = s.getInt("target");
        long xp = s.getLong("earned");
        String amount = target == 0 ? "Máximo" : xp + "/" + target + " XP";
        String level = "Nv. " + s.getInt("level");
        g.drawString(f, level, 5, 18, GOLD, false);
        text(g, f, amount, Math.max(10 + f.width(level), w - 5 - f.width(amount)), 18, w - 15 - f.width(level), TIDE);
        int span = w - 10;
        g.fill(5, 29, w - 5, 32, 0xff364950);
        g.fill(5, 29, 5 + (target == 0 ? span : (int) Math.clamp(span * xp / target, 0L, span)), 32, TIDE);
        String stage = s.getBoolean("extra") ? "Desafio" : "Horda " + s.getInt("horde") + "/" + s.getInt("hordes");
        String wave = s.getInt("waves") > 0 ? "Onda " + s.getInt("wave") + "/" + s.getInt("waves")
                : "Baús " + s.getInt("opened") + "/" + s.getInt("hordes");
        text(g, f, stage, 5, 37, span - f.width(wave) - 4, WHITE);
        g.drawString(f, wave, w - 5 - f.width(wave), 37, GOLD, false);
        String goal = switch (phase) {
            case "WAVE" -> "Restantes · " + s.getInt("remaining");
            case "GUARDIAN" -> s.getInt("boss") + "/" + s.getInt("maxBoss") + " HP";
            default -> s.getString("objective");
        };
        text(g, f, goal, 5, 50, span, DIM);
        if (hp > 0) {
            String value = s.getInt("hp") + "/" + hp + " HP";
            text(g, f, s.getString("partner"), 5, 64, span - f.width(value) - 3, WHITE);
            g.drawString(f, value, w - 5 - f.width(value), 64, s.getInt("hp") * 4 <= hp ? CORAL : TIDE, false);
        }
    }
}
