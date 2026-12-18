package com.pedrodalben.bigminecraftaddons.client.screen;

import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;

/** Central pages are modal screens, including those backed by a server menu. */
public abstract class TrainerScreen extends BaseOwoScreen<FlowLayout> {
    protected FlowLayout phonePanel;
    TrainerScreen(Component title) {
        super(title);
    }

    @Override protected OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, Containers::verticalFlow);
    }

    @Override protected void init() {
        // Rebuild at the new GUI scale, including cards, scrollbars and input bounds.
        if (uiAdapter != null) {
            uiAdapter.dispose();
            uiAdapter = null;
        }
        super.init();
    }

    @Override public boolean isPauseScreen() {
        return false;
    }

    private boolean overHome(double x, double y) {
        if (phonePanel == null) return false;
        int middle = phonePanel.x() + phonePanel.width() / 2;
        int bottom = phonePanel.y() + phonePanel.height() + 6;
        return x >= middle - 25 && x < middle + 25 && y >= bottom - 10 && y < bottom + 2;
    }

    protected void phoneHome() {
        MenuFiles.openDefault(minecraft);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && overHome(x, y)) {
            phoneHome();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        if (overHome(mouseX, mouseY)) {
            int middle = phonePanel.x() + phonePanel.width() / 2;
            int bottom = phonePanel.y() + phonePanel.height() + 6;
            TrainerCase.cut(graphics, middle - 16, bottom - 8, 32, 6, 2, 0xFF28DDF4);
            graphics.renderTooltip(font, Component.literal("Início"), mouseX, mouseY);
        }
    }

    protected final int panelWidth() {
        return Math.min(width - 16, Math.clamp(width * 82 / 100, 304, 396));
    }

    protected final int panelHeight() {
        return Math.min(height - 16, Math.clamp(height * 88 / 100, 212, 292));
    }
}
