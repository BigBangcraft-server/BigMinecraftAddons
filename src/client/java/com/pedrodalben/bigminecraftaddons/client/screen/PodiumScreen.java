package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import net.minecraft.client.gui.components.EditBox;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private boolean pending, changed;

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
        } else if (changed || revision != menu.revision()) {
            changed = false;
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

    private int picker, group;
    private String search = "";
    private boolean skills() { return menu.highlighted(3); }

    private void pick(int slot) {
        picker = slot;
        search = "";
        group = 0;
        rebuildWidgets();
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 256 && picker != 0) { pick(0); return true; }
        return super.keyPressed(key, scan, modifiers);
    }

    private int active(int first, int last) {
        for (int i = first; i < last; i++) if (menu.highlighted(i)) return i;
        return first;
    }

    @Override protected void init() {
        revision = menu.revision();
        w = Math.min(498, width - 24);
        h = Math.min(332, height - 20);
        x = (width - w) / 2;
        y = (height - h) / 2;
        bar = Math.clamp((h - 92) / 7, 17, 25);
        foot = y + h - bar - 6;
        top = y + 3 * bar + 9;
        button(x+w-23, y, 23, "×", -1, false, this::onClose);
        if (picker != 0) {
            button(x, y, 57, "< Voltar", -1, false, () -> pick(0));
            options();
            return;
        }
        if (!item(50).isEmpty()) button(x, y, 45, "Início", -1, false, () -> send(50));
        if (!item(47).isEmpty()) button(x+w-88, y, 62, "Atualizar", -1, false, () -> send(47));
        for (int i = 0; i < 4; i++) {
            int slot = i;
            if (!item(i).isEmpty()) button(x+i*w/4, y+bar+2, w/4-2, name(i), i, menu.highlighted(i), () -> send(slot));
        }
        int second = skills() ? 0 : item(27).isEmpty() ? w/3 : w/4;
        int third = skills() || item(27).isEmpty() ? 0 : w/4;
        int row = y + bar*2 + 4;
        int metric = active(9, skills() ? 36 : 18);
        button(x, row, w-second-third-2, name(metric) + (skills() && metric != 9 ? "   ·   Geral" : "") + "   ▾",
                metric, false, () -> pick(9));
        if (second > 0) button(x+w-second-third, row, second-2, name(active(18,27))+"  ▾", active(18,27), false, () -> pick(18));
        if (third > 0) button(x+w-third, row, third-2, name(active(27,36))+"  ▾", active(27,36), false, () -> pick(27));
        if (!item(48).isEmpty()) button(x, foot-bar-2, 62, "< Anterior", -1, false, () -> send(48));
        if (!item(49).isEmpty()) button(x+w-62, foot-bar-2, 62, "Próxima >", -1, false, () -> send(49));
        for (int slot = 36; slot <= 40; slot++) {
            String nick = name(slot);
            if (nick.matches("[A-Za-z0-9_]{1,16}") && minecraft.getConnection().getPlayerInfo(nick) == null)
                faces.computeIfAbsent(nick, n -> SkullBlockEntity.fetchGameProfile(n)
                        .thenComposeAsync(profile -> profile.filter(p -> p.getName().equalsIgnoreCase(n) && p.getProperties().containsKey("textures")).map(minecraft.getSkinManager()::getOrLoad)
                                .orElseGet(() -> CompletableFuture.completedFuture(null)), minecraft)
                        .exceptionally(error -> null));
        }
    }

    private static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private int family(int slot) {
        var icon = item(slot).getItem();
        if (icon instanceof net.minecraft.world.item.SwordItem || icon instanceof net.minecraft.world.item.AxeItem
                || icon instanceof net.minecraft.world.item.ProjectileWeaponItem
                || icon == Items.MACE || icon == Items.TRIDENT
                || icon == Items.POINTED_DRIPSTONE || icon == Items.LEATHER) return 1;
        if (icon == Items.WHEAT || icon == Items.FISHING_ROD
                || icon == Items.OAK_LOG || icon == Items.IRON_SHOVEL
                || icon == Items.DIAMOND_PICKAXE) return 2;
        if (icon == Items.COMPASS || icon == Items.EGG || icon == Items.TARGET || icon == Items.SPYGLASS) return 4;
        return 3;
    }

    private void options() {
        int row = y + bar + 6;
        if (skills()) {
            int labelWidth = 64;
            var field = new EditBox(font, x+labelWidth, row, w-labelWidth-2, bar-3, Component.literal("Pesquisar"));
            field.setHint(Component.literal("Pesquisar habilidade…"));
            field.setValue(search);
            field.setResponder(value -> {
                search = value;
                changed = true;
            });
            addRenderableWidget(field);
            setInitialFocus(field);
            setFocused(field);
            field.moveCursorToEnd(false);
            row += bar + 3;
            String[] groups = {"Todas", "Combate", "Coleta", "Outras", "Pokémon"};
            for (int i=0; i<groups.length; i++) {
                int index = i;
                button(x+i*w/groups.length, row, w/groups.length-2, groups[i], -1, group == i, () -> { group = index; rebuildWidgets(); });
            }
            row += bar + 4;
        }
        int count = 0, columns = skills() ? 3 : 2;
        for (int i=picker; i<(skills() ? 36 : picker+9); i++) {
            if (item(i).isEmpty() || group != 0 && family(i) != group || !fold(name(i)).contains(fold(search))) continue;
            int slot = i;
            button(x+count%columns*w/columns, row+count/columns*bar, w/columns-2, name(i), i,
                    menu.highlighted(i), () -> { if (menu.highlighted(slot)) pick(0); else send(slot); });
            count++;
        }
        if (count == 0) button(x, row, w, "Nenhuma habilidade encontrada", -1, false, () -> {});
    }

    private void button(int left, int up, int width, String label, int icon, boolean selected, Runnable action) {
        int height = bar-2;
        addRenderableWidget(new Button(left, up, width, height, Component.literal(label),
                b -> action.run(), message -> message.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int color = selected ? MINT : isHoveredOrFocused() ? GOLD : EDGE;
                g.fillGradient(left, up, left+width, up+height, selected ? 0xff216268 : isHoveredOrFocused() ? 0xff365d77 : 0xff244760, TILE);
                g.fill(left, up+height-1, left+width, up+height, color);
                int inset = icon >= 0 ? 18 : 0;
                if (icon >= 0) g.renderItem(item(icon), left+2, up+(height-16)/2);
                center(g, label, left+(width+inset)/2, up+height/2-4, width-inset-5, selected ? MINT : PAPER);
            }
        });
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
        g.fill(left-1, up-1, left+size+1, up+size+1, border);
        if (skin != null && !skin.texture().getPath().startsWith("textures/entity/player/")) {
            PlayerFaceRenderer.draw(g, skin, left, up, size);
        } else {
            g.fillGradient(left, up, left+size, up+size, 0xff264561, INK);
            String initial = nick.isEmpty() ? "?" : nick.substring(0,1).toUpperCase(Locale.ROOT);
            float scale = Math.clamp(size / 19f, 1f, 2.5f);
            g.pose().pushPose();
            g.pose().translate(left+size/2f, up+size/2f, 0);
            g.pose().scale(scale, scale, 1);
            g.drawCenteredString(font, initial, 0, -4, border == EDGE ? SUB : border);
            g.pose().popPose();
        }
    }

    private void medal(GuiGraphics g, int index, int column, int bottom, double seconds) {
        int slot = 36 + index;
        if (item(slot).isEmpty()) return;
        int left = x + column * w / 3, right = x + (column + 1) * w / 3 - 2;
        int cx = (left + right) / 2, limit = right - left - 6, color = MEDALS[index];
        int up = top + (index == 0 ? 0 : index == 1 ? 5 : 9);
        int size = Math.clamp(bottom - up - 44, 10, index == 0 ? 48 : 36);
        g.fillGradient(left, up, right, bottom, index == 0 ? 0xff59472e : 0xff264561, TILE);
        g.fill(left, up, right, up + 2, color);
        center(g, index == 0 ? "★  " + line(slot, 0) + "  ★" : line(slot, 0), cx, up + 5, limit, color);
        int bob = (int)Math.round(Math.sin(seconds * 2.8 + index) * 1.4
                + 6 * Math.max(0, 1 - seconds * 3));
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
        int glint = x - 5 + (int)((Math.sin(seconds * 1.6) + 1) * (w - 26) / 2);
        g.fill(glint, y-5, glint+36, y-3, PAPER);
        int cy = y + bar / 2 - 5;
        if (picker != 0) {
            center(g, skills() ? "Habilidades" : picker == 18 ? "Período" : picker == 27 ? "Dificuldade" : "Métrica",
                    x+w/2, cy, w-124, GOLD);
            if (skills()) center(g, "Pesquisar", x+30, y+bar+bar/2, 56, MINT);
            super.render(g, mx, my, partial);
            return;
        }
        boolean first = item(48).isEmpty();
        center(g, first ? "★   TOP 5   ★" : "Classificação", x+(w-43)/2, cy, w-146, GOLD);
        boolean loading = revision == 0 || pending || item(46).is(Items.CLOCK);
        if (loading || !item(46).isEmpty()) {
            center(g, loading ? "Carregando" + ".".repeat((int)(seconds*4)%4) : name(46),
                    x+w/2, (top+foot-bar)/2, w-12, SUB);
        } else if (first) {
            int end = foot - 3*bar - 7;
            medal(g, 1, 0, end, seconds);
            medal(g, 0, 1, end, seconds);
            medal(g, 2, 2, end, seconds);
            runner(g, 39, end+3);
            runner(g, 40, end+bar+3);
        } else {
            for (int i=0; i<5; i++) runner(g, 36+i, top+i*bar);
        }
        if (!loading && !item(51).isEmpty()) center(g, "Página " + name(51), x+w/2, foot-bar/2-7, w-132, SUB);
        if (!loading && !item(45).isEmpty()) {
            g.fillGradient(x, foot, x+w, y+h, 0xff1c555d, 0xff133c4a);
            g.fill(x, foot, x+2, y+h, MINT);
            int mid = foot + (bar+6)/2 - 4;
            center(g, "Minha colocação", x+w/6, mid, w/3-6, MINT);
            center(g, line(45,0), x+w/2, mid, w/3-6, PAPER);
            center(g, line(45,1), x+w*5/6, mid, w/3-6, MINT);
        }
        super.render(g, mx, my, partial);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}
}
