package com.pedrodalben.bigminecraftaddons.client.screen;

import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import net.minecraft.network.chat.Component;

/** Central pages are modal screens, including those backed by a server menu. */
public abstract class TrainerScreen extends BaseOwoScreen<FlowLayout> {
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

    protected final int panelWidth() {
        return Math.min(width - 16, Math.clamp(width * 82 / 100, 304, 396));
    }

    protected final int panelHeight() {
        return Math.min(height - 16, Math.clamp(height * 88 / 100, 212, 292));
    }
}
