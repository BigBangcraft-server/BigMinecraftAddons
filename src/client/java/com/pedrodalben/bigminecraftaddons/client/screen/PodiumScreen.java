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
    private boolean pending, changed, expired;
    private int rail, left, span, detail = -1, firstAction = -1;
    private long sent;
    private String feedback = "";

    // A service_v1 category change opens a new container. Carry only the next
    // selection, never rows, across that one handoff on the same connection.
    private record Route(Object connection, int category, int metric, long until) {}
    private static Route route;
    private static final String[] LABELS = {"MC Top", "Pesca", "Safári", "Capturas", "Dungeon"};
    private static final int[] CATEGORY = {3, 1, 2, 2, 0};
    private static final int[] METRIC = {9, 9, 11, 9, 10};

    static boolean accepts(ServiceMenu menu) {
        return menu.size == 54 && menu.page.toString().equals("bigbangleaderboards:podium_v1")
                && !Boolean.getBoolean("bigminecraftaddons.legacyRanking");
    }

    PodiumScreen(ServiceMenu menu, Component title) {
        super(title);
        this.menu = menu;
        Route next = route;
        route = null;
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (next != null && next.connection == connection && System.nanoTime() < next.until
                && menu.highlighted(next.category)) {
            if (next.metric >= 9 && !menu.highlighted(next.metric)) firstAction = next.metric;
        } else if (menu.highlighted(0) && menu.highlighted(9) && menu.allows(2, 0)) {
            // The legacy /ranking entry opens Dungeon victories, often empty.
            // The landing board shows real Safari captures. Never redirect a chosen filter.
            firstAction = 2;
        }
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
        } else if (firstAction >= 0 && menu.revision() > 0) {
            int target = firstAction;
            firstAction = -1;
            if (menu.allows(target, 0) && !item(target).isEmpty()) send(target);
            else rebuildWidgets();
        } else if (pending && System.nanoTime() - sent > 5_000_000_000L) {
            pending = false;
            expired = true;
            route = null;
            rebuildWidgets();
        } else if (changed || revision != menu.revision()) {
            changed = false;
            rebuildWidgets();
        }
    }

    private ItemStack item(int slot) { return menu.getSlot(menu.position(slot)).getItem(); }
    private String name(int slot) { return item(slot).isEmpty() ? "" : item(slot).getHoverName().getString(); }
    private String line(int slot, int i) {
        var lines = item(slot).getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        return i < lines.size() ? lines.get(i).getString() : "";
    }

    private void send(int slot) { send(slot, -1); }

    private void send(int slot, int metric) {
        if (pending || minecraft.screen != this || minecraft.player == null
                || minecraft.player.containerMenu != menu || minecraft.gameMode == null) return;
        if (!menu.allows(slot, 0) || item(slot).isEmpty()) {
            expired = true;
            return;
        }
        picker = 0;
        detail = -1;
        pending = true;
        sent = System.nanoTime();
        feedback = slot == 47 ? "Atualizando" : "Abrindo " + (metric == 11 ? "Safári" : name(slot));
        route = new Route(minecraft.getConnection(), slot < 4 ? slot : active(0,4), metric, sent + 5_000_000_000L);
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, menu.position(slot), 0,
                ClickType.PICKUP, minecraft.player);
    }

    private int destination() {
        if (skills()) return 0;
        if (menu.highlighted(1)) return 1;
        if (menu.highlighted(2)) return menu.highlighted(9) ? 3 : 2;
        return 4;
    }

    private void choose(int index) {
        int category = CATEGORY[index], metric = METRIC[index];
        if (!menu.highlighted(category)) send(category, metric);
        else if (menu.highlighted(metric)) send(47);
        else send(metric);
    }

    private int picker, group;
    private String search = "";
    private boolean skills() { return menu.highlighted(3); }

    private void pick(int slot) {
        detail = -1;
        picker = slot;
        search = "";
        group = 0;
        rebuildWidgets();
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 256 && (picker != 0 || detail >= 0)) { pick(0); return true; }
        return super.keyPressed(key, scan, modifiers);
    }

    private int active(int first, int last) {
        for (int i = first; i < last; i++) if (menu.highlighted(i)) return i;
        return first;
    }

    @Override protected void init() {
        revision = menu.revision();
        w = Math.min(504, width - 40);
        h = Math.min(307, height - 40);
        x = (width-w)/2;
        y = (height-h)/2;
        bar = Math.clamp(h/11, 17, 24);
        top = y+bar+7;
        foot = y+h-bar-5;
        rail = Math.clamp(w/5, 68, 100);
        left = x+rail+9;
        span = w-rail-9;
        button(x+w-20, y, 20, "×", -1, false, this::onClose);
        if (picker != 0 || detail >= 0) {
            button(x, y, 57, "< Voltar", -1, false, () -> pick(0));
            if (picker != 0) options();
            return;
        }
        if (revision == 0 || firstAction >= 0) return;
        int step = (foot-top)/5;
        for (int i=0; i<5; i++) {
            int index = i;
            if (item(CATEGORY[i]).isEmpty()) continue;
            var icon = switch (i) {
                case 0 -> Items.GOLDEN_HELMET;
                case 3 -> Items.NETHER_STAR;
                default -> item(CATEGORY[i]).getItem();
            };
            tile(x, top+i*step, rail, step-4, LABELS[i], new ItemStack(icon),
                    i == destination(), () -> choose(index));
        }
        button(x, foot, rail, "Atualizar", -1, false, () -> send(47));
        int right = x+w-24;
        if (!skills()) {
            int size = Math.min(78, w/5);
            right -= size+3;
            button(right, y, size, name(active(18,27))+" ▾", -1, false, () -> pick(18));
        }
        if (destination() != 3) {
            int size = right-left;
            button(left, y, size, name(active(9, skills()?36:18))+" ▾", -1, false, () -> pick(9));
        }
        if (!item(48).isEmpty()) button(left, foot-bar-2, 57, "< Anterior", -1, false, () -> send(48));
        if (!item(49).isEmpty()) button(x+w-57, foot-bar-2, 57, "Próxima >", -1, false, () -> send(49));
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
        if (picker == 9 && !skills() && !item(27).isEmpty()) {
            button(x, foot, w, "Dificuldade   ·   " + name(active(27,36)) + "  ▾", -1, false, () -> pick(27));
        }
        int count = 0, columns = skills() ? 3 : 2;
        for (int i=picker; i<(skills() ? 36 : picker+9); i++) {
            if (picker == 9 && menu.highlighted(2) && i == 9) continue;
            if (item(i).isEmpty() || group != 0 && family(i) != group || !fold(name(i)).contains(fold(search))) continue;
            int slot = i;
            button(x+count%columns*w/columns, row+count/columns*bar, w/columns-2, name(i), i,
                    menu.highlighted(i), () -> { if (menu.highlighted(slot)) pick(0); else send(slot); });
            count++;
        }
        if (count == 0) button(x, row, w, "Nenhuma habilidade encontrada", -1, false, () -> {});
    }

    private void button(int left, int up, int width, String label, int icon, boolean selected, Runnable action) {
        tile(left, up, width, bar-2, label, icon < 0 ? ItemStack.EMPTY : item(icon), selected, action);
    }

    private void tile(int left, int up, int width, int height, String label, ItemStack icon,
                      boolean selected, Runnable action) {
        addRenderableWidget(new Button(left, up, width, height, Component.literal(label),
                b -> action.run(), message -> message.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int color = selected ? MINT : isHoveredOrFocused() ? GOLD : EDGE;
                g.fillGradient(left, up, left+width, up+height, selected ? 0xff216268 : isHoveredOrFocused() ? 0xff365d77 : 0xff244760, TILE);
                g.renderOutline(left, up, width, height, color);
                if (selected) g.fill(left, up, left+3, up+height, MINT);
                int inset = icon.isEmpty() ? 0 : 20;
                if (!icon.isEmpty()) g.renderItem(icon, left+4, up+(height-16)/2);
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

    private int end() { return foot - 3*bar - 6; }

    private int rowFor(int mx, int my) {
        if (mx < left || mx >= left+span || my < top || my >= foot-bar-3) return -1;
        if (!item(48).isEmpty()) return 36 + (my-top)/bar;
        if (my >= end()) return my >= end()+bar+2 ? 40 : 39;
        return switch ((mx-left)*3/span) { case 0 -> 37; case 1 -> 36; default -> 38; };
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && !pending && picker == 0 && detail < 0 && item(46).isEmpty()) {
            int slot = rowFor((int)mx, (int)my);
            if (slot >= 36 && slot <= 40 && !item(slot).isEmpty()) {
                detail = slot;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mx,my,button);
    }

    private void medal(GuiGraphics g, int index, int column, double seconds, int over) {
        int slot = 36+index;
        if (item(slot).isEmpty()) return;
        int l = left+column*span/3, r = left+(column+1)*span/3-2;
        int cx = (l+r)/2, limit = r-l-6, color = MEDALS[index];
        int bottom = end(), step = Math.min(9, (bottom-top)/10);
        int podium = bottom-37-(index == 0 ? step : 0);
        int size = Math.clamp(podium-top-6, 12, index == 0 ? 47 : 36);
        int bob = (int)Math.round(Math.sin(seconds*2.6+index)*1.3);
        int avatar = podium-size-3+bob;
        int shade = index==0 ? 0xff624623 : index==1 ? 0xff355370 : 0xff64392e;
        g.fillGradient(l+1, podium, r-1, bottom, shade, INK);
        g.renderOutline(l+1, podium, r-l-2, bottom-podium, over==slot ? PAPER : color);
        g.fill(l+2, podium, r-2, podium+11, color);
        center(g, line(slot,0), cx, podium+2, limit, INK);
        face(g,name(slot),cx-size/2,avatar,size,color);
        if (size >= 24) {
            for (int dir : new int[]{-1,1}) {
                for (int j=0; j<4; j++) {
                    int px = cx+dir*(size/2+3+j), py = avatar+size-5-j*4;
                    g.fill(px-1, py, px+2, py+2, color);
                    g.fill(px+dir, py-1, px+dir+1, py+1, color);
                }
            }
        }
        center(g, name(slot), cx, podium+13+(bottom-podium-37)/2, limit, PAPER);
        center(g, line(slot,1), cx, bottom-11, limit, color);
    }

    private void runner(GuiGraphics g, int slot, int up, int over) {
        if (item(slot).isEmpty()) return;
        int cy = up+bar/2;
        g.fill(left,up,left+span,up+bar-2,slot==over ? 0xff29506b : TILE);
        center(g,line(slot,0),left+12,cy-5,22,SUB);
        face(g,name(slot),left+25,up+1,bar-5,EDGE);
        int base = left+25+bar, available = span-25-bar;
        center(g,name(slot),base+available/4,cy-5,available/2-3,PAPER);
        center(g,line(slot,1),base+3*available/4,cy-5,available/2-4,GOLD);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        double seconds = (System.nanoTime()-start)*1e-9;
        g.fill(0,0,width,height,0x99030a16);
        TrainerCase.draw(g,x-14,y-14,w+28,h+28,0xffd43a32,0xff28ddf4);
        g.fillGradient(x-4,y-4,x+w+4,y+h+4,INK,0xff0a192b);
        int cy = y+bar/2-5;
        if (picker != 0 || detail >= 0) {
            center(g, detail>=0 ? "Classificação" : skills() ? "Habilidades" : picker == 18 ? "Período"
                    : picker == 27 ? "Dificuldade" : "Métrica",x+w/2,cy,w-122,GOLD);
            if (skills() && picker!=0) center(g,"Pesquisar",x+30,y+bar+bar/2,56,MINT);
            if (detail >= 0) {
                int mid = y+h/2;
                face(g,name(detail),x+w/2-24,mid-46,48,GOLD);
                center(g,line(detail,0)+"   "+name(detail),x+w/2,mid+12,w-10,PAPER);
                center(g,line(detail,1),x+w/2,mid+28,w-10,GOLD);
                center(g, title.getString(), x+w/2, mid+48,w-12,SUB);
            }
            super.render(g,mx,my,partial);
            return;
        }
        g.fill(x,y+bar+1,x+w,y+bar+2,EDGE);
        g.fill(left-5,top,left-4,foot,EDGE);
        center(g,LABELS[destination()],x+rail/2,cy,rail,GOLD);
        if (destination()==3) center(g,"Pokémon no Safári",left+span/4,cy,span/2-5,PAPER);
        boolean loading = revision==0 || pending || firstAction>=0 || item(46).is(Items.CLOCK);
        int mid = left+span/2;
        if (expired || loading || !item(46).isEmpty()) {
            String text = expired ? "Sem resposta. Clique em Atualizar."
                    : loading ? (feedback.isEmpty() ? "Carregando" : feedback)+".".repeat(1+(int)(seconds*4)%3)
                    : name(46);
            center(g,text,mid,(top+foot)/2-6,span-10,loading ? MINT : PAPER);
        } else {
            int over = rowFor(mx,my);
            if (item(48).isEmpty()) {
                medal(g,1,0,seconds,over);
                medal(g,0,1,seconds,over);
                medal(g,2,2,seconds,over);
                runner(g,39,end()+2,over);
                runner(g,40,end()+bar+2,over);
            } else for (int i=0; i<5; i++) runner(g,36+i,top+i*bar,over);
            String context = menu.highlighted(0) ? " · "+name(active(27,36)) : "";
            center(g,"Página "+name(51)+context,mid,foot-bar/2-7,span-118,SUB);
        }
        if (!loading && !expired && !item(45).isEmpty()) {
            g.fillGradient(left,foot,left+span,y+h,0xff18535e,0xff103340);
            g.renderOutline(left,foot,span,bar+5,MINT);
            int row = foot+(bar+5)/2-4;
            center(g,"Minha posição",left+span/6,row,span/3-5,MINT);
            center(g,line(45,0),mid,row,span/3-5,PAPER);
            center(g,line(45,1),left+5*span/6,row,span/3-5,MINT);
        }
        super.render(g,mx,my,partial);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
}
