package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.core.OwoUIDrawContext;
import io.wispforest.owo.ui.core.Surface;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

enum MenuTheme implements StringRepresentable {
    CHRISTMAS(new Palette(
            0xFFFFF3DE, 0xFFC5D6C8, 0xFF65846E, // Text and outline
            0x9B101B1A, 0xFF213D32, 0xFF13251F, // Overlay and frame gradient
            0xFF224436, 0xFF2A503E, 0xFF192F27, 0xFF733644, 0xFF122821, // Surfaces
            0xFF2A473A, 0xFF3C5C49, 0xFF793746, 0xFF994958, 0xFF263831)), // Buttons
    CLASSIC(new Palette(
            0xFFF2F6EA, 0xFFB4C9BF, 0xFF48685B,
            0xA0101614, 0xFF1C3029, 0xFF131F1D,
            0xFF23352F, 0xFF1B2B26, 0xFF1B2B26, 0xFF23352F, 0xFF14231D,
            0xFF293C35, 0xFF49675A, 0xFF395649, 0xFF49675A, 0xFF24312C));

    private static final ResourceLocation GARLAND = BigMinecraftAddons.id("christmas/garland");
    private static final ResourceLocation WINTER_PREVIEW = BigMinecraftAddons.id("christmas/winter_preview");

    final Palette colors;
    final Surface overlay;
    final Surface card;
    final Surface occupiedSlot;
    final Surface emptySlot;
    final Surface badge;
    final Surface track;

    MenuTheme(Palette colors) {
        this.colors = colors;
        overlay = Surface.flat(colors.overlay);
        card = panel(colors.card, colors.border);
        occupiedSlot = Surface.flat(colors.occupiedSlot);
        emptySlot = Surface.flat(colors.emptySlot);
        badge = panel(colors.badge, colors.border);
        track = Surface.flat(colors.track);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    Surface frame(int accent) {
        return (context, frame) -> {
            int x = frame.x();
            int y = frame.y();
            int right = x + frame.width();
            int bottom = y + frame.height();
            context.fillGradient(x, y, right, bottom, colors.frameTop, colors.frameBottom);
            context.renderOutline(x, y, frame.width(), frame.height(), colors.border);
            if (this == CHRISTMAS) {
                context.renderOutline(x + 2, y + 2, frame.width() - 4, frame.height() - 4, 0xFF365748);
                context.blitSprite(GARLAND, x + 4, y + 1, frame.width() - 8, 8);
                context.fill(x + 3, y + 1, x + 13, y + 2, 0xFFE5EFE4);
                context.fill(right - 13, y + 1, right - 3, y + 2, 0xFFE5EFE4);
                context.fill(x + 3, bottom - 3, x + 23, bottom - 2, 0xFFBA9863);
                context.fill(right - 23, bottom - 3, right - 3, bottom - 2, 0xFFBA9863);
            } else {
                context.fill(x + 1, y + 1, x + 40, y + 2, accent);
            }
        };
    }

    void drawButton(OwoUIDrawContext context, ButtonComponent button, ButtonRole role, int accent) {
        int x = button.getX();
        int y = button.getY();
        int width = button.getWidth();
        int height = button.getHeight();
        boolean enabled = button.active();
        boolean emphasized = role != ButtonRole.STANDARD;
        int background = !enabled ? colors.disabledButton : emphasized ? colors.emphasizedButton : colors.button;
        if (enabled && button.isHoveredOrFocused()) {
            background = emphasized ? colors.emphasizedHover : colors.buttonHover;
        }
        context.fill(x, y, x + width, y + height, background);
        int outline = button.isFocused() || (enabled && role == ButtonRole.ACTION) ? accent : colors.border;
        context.renderOutline(x, y, width, height, outline);
        if (role == ButtonRole.SELECTED_TAB) {
            context.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, accent);
        }
    }

    void drawPreview(OwoUIDrawContext context, int x, int y, int width, int height, int standY) {
        int right = x + width;
        int bottom = y + height;
        int center = x + width / 2;
        if (this == CHRISTMAS) {
            context.blitSprite(WINTER_PREVIEW, x, y, width, height);
            context.fill(center - 22, standY, center + 22, standY + 2, 0xFF96BDB6);
            context.fill(center - 17, standY + 2, center + 17, standY + 3, 0xFF638F8A);
        } else {
            context.fillGradient(x, y, right, bottom, 0xFF3B6054, 0xFF172822);
            context.fill(center - 22, standY, center + 22, standY + 2, 0xFF426B5A);
            context.fill(center - 17, standY + 2, center + 17, standY + 3, 0xFF0E1F1A);
        }
        context.renderOutline(x, y, width, height, colors.border);
    }

    private static Surface panel(int fill, int outline) {
        return Surface.flat(fill).and(Surface.outline(outline));
    }

    enum ButtonRole { STANDARD, SELECTED_TAB, ACTION }

    record Palette(int text, int muted, int border, int overlay, int frameTop, int frameBottom,
                   int card, int occupiedSlot, int emptySlot, int badge, int track,
                   int button, int buttonHover, int emphasizedButton, int emphasizedHover, int disabledButton) {}
}
