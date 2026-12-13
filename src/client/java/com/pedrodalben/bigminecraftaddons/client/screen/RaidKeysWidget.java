package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.raid.RaidKeyItem;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIDrawContext;
import io.wispforest.owo.ui.core.Sizing;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Read-only inventory view. Selecting a tier never moves items or requests admission. */
final class RaidKeysWidget {
    private final FlowLayout root = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(5);
    private final MenuTheme theme;
    private final int[] counts = new int[RaidKeyItem.tierCount() + 1];
    private final int[] totals = new int[counts.length];
    private final Component[] quantities = new Component[counts.length];
    private final LabelComponent name;
    private final LabelComponent status;
    private int selected;
    private int held;

    RaidKeysWidget(List<Integer> tiers, MenuTheme theme, int accent, boolean compact) {
        this.theme = theme;
        var heading = compact ? Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(3)
                : MenuScreen.row(Sizing.content());
        var title = MenuScreen.label(text("title").copy().withStyle(ChatFormatting.BOLD), theme.colors.text());
        title.horizontalSizing(compact ? Sizing.fill() : Sizing.expand());
        heading.child(title).child(MenuScreen.label(text("select"), theme.colors.muted()));
        root.child(heading);

        int columns = compact ? 2 : tiers.size();
        for (int start = 0; start < tiers.size(); start += columns) {
            var row = MenuScreen.row(Sizing.fixed(54)).gap(4);
            for (int i = 0; i < columns && start + i < tiers.size(); i++) {
                int tier = tiers.get(start + i);
                ItemStack icon = new ItemStack(RaidKeyItem.forTier(tier));
                Component level = text("tier", tier);
                ButtonComponent button = Components.button(Component.empty(), pressed -> select(tier))
                        .renderer((context, tile, delta) -> drawTile(context, tile, tier, icon, level));
                button.sizing(Sizing.expand(100 * (i + 1) / columns - 100 * i / columns), Sizing.fill());
                row.child(button);
            }
            root.child(row);
        }

        var details = compact ? Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(4)
                : MenuScreen.row(Sizing.content());
        details.padding(Insets.of(6));
        details.surface(theme.card);
        name = MenuScreen.label(Component.empty(), theme.colors.text());
        name.horizontalSizing(compact ? Sizing.fill() : Sizing.expand());
        status = MenuScreen.label(Component.empty(), accent);
        if (compact) {
            status.horizontalSizing(Sizing.fill());
        }
        root.child(details.child(name).child(status));
        update();
        select(tiers.contains(held) ? held : tiers.getFirst());
    }

    FlowLayout root() {
        return root;
    }

    void update() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        var inventory = player.getInventory();
        Arrays.fill(totals, 0);
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof RaidKeyItem key) {
                totals[key.tier()] += stack.getCount();
            }
        }
        int current = player.getMainHandItem().getItem() instanceof RaidKeyItem key ? key.tier() : 0;
        boolean changed = held != current;
        held = current;
        for (int tier = 1; tier < counts.length; tier++) {
            if (quantities[tier] == null || counts[tier] != totals[tier]) {
                counts[tier] = totals[tier];
                quantities[tier] = Component.literal("× " + counts[tier]);
                changed |= selected == tier;
            }
        }
        if (changed && selected != 0) {
            select(selected);
        }
    }

    private void select(int tier) {
        selected = tier;
        name.text(RaidKeyItem.forTier(tier).getDescription());
        name.color(Color.ofRgb(RaidKeyItem.forTier(tier).color()));
        status.text(text(held == tier ? "held" : counts[tier] == 0 ? "missing" : "stored"));
    }

    private void drawTile(OwoUIDrawContext context, ButtonComponent button, int tier, ItemStack icon, Component level) {
        int x = button.getX();
        int y = button.getY();
        int w = button.getWidth();
        int h = button.getHeight();
        int center = x + w / 2;
        int color = 0xFF000000 | RaidKeyItem.forTier(tier).color();
        var palette = theme.colors;
        int fill = button.isHoveredOrFocused() ? palette.buttonHover()
                : selected == tier ? palette.emphasizedButton()
                : counts[tier] > 0 ? palette.occupiedSlot() : palette.emptySlot();
        context.fill(x, y, x + w, y + h, fill);
        context.renderOutline(x, y, w, h, selected == tier || button.isHoveredOrFocused() ? color : palette.border());
        context.fill(x + 3, y + 1, x + w - 3, y + 2, color);
        var font = Minecraft.getInstance().font;
        context.drawString(font, level, center - font.width(level) / 2, y + 5, palette.text(), false);
        context.pose().pushPose();
        context.pose().translate(center - 12, y + 14, 0);
        context.pose().scale(1.5f, 1.5f, 1);
        context.renderItem(icon, 0, 0);
        context.pose().popPose();
        Component count = quantities[tier];
        context.drawString(font, count, center - font.width(count) / 2, y + 41,
                counts[tier] > 0 ? palette.text() : palette.muted(), false);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.raid_keys." + key, args);
    }
}
