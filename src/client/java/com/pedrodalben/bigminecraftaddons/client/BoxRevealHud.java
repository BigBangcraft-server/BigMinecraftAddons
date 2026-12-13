package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.item.BoxReveal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class BoxRevealHud {
    private static final long REVEAL_MS = 460;
    private static final long REST_MS = 2550;
    private static final long END_MS = 2880;
    private static final int ACCENT = 0xFFC87A;
    private static Reveal reveal;

    private record Reveal(long start, Component title, String caption, ItemStack reward) {}

    private BoxRevealHud() {}

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(BoxReveal.TYPE, (payload, context) -> {
            var reward = payload.reward();
            if (reward.isEmpty()) return;
            reveal = new Reveal(Util.getMillis(), Component.translatable("message.bigminecraftaddons.field.box_title"),
                    Component.translatable("message.bigminecraftaddons.field.revealed", reward.getCount(), reward.getHoverName()).getString(),
                    reward);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reveal = null);
        HudRenderCallback.EVENT.register((graphics, partialTick) -> draw(graphics));
    }

    private static void draw(GuiGraphics graphics) {
        var current = reveal;
        if (current == null) return;
        long age = Util.getMillis() - current.start;
        if (age >= END_MS) {
            reveal = null;
            return;
        }
        var font = Minecraft.getInstance().font;
        if (graphics.guiWidth() < 64) return;
        int width = Math.min(graphics.guiWidth() - 16, Math.max(138, font.width(current.caption) + 48));
        int left = (graphics.guiWidth() - width) / 2;
        int top = 18;
        int alpha = age < REST_MS ? 255 : (int) Math.max(0, (END_MS - age) * 255 / (END_MS - REST_MS));
        if (alpha < 24) return;
        graphics.fill(left, top, left + width, top + 33, color(0x241E32, alpha * 88 / 100));
        graphics.renderOutline(left, top, width, 33, color(ACCENT, alpha));
        if (age < REVEAL_MS) {
            int filled = (int) ((width - 18) * age / REVEAL_MS);
            graphics.drawCenteredString(font, current.title, graphics.guiWidth() / 2, top + 7, 0xFFFAEACE);
            graphics.fill(left + 9, top + 22, left + 9 + filled, top + 24, 0xFFFFC87A);
            return;
        }
        graphics.renderItem(current.reward, left + 10, top + 8);
        graphics.drawString(font, current.title, left + 34, top + 6, color(ACCENT, alpha), false);
        String caption = font.width(current.caption) <= width - 42 ? current.caption
                : font.plainSubstrByWidth(current.caption, width - 42);
        graphics.drawString(font, caption, left + 34, top + 18, color(0xFAEACE, alpha), false);
    }

    private static int color(int rgb, int alpha) {
        return (alpha << 24) | rgb;
    }
}
