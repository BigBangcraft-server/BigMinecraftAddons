package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import java.util.ArrayList;
import java.util.List;
import com.pedrodalben.bigminecraftaddons.menu.SkillProgress;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import org.lwjgl.glfw.GLFW;

/** Only presentation and paging are local. All actions belong to the server container. */
final class SkillsScreen extends Screen implements MenuAccess<ServiceMenu> {
    private static final int INK = 0xff0c2036, TILE = 0xff19364f, EDGE = 0xff43657e,
            PAPER = 0xfff4f9ff, SUB = 0xffc0dbea, MINT = 0xff70f2db, GOLD = 0xffffd685, LILAC = 0xffdfb4ff;
    private final ServiceMenu menu;
    private final List<Integer> slots = new ArrayList<>();
    private final List<RunnableCard> cards = new ArrayList<>();
    private int x, y, w, h, page, pages, selected = -1, offset, maxOffset, revision;
    private long opened, sent;
    private interface RunnableCard { void paint(GuiGraphics graphics, int mx, int my); }

    SkillsScreen(ServiceMenu menu, Component title) {
        super(title);
        this.menu = menu;
        for (int i = 0; i < menu.size; i++)
            if (menu.skills.contains("card" + i) && i != 36 && i != 37 && i != 39 && i != 40) slots.add(i);
    }

