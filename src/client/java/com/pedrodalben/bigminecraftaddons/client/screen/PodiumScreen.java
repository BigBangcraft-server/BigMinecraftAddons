package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

/** The server supplies all names, places, scores and filter actions through service_v1. */
public final class PodiumScreen extends Screen implements MenuAccess<ServiceMenu> {
    private static final int INK = 0xff0c2036, TILE = 0xff19364f, EDGE = 0xff43657e,
            PAPER = 0xfff4f9ff, SUB = 0xffc0dbea, MINT = 0xff70f2db, GOLD = 0xffffd685;
    private static final int[] MEDALS = {GOLD, 0xffcdeaff, 0xffffaa81};
    private final ServiceMenu menu;
    private final Map<String, CompletableFuture<PlayerSkin>> faces = new HashMap<>();
    private final long start = System.nanoTime();
    private int x, y, w, h, top, foot, bar, revision;
    private boolean pending;

    static boolean accepts(ServiceMenu menu) {
        return menu.size == 54 && menu.page.toString().equals("bigbangleaderboards:podium_v1")
                && !Boolean.getBoolean("bigminecraftaddons.legacyRanking");
    }

    PodiumScreen(ServiceMenu menu, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override public ServiceMenu getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        if (minecraft.player != null && minecraft.player.containerMenu == menu) minecraft.player.closeContainer();
        else super.onClose();
    }
    @Override public void removed() {
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }
    @Override public void tick() {
        if (minecraft.player == null || minecraft.player.containerMenu != menu || !minecraft.player.isAlive()) {
            onClose();
        } else if (revision != menu.revision()) {
            pending = false;
            rebuildWidgets();
        }
    }

    private ItemStack item(int slot) { return menu.getSlot(menu.position(slot)).getItem(); }
    private String name(int slot) { return item(slot).isEmpty() ? "" : item(slot).getHoverName().getString(); }
    private String line(int slot, int i) {
        var lines = item(slot).getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        return i < lines.size() ? lines.get(i).getString() : "";
    }

