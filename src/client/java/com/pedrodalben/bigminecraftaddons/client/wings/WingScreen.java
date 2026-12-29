package com.pedrodalben.bigminecraftaddons.client.wings;

import com.pedrodalben.bigminecraftaddons.wings.WingFrame;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class WingScreen extends Screen {
    private static final int GOLD = 0xffffcf79, PAPER = 0xffe9f3ff, MUTED = 0xffa2b8d2, MINT = 0xff63e4c7;
    private static final String[] VIEWS = {"Costas", "Frente", "Voo"};
    private final WingFrame frame;
    private int view, focus, left, top, w, cell;
    private Mannequin model;

    WingScreen(WingFrame frame) {
        super(Component.literal("Coleção de asas"));
        this.frame = frame;
        focus = frame.selection();
        if (!Wings.owned(frame.mask(), focus)) {
            focus = 1;
            for (int i = 1; i < Wings.ALL.size(); i++) {
                if (Wings.owned(frame.mask(), i)) {
                    focus = i;
                    break;
                }
            }
        }
    }

    public static final class Mannequin extends RemotePlayer {
        int index;
        boolean flight;
        private final PlayerTeam preview = new PlayerTeam(new Scoreboard(), "preview");
        public Mannequin(Minecraft mc) {
            super(mc.level, mc.player.getGameProfile());
            preview.setNameTagVisibility(Team.Visibility.NEVER);
        }
        public void draw(GuiGraphics g, int id, int angle, int x, int y, int width, int height) {
            tickCount = Minecraft.getInstance().player.tickCount;
            index = id;
            flight = angle == 2;
            yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = angle == 1 ? 180 : 0;
            float size = Math.min(height / 2.6f, width / (flight ? 4.95f : 4.05f));
            var rotation = new Quaternionf().rotateZ((float)Math.PI)
                    .rotateX(flight ? -.85f : -.06f).rotateY(.18f);
            g.enableScissor(x, y, x + width, y + height);
            try {
                InventoryScreen.renderEntityInInventory(g, x + width/2, y + height/2 + (flight ? 8 : 0),
                        size, new Vector3f(0, flight ? .45f : 1.21f, 0), rotation, null, this);
            } finally {
                g.disableScissor();
            }
        }
        @Override public PlayerTeam getTeam() { return preview; }
        @Override public boolean isModelPartShown(PlayerModelPart part) {
            var local = Minecraft.getInstance().player;
            return local != null && local.isModelPartShown(part);
        }
        @Override public boolean isFallFlying() { return flight; }
        @Override public int getFallFlyingTicks() { return flight ? 20 : 0; }
    }

    @Override protected void init() {
        if (minecraft.player == null) return;
        model = new Mannequin(minecraft);
        w = Math.min(width-8, 456);
        left = (width-w)/2;
        top = (height-226)/2;
        cell = Math.min(37, (w-24)/8);
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int mid = left+16+4*cell;
        for (int i = 1; i < Wings.ALL.size(); i++) {
            int index = i;
            int x = left+8+(i-1)%4*cell, y = top+34+(i-1)/4*37;
            addRenderableWidget(new Tile(x,y,cell-2,35,Wings.ALL.get(i).name() + ", " + state(i),index, b -> {
                focus = index;
                rebuild();
            }));
        }
        int pane = left+w-mid-8;
        for (int i=0; i<3; i++) {
            int tab = i;
            addRenderableWidget(new Tile(mid+i*pane/3,top+159,pane/3-1,19,VIEWS[i],-2-i,b -> view=tab));
        }
        boolean owned = Wings.owned(frame.mask(), focus);
        var equip = addRenderableWidget(new Tile(mid,top+185,pane,20,
                owned ? (frame.selection()==focus ? "Equipada" : "Equipar") :
                    (frame.shop() ? "Ver loja de gemas" : "Loja indisponível"),-1,
                b -> send(owned ? "asas equipar " + Wings.ALL.get(focus).id() : "gemas asas")));
        equip.active = owned ? focus != frame.selection() : frame.shop();
        var disable = addRenderableWidget(new Tile(left+8,top+185,4*cell-2,20,"Desativar",-1,
                b -> send("asas desativar")));
        disable.active = frame.selection() >= 0;
        if (frame.mask() == 0) {
            disable.visible = false;
            equip.setMessage(Component.literal(frame.shop() ? "Explorar asas • 50 gemas cada" : "Loja indisponível"));
            equip.setX(left+8);
            equip.setWidth(w-16);
        }
        addRenderableWidget(new Tile(left+w-25,top+6,17,16,"×",-1,b -> onClose()));
    }

    private String state(int index) {
        if (!Wings.owned(frame.mask(), index)) return "Bloqueada";
        return frame.selection() == index ? "Equipada" : "Na coleção";
    }

    private void send(String command) {
        onClose();
        if (minecraft.getConnection()!=null) minecraft.getConnection().sendCommand(command);
    }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float delta) {}

    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        super.renderBackground(g,mx,my,delta);
        int mid = left+16+4*cell, end = left+w-8, cx = (mid+end)/2;
        g.fill(left-1,top-1,left+w+1,top+227,0xff486080);
        g.fillGradient(left,top,left+w,top+226,0xff15243e,0xff0c1424);
        g.fill(left,top,left+w,top+3,0xffec605a);
        g.drawString(font,"ASAS",left+9,top+11,GOLD);
        g.drawString(font,"Minha coleção   " + Integer.bitCount(frame.mask() & ~1) + " / " + (Wings.ALL.size()-1),left+46,top+11,PAPER);
        g.fill(left+8,top+26,end,top+27,0xff344966);
        g.fillGradient(mid,top+34,end,top+157,0xff101827,0xff203853);
        g.drawCenteredString(font,Wings.ALL.get(focus).name(),cx,top+40,PAPER);
        boolean owned = Wings.owned(frame.mask(),focus);
        g.drawCenteredString(font,owned ? state(focus) : "Bloqueada • Prévia",cx,top+143,owned?MINT:GOLD);
        String status = switch(frame.flightStatus()) {
            case 0 -> "Planeio liberado com a asa equipada";
            case 1 -> "Voo desativado neste servidor";
            case 2 -> "Equipe uma asa da sua coleção para planar";
            case 3 -> "Remova a elytra para exibir as asas";
            default -> "Voo temporariamente bloqueado";
        };
        if (frame.mask() == 0) status = frame.shop()
                ? "Coleção vazia • Prove os visuais sem gastar gemas"
                : "Coleção vazia ou indisponível • Tente novamente";
        g.drawCenteredString(font,status,left+w/2,top+211,MUTED);
        if (model != null) model.draw(g, focus, view, mid, top+50, end-mid, 92);
        super.render(g,mx,my,delta);
    }

    private final class Tile extends Button {
        final int id;
        Tile(int x,int y,int w,int h,String name,int id,OnPress press) {
            super(x,y,w,h,Component.literal(name),press,DEFAULT_NARRATION);
            this.id = id;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float delta) {
            int x=getX(), y=getY(), w=getWidth(), h=getHeight();
            boolean selected = id==focus || id==-2-view;
            boolean unlocked = Wings.owned(frame.mask(), id);
            boolean locked = id > 0 && !unlocked;
            int accent = selected ? GOLD : active && isHoveredOrFocused() ? PAPER
                    : unlocked ? MINT : locked ? 0xff2b3a51 : 0xff354d68;
            g.fill(x,y,x+w,y+h,accent);
            g.fill(x+1,y+1,x+w-1,y+h-1,unlocked ? 0xff16444b : selected ? 0xff44364a : 0xff192b44);
            if (id >= 0) {
                g.blit(WingMesh.asset(id,"_icon"),x+2,y+5,w-4,h-10,0,0,48,32,48,32);
                if (locked) {
                    // Keep the icon recognizable and the full size preview accessible.
                    g.fill(x+1,y+1,x+w-1,y+h-1,selected || isHoveredOrFocused() ? 0x89091220 : 0xb8091220);
                    int lx = x+w-10, ly = y+h-11;
                    g.fill(lx-1,ly-1,lx+8,ly+9,0xff101827);
                    g.renderOutline(lx+1,ly,5,5,MUTED);
                    g.fill(lx,ly+3,lx+7,ly+8,MUTED);
                    g.fill(lx+3,ly+4,lx+4,ly+6,0xff101827);
                } else {
                    int color = frame.selection()==id ? GOLD : MINT;
                    g.fill(x+1,y+1,x+11,y+10,0xff102433);
                    for (int i=0; i<3; i++) g.fill(x+2+i,y+4+i,x+3+i,y+6+i,color);
                    for (int i=1; i<=4; i++) g.fill(x+4+i,y+6-i,x+5+i,y+8-i,color);
                    if (frame.selection()==id) g.fill(x+3,y+h-4,x+w-3,y+h-2,GOLD);
                }
            } else {
                g.drawCenteredString(font,getMessage(),x+w/2,y+(h-8)/2,!active?MUTED:selected?GOLD:PAPER);
            }
        }
    }
}