    @Override public ServiceMenu getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        if (minecraft.screen == this && minecraft.player != null && minecraft.player.containerMenu == menu)
            minecraft.player.closeContainer();
        else super.onClose();
    }
    @Override public void removed() {
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }
    @Override public void tick() {
        if (minecraft.player == null || minecraft.player.containerMenu != menu || !minecraft.player.isAlive()) {
            onClose();
            return;
        }
        if (revision != menu.revision()) {
            sent = 0;
            rebuild();
        }
    }
    private void send(int slot) {
        if (System.currentTimeMillis() - sent < 450 || !menu.allows(slot, 0) || minecraft.screen != this
                || minecraft.player == null || minecraft.player.containerMenu != menu || minecraft.gameMode == null) return;
        sent = System.currentTimeMillis();
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, menu.position(slot), 0,
                ClickType.PICKUP, minecraft.player);
    }
    private String name(int slot) { return menu.getSlot(slot).getItem().getHoverName().getString(); }
    private String body(int slot) { return menu.skills.getString("card" + slot); }
    private void button(int left, int top, int width, String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(left,top,width,18).build());
    }
    @Override protected void init() {
        w = Math.min(540, width - 16);
        h = Math.min(344, height - 16);
        x = (width - w)/2;
        y = (height - h)/2;
        rebuild();
    }
    private void back() {
        if (selected >= 0) { selected = -1; rebuild(); }
        else if (menu.back >= 0) send(menu.back);
        else onClose();
    }
    private void rebuild() {
        revision = menu.revision();
        opened = System.currentTimeMillis();
        clearWidgets();
        cards.clear();
        int bottom = y+h-25;
        if (menu.back >= 0 || selected >= 0) button(x+7,bottom,47,"Voltar",this::back);
        if (menu.allows(37,0)) button(x+56,bottom,43,"Início",() -> send(37));
        if (menu.allows(39,0)) button(x+w-108,bottom,51,"Celular",() -> send(39));
        button(x+w-55,bottom,48,"Fechar",this::onClose);
        if (revision == 0) return;
        if (selected >= 0) {
            var lines = font.split(Component.literal(body(selected).replaceFirst("(?m)^[|·]{10} ", "Progresso · ")), w-56);
            int count = Math.max(1,(h-86)/12);
            maxOffset = Math.max(0,lines.size()-count);
            offset = Math.clamp(offset,0,maxOffset);
            if (offset > 0) button(x+w-30,y+38,20,"↑",() -> scroll(-count));
            if (offset < maxOffset) button(x+w-30,bottom-27,20,"↓",() -> scroll(count));
            cards.add((g,mx,my) -> {
                g.fill(x+7,y+30,x+w-7,bottom-5,TILE);
                for (int i=0; i<count && i+offset<lines.size(); i++)
                    g.drawString(font,lines.get(i+offset),x+16,y+40+i*12,i+offset==0 ? GOLD : PAPER,false);
            });
            return;
        }
        int cols = w >= 450 ? 3 : 2;
        int rows = Math.max(1,(h-56)/53);
        int capacity = cols*rows;
        pages = Math.max(1,Math.ceilDiv(slots.size(),capacity));
        page = Math.min(page,pages-1);
        int cell = (w-12)/cols;
        if (page > 0) button(x+w/2-43,bottom,18,"<",() -> scroll(-1));
        if (page+1 < pages) button(x+w/2+25,bottom,18,">",() -> scroll(1));
        for (int i=0; i<capacity && page*capacity+i<slots.size(); i++) {
            int slot = slots.get(page*capacity+i);
            int left=x+8+i%cols*cell, top=y+31+i/cols*53;
            cards.add((g,mx,my) -> card(g,mx,my,slot,left,top,cell-4));
            addWidget(Button.builder(Component.literal(name(slot)), b -> {
                if (menu.allows(slot,0)) send(slot);
                else { selected=slot; offset=0; rebuild(); }
            }).bounds(left,top,cell-4,49).build());
        }
    }
    private void scroll(int delta) {
        if (selected >= 0) offset = Math.clamp(offset+delta,0,maxOffset);
        else page = Math.clamp(page+Integer.signum(delta),0,Math.max(0,pages-1));
        rebuild();
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (dy != 0) scroll(dy > 0 ? -1 : 1);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) { back(); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) { scroll(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1); return true; }
        return super.keyPressed(key,scan,mods);
    }
    private void text(GuiGraphics g,String value,int left,int top,int limit,int color) {
        float scale = Math.min(1f,(float)limit/Math.max(1,font.width(value)));
        g.pose().pushPose();
        g.pose().translate(left,top,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,value,0,0,color,false);
        g.pose().popPose();
    }
    private void card(GuiGraphics g,int mx,int my,int slot,int left,int top,int cw) {
        boolean hover = mx>=left && mx<left+cw && my>=top && my<top+49;
        var lines = body(slot).split("\n");
        int color = switch (lines[0]) {
            case "Desativada","Bloqueada","Somente observação" -> SUB;
            case "Piloto" -> LILAC;
            default -> slot==2 || slot==44 ? GOLD : MINT;
        };
        g.fill(left,top,left+cw,top+49,hover ? 0xff254969 : TILE);
        g.renderOutline(left,top,cw,49,hover ? color : EDGE);
        g.renderItem(menu.getSlot(slot).getItem(),left+5,top+4);
        text(g,name(slot),left+25,top+8,cw-30,PAPER);
        var bar = SkillProgress.parse(lines);
        if (bar != null) {
            int percent = bar.percent();
            String state = bar.status().isEmpty() ? "" : bar.status()+" · ";
            text(g,state+bar.total(),left+6,top+21,cw-39,color);
            text(g,percent+"%",left+cw-31,top+21,28,SUB);
            text(g,bar.remaining(),left+6,top+31,cw-12,SUB);
            g.fill(left+6,top+42,left+cw-6,top+45,INK);
            float t = Math.clamp((System.currentTimeMillis()-opened)/240f,0f,1f);
            g.fill(left+6,top+42,left+6+Math.round((cw-12)*percent/100f*t*(2-t)),top+45,color);
        } else {
            boolean longText = font.width(lines[0]) > (cw-12)*1.25;
            text(g,longText ? "Abrir explicação" : lines[0],left+6,top+23,cw-12,color);
            String hint = longText ? "Clique para ler" : lines.length>1 && lines[1].length()<30 ? lines[1] : "Ver detalhes";
            text(g,hint,left+6,top+35,cw-12,SUB);
        }
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x9e020810);
        g.fillGradient(x,y,x+w,y+h,INK,0xff102b44);
        g.renderOutline(x,y,w,h,EDGE);
        g.fill(x+8,y+9,x+11,y+21,MINT);
        text(g,selected<0 ? title.getString().replace(" · Beta","") : name(selected),x+17,y+11,w-91,PAPER);
        if (selected < 0 && w >= 420)
            text(g,"Clique para abrir  ·  Role para navegar",x+w-245,y+11,190,SUB);
        text(g,"BETA",x+w-38,y+11,32,GOLD);
        if (revision==0 || slots.isEmpty()) g.drawCenteredString(font,revision==0 ? "Carregando…" : "Sem dados",width/2,height/2,SUB);
        for (var card:cards) card.paint(g,mx,my);
        if (selected<0 && pages>1) g.drawCenteredString(font,(page+1)+"/"+pages,x+w/2,y+h-20,SUB);
        super.render(g,mx,my,delta);
    }
}