    private void send(int slot) {
        if (pending || !menu.allows(slot, 0) || minecraft.screen != this || minecraft.player == null
                || minecraft.player.containerMenu != menu || minecraft.gameMode == null) return;
        pending = true;
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, menu.position(slot), 0,
                ClickType.PICKUP, minecraft.player);
    }

    @Override protected void init() {
        revision = menu.revision();
        w = Math.min(508, width - 20);
        h = Math.min(330, height - (height >= 275 ? 36 : 20));
        x = (width - w) / 2;
        y = (height - h) / 2;
        bar = Math.clamp((h - 114) / 6, 16, 23);
        foot = y + h - bar - 6;
        control(x + w - 22, y, 22, bar, -1);
        top = y + bar + 3;
        row(0, 4, "");
        if (menu.highlighted(3)) {
            row(9, 6, "");
            row(18, 6, "");
            row(27, 6, "");
        } else {
            row(9, 4, "");
            row(18, 4, "Período");
            row(27, 5, "Nível");
        }
        top += 3;
        for (int slot = 36; slot <= 40; slot++) {
            String nick = name(slot);
            if (nick.matches("[A-Za-z0-9_]{1,16}") && minecraft.getConnection().getPlayerInfo(nick) == null)
                faces.computeIfAbsent(nick, n -> SkullBlockEntity.fetchGameProfile(n)
                        .thenComposeAsync(profile -> profile.map(minecraft.getSkinManager()::getOrLoad)
                                .orElseGet(() -> CompletableFuture.completedFuture(null)), minecraft)
                        .exceptionally(error -> null));
        }
    }

    private void row(int first, int count, String label) {
        var slots = new ArrayList<Integer>();
        for (int i = first; i < first + count; i++) if (!item(i).isEmpty()) slots.add(i);
        if (slots.isEmpty()) return;
        int inset = label.isEmpty() ? 0 : 45;
        int step = w - inset + 3;
        for (int i = 0; i < slots.size(); i++) {
            int left = i * step / slots.size(), right = (i + 1) * step / slots.size();
            control(x + inset + left, top, right - left - 3, bar - 2, slots.get(i));
        }
        top += bar;
    }

    private void control(int left, int up, int width, int height, int slot) {
        boolean close = slot == -1, selected = !close && menu.highlighted(slot);
        boolean category = !close && slot < 4;
        String label = close ? "×" : name(slot);
        var button = new Button(left, up, width, height, Component.literal(label),
                b -> { if (close) onClose(); else send(slot); }, message -> message.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int color = selected ? MINT : isHoveredOrFocused() ? GOLD : category ? EDGE : TILE;
                g.fill(left, up, left + width, up + height, color);
                g.fill(left, up, left + width, up + height - 1,
                        selected ? 0xff18535e : isHoveredOrFocused() ? 0xff30506a : TILE);
                int inset = category && height >= 16 ? 18 : 0;
                if (inset > 0) g.renderItem(item(slot), left + 3, up + height / 2 - 8);
                center(g, label, left + (width + inset) / 2, up + (height - 8) / 2,
                        width - inset - 4, selected ? MINT : PAPER);
            }
        };
        button.active = close || menu.allows(slot, 0);
        addRenderableWidget(button);
    }

    private void center(GuiGraphics g, String text, int cx, int up, int limit, int color) {
        float scale = Math.min(1f, limit / (float)Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(cx, up + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    private void face(GuiGraphics g, String nick, int left, int up, int size, int border) {
        var info = minecraft.getConnection().getPlayerInfo(nick);
        var future = faces.get(nick);
        PlayerSkin skin = info != null ? info.getSkin() : future != null ? future.getNow(null) : null;
        if (skin == null) skin = DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(
                ("OfflinePlayer:" + nick).getBytes(StandardCharsets.UTF_8)));
        g.fill(left - 1, up - 1, left + size + 1, up + size + 1, border);
        PlayerFaceRenderer.draw(g, skin, left, up, size);
    }

    private void medal(GuiGraphics g, int index, int column, int bottom, double seconds) {
        int slot = 36 + index;
        if (item(slot).isEmpty()) return;
        int left = x + column * w / 3, right = x + (column + 1) * w / 3 - 2;
        int cx = (left + right) / 2, limit = right - left - 6, color = MEDALS[index];
        int up = top + (index == 0 ? 0 : index == 1 ? 5 : 9);
        int size = Math.clamp(bottom - up - 44, 12, index == 0 ? 48 : 36);
        g.fillGradient(left, up, right, bottom, index == 0 ? 0xff59472e : 0xff264561, TILE);
        g.fill(left, up, right, up + 2, color);
        center(g, index == 0 ? "★  " + line(slot, 0) + "  ★" : line(slot, 0), cx, up + 5, limit, color);
        int bob = (int)Math.round(Math.sin(seconds * 2.8 + index) * 1.4);
        face(g, name(slot), cx - size / 2, (up + bottom - size - 7) / 2 + bob, size, color);
        center(g, name(slot), cx, bottom - 22, limit, PAPER);
        center(g, line(slot, 1), cx, bottom - 11, limit, color);
    }

    private void runner(GuiGraphics g, int slot, int up) {
        if (item(slot).isEmpty()) return;
        int cy = up + bar / 2;
        g.fill(x, up, x + w, up + bar - 2, TILE);
        center(g, line(slot, 0), x + 15, cy - 5, 26, SUB);
        face(g, name(slot), x + 31, up + 1, bar - 5, EDGE);
        g.drawString(font, name(slot), x + 34 + bar, cy - 5, PAPER);
        center(g, line(slot, 1), x + w - 65, cy - 5, 122, SUB);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        double seconds = (System.nanoTime() - start) * 1e-9;
        g.fill(0, 0, width, height, 0xb5030a16);
        g.fill(x - 6, y - 6, x + w + 6, y + h + 6, EDGE);
        g.fill(x - 5, y - 5, x + w + 5, y + h + 5, INK);
        g.fill(x - 5, y - 5, x + w + 5, y - 3, GOLD);
        int cy = y + bar / 2 - 4;
        g.drawString(font, "TOP 5", x + 3, cy, GOLD);
        center(g, title.getString().replace("Poder geral • Geral", "Poder geral"), x + w / 2, cy, w - 84, PAPER);
        if (!menu.highlighted(3) && !item(18).isEmpty()) g.drawString(font, "Período", x + 1, cy + 3 * bar + 2, SUB);
        if (!menu.highlighted(3) && !item(27).isEmpty()) g.drawString(font, "Nível", x + 1, cy + 4 * bar + 2, SUB);
        if (revision == 0 || pending || !item(46).isEmpty()) {
            String status = revision == 0 || pending ? "Carregando…" : name(46);
            center(g, status, x + w / 2, (top + foot) / 2, w - 12, SUB);
        } else {
            int end = foot - 2 * bar - 6;
            medal(g, 1, 0, end, seconds);
            medal(g, 0, 1, end, seconds);
            medal(g, 2, 2, end, seconds);
            runner(g, 39, end + 3);
            runner(g, 40, end + bar + 3);
        }
        g.fillGradient(x, foot, x + w, y + h, 0xff1c555d, 0xff133c4a);
        g.fill(x, foot, x + 2, y + h, MINT);
        int mid = foot + (bar + 6) / 2;
        if (minecraft.player != null) face(g, minecraft.player.getGameProfile().getName(), x + 6, foot + 3, bar, MINT);
        g.drawString(font, "Minha colocação", x + bar + 11, mid - 4, MINT);
        center(g, line(45, 0), x + w / 2, mid - 4, w / 4, PAPER);
        center(g, line(45, 1), x + w - 65, mid - 4, 122, MINT);
        super.render(g, mx, my, partial);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}
}
