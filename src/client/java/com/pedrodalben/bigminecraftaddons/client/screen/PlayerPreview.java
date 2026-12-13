package com.pedrodalben.bigminecraftaddons.client.screen;

import io.wispforest.owo.ui.base.BaseComponent;
import io.wispforest.owo.ui.core.OwoUIDrawContext;
import io.wispforest.owo.ui.core.Sizing;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;

final class PlayerPreview extends BaseComponent {
    private final MenuTheme theme;
    private final Supplier<Player> player;
    private final int frame, backdrop;

    PlayerPreview(MenuTheme theme, Supplier<Player> player) {
        this(theme, player, 0, 0);
    }

    PlayerPreview(MenuTheme theme, Supplier<Player> player, int frame, int backdrop) {
        this.frame = frame;
        this.backdrop = backdrop;
        this.theme = theme;
        this.player = player;
        sizing(Sizing.fill(), Sizing.expand());
    }

    @Override
    public void draw(OwoUIDrawContext context, int mouseX, int mouseY, float partialTicks, float delta) {
        int scale = Math.max(1, Math.min((height() - 14) / 2, width() / 2));
        int stand = y() + height() / 2 + scale - 3;
        theme.drawPreview(context, x(), y(), width(), height(), stand);
        if (backdrop != 0) {
            context.fillGradient(x() + 2, y() + 2, x() + width() - 2, stand + 2,
                    0xA0000000 | backdrop, 0x18000000 | backdrop);
        }
        if (frame != 0) context.renderOutline(x() + 1, y() + 1, width() - 2, height() - 2, 0xFF000000 | frame);
        Player entity = player.get();
        if (entity != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(context, x(), y(), x() + width(), y() + height(),
                    scale, 0.0625F, mouseX, mouseY, entity);
        }
    }
}
