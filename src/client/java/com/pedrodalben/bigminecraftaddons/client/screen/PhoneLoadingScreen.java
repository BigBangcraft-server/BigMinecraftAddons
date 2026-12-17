package com.pedrodalben.bigminecraftaddons.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A pending request can be cancelled without allowing a late response to replace another screen. */
final class PhoneLoadingScreen extends Screen {
    private final long request;
    private int ticks;

    PhoneLoadingScreen(long request) {
        super(Component.literal("Abrindo o celular"));
        this.request = request;
    }

    long request() { return request; }

    @Override public void tick() {
        if (++ticks >= 100 && minecraft != null && minecraft.screen == this) {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.literal("Servidor demorou a responder. Abrindo a Central anterior."), false);
            }
            MenuFiles.openLegacyDefault(minecraft);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 4, 0xFFFFFFFF);
    }

    @Override public boolean isPauseScreen() { return false; }
}
