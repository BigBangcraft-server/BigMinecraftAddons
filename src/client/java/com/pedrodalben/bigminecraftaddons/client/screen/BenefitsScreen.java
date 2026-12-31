package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics;
import com.pedrodalben.bigminecraftaddons.client.wings.WingClient;
import com.pedrodalben.bigminecraftaddons.effects.Effect;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** The overlay reports the server's last verdict. It never grants a gameplay effect. */
public final class BenefitsScreen extends Screen {
    private static final int PANEL=0xff0c2036, CARD=0xff19364f, EDGE=0xff43657e,
            TEXT=0xfff3fbff, MUTED=0xffb4cee0, ON=0xff73f3dc, WAIT=0xffffce74;
    private static final String[] MODES={"Ícones","Detalhes","Oculto"};
    private static int mode;
    private static long received, noticeEnd;
    private static BenefitFrame frame;
    private static FittingFrame wardrobe;
    private static String notice="", note="";
    private static List<Card> live=List.of();
    private int left, top, w, h, scroll, limit;
    private boolean requested;
    private long requestAt;
    private record Card(String title,String status,String detail,int color,ResourceLocation icon,boolean wing) {}
    public BenefitsScreen() { super(Component.literal("Meus benefícios")); }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(BenefitFrame.TYPE, BenefitFrame.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(BenefitFrame.TYPE, (value,ctx) -> {
            var old=frame;
            frame=value;
            received=Util.getMillis();
            updateCards();
            if (old != null && !value.head().isBlank() && !old.head().equals(value.head())) {
                notifyPlayer(hatName(value.head()),value.skill().isBlank()?"Sem bônus confirmado":value.skill());
            } else if (old != null && !value.wing().equals(old.wing()) && !value.wing().isBlank()
                    && Wings.index(value.wing())>0 && WingClient.equipped(Wings.index(value.wing()))) {
                notifyPlayer(wingName(value.wing()),value.state()+" • "+value.bonus());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            frame=null; wardrobe=null; noticeEnd=received=0; live=List.of();
        });
        HudRenderCallback.EVENT.register((g,delta)->{
            if (Minecraft.getInstance().screen == null) overlay(g,-1,-1);
        });
        ScreenEvents.AFTER_INIT.register((client,screen,width,height)->{
            if (screen instanceof InventoryScreen)
                ScreenEvents.afterRender(screen).register((s,g,mx,my,delta)->overlay(g,mx,my));
        });
    }

    private static void notifyPlayer(String title,String detail) {
        notice=title; note=detail; noticeEnd=Util.getMillis()+3000;
    }
    public static void wardrobe(FittingFrame value) { wardrobe=value; }
    private static boolean fresh() { return frame!=null && Util.getMillis()-received < 3000; }
    private static String wingName(String id) {
        int n=Wings.index(id);
        return n>0?Wings.ALL.get(n).name():"Asa";
    }
    private static String hatName(String id) {
        return HeadCosmetics.items().stream().filter(i->i.id().equals(id))
                .map(HeadCosmetics.Item::name).findFirst().orElse("Chapéu");
    }
    private static String clock(int seconds) {
        return seconds/60+":"+(seconds%60<10?"0":"")+seconds%60;
    }
    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons","textures/"+path+".png");
    }
    private static void updateCards() {
        var cards=new ArrayList<Card>();
        int wing=Wings.index(frame.wing());
        if (wing>0 && WingClient.equipped(wing)) {
            String status=frame.state();
            if (frame.seconds()>0) status+=" • "+clock(frame.seconds());
            cards.add(new Card(wingName(frame.wing()),status,frame.bonus(),
                    frame.state().equals("Disponível")?ON:frame.seconds()>0?WAIT:MUTED,
                    texture("wings/"+frame.wing()+"_icon"),true));
        }
        if (!frame.head().isEmpty()) {
            var icon=HeadCosmetics.items().stream().filter(i->i.id().equals(frame.head()))
                    .map(HeadCosmetics.Item::icon).findFirst().orElse(null);
            boolean enabled=!frame.skill().isEmpty();
            cards.add(new Card(hatName(frame.head()),enabled?"Em ações elegíveis":"Sem bônus confirmado",
                    frame.skill(), enabled?ON:MUTED,icon,false));
        }
        for (var b:frame.boosts()) if (b.seconds()>0)
            cards.add(new Card("Safári • "+b.title(),clock(b.seconds())+" restantes",b.detail(),
                    WAIT,texture("item/safari/booster_shiny"),false));
        live=List.copyOf(cards);
    }
    private static void icon(GuiGraphics g,Card card,int x,int y) {
        g.fill(x,y,x+21,y+21,0xe70c2036);
        g.fill(x+1,y+18,x+20,y+20,card.color());
        if (card.icon()!=null && Minecraft.getInstance().getResourceManager().getResource(card.icon()).isPresent()) {
            if (card.wing()) g.blit(card.icon(),x+1,y+3,19,13,0,0,48,32,48,32);
            else g.blit(card.icon(),x+3,y+2,15,15,0,0,15,15,15,15);
        } else g.drawCenteredString(Minecraft.getInstance().font,card.title().substring(0,1),x+10,y+5,card.color());
    }
    private static void overlay(GuiGraphics g,int mx,int my) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player==null || mc.options.hideGui || mc.player.isSpectator() || !fresh() || mode==2) return;
        int margin=g.guiWidth()/2-96;
        int width=mode==1 && margin>=124?120:21;
        int x=g.guiWidth()-width-5;
        int y=g.guiHeight()-27;
        Card tip=null;
        if (margin>=25) for (int i=0;i<live.size() && i<3;i++) {
            Card card=live.get(i);
            if (card.wing() && !WingClient.equipped(Wings.index(frame.wing()))) continue;
            if (width>21) {
                g.fill(x+21,y,x+width,y+21,0xe70c2036);
                g.drawString(mc.font,mc.font.plainSubstrByWidth(card.title(),width-26),x+24,y+1,TEXT,false);
                g.drawString(mc.font,mc.font.plainSubstrByWidth(card.status(),width-26),x+24,y+11,card.color(),false);
            }
            icon(g,card,x,y);
            if (mx>=x && mx<x+width && my>=y && my<y+21) tip=card;
            y-=23;
        }
        if (tip!=null) g.renderTooltip(mc.font,mc.font.split(Component.literal(tip.title()+"\n"+tip.status()+"\n"+tip.detail()),Math.min(180,g.guiWidth()-30)),mx,my);
        if (mx<0 && Util.getMillis()<noticeEnd) {
            int cx=g.guiWidth()/2, bottom=g.guiHeight()-72;
            int half=Math.min(cx-8,Math.max(mc.font.width(notice),mc.font.width(note))/2+10);
            g.fill(cx-half,bottom-26,cx+half,bottom,0xe70c2036);
            g.drawCenteredString(mc.font,notice,cx,bottom-23,ON);
            g.drawCenteredString(mc.font,mc.font.plainSubstrByWidth(note,half*2-6),cx,bottom-12,TEXT);
        }
    }

    @Override protected void init() {
        w=Math.min(310,width-16); h=Math.min(300,height-12);
        left=(width-w)/2; top=(height-h)/2;
        if (!requested) {
            requested=true; wardrobe=null; requestAt=Util.getMillis();
            GemGalleryScreen.queryBenefits(minecraft);
        }
        addRenderableWidget(Button.builder(Component.literal("‹ Celular"),b->onClose())
                .bounds(left+6,top+6,66,20).build());
        addRenderableWidget(Button.builder(Component.literal("HUD • "+MODES[mode]),b->{
            mode=(mode+1)%MODES.length;
            b.setMessage(Component.literal("HUD • "+MODES[mode]));
        }).bounds(left+7,top+h-27,Math.min(112,w-70),20).build());
        addRenderableWidget(Button.builder(Component.literal("↑"),b->scroll=Math.max(0,scroll-44))
                .bounds(left+w-56,top+h-27,22,20).build());
        addRenderableWidget(Button.builder(Component.literal("↓"),b->scroll=Math.min(limit,scroll+44))
                .bounds(left+w-30,top+h-27,22,20).build());
    }

    @Override public void onClose() {
        minecraft.setScreen(null);
        MenuFiles.openDefault(minecraft);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical) {
        scroll=Math.clamp(scroll-(int)Math.signum(vertical)*24,0,limit);
        return true;
    }

    private List<Card> cards() {
        var result=new ArrayList<Card>();
        if (fresh()) result.addAll(live);
        else result.add(new Card("Bônus do servidor","Aguardando confirmação",
                "Sem dados recentes. Os bônus não podem ser confirmados.",MUTED,null,false));
        for (int i=1;i<Wings.ALL.size();i++) {
            if (!WingClient.equipped(i)) continue;
            var wing=Wings.ALL.get(i);
            if (!fresh() || !wing.id().equals(frame.wing())) {
                result.add(new Card(wing.name(),"Visual equipado",
                        "Bônus sem confirmação. Confira o modo de jogo e a área.",
                        MUTED,texture("wings/"+wing.id()+"_icon"),true));
            }
        }
        if (wardrobe!=null && !wardrobe.items().isEmpty()) {
            int bags=0;
            for (var item:wardrobe.items()) {
                if (!item.owned()) continue;
                if (item.id().startsWith("mochila_")) bags++;
                if (!item.worn()) continue;
                if (item.id().startsWith("head_") && (!fresh() || !item.id().equals(frame.head())))
                    result.add(new Card(hatName(item.id()),"Visual equipado","Sem bônus confirmado.",MUTED,null,false));
                var effect=Effect.lookup(item.id());
                if (effect!=null) result.add(new Card(effect.title,"Apenas visual",
                        "Não altera atributos ou chances.",MUTED,null,false));
            }
            result.add(new Card("Mochilas",bags==1?"1 baú • 54 espaços":bags+" baús • "+(54*bags)+" espaços",
                    "Cada compra soma 54 espaços. Use /mochila ou escolha pelo número, como /mochila 2.",
                    ON,texture("mochila/mochila_treinador_icon"),false));
        } else result.add(new Card("Minha coleção",Util.getMillis()-requestAt<4000?"Consultando…":"Indisponível",
                "Consulte /gemas para ver as peças adquiridas.",MUTED,null,false));
        return result;
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta) {
        super.renderBackground(g,mouseX,mouseY,delta);
        g.fill(left-1,top-1,left+w+1,top+h+1,EDGE);
        g.fill(left,top,left+w,top+h,PANEL);
        g.fill(left,top,left+w,top+2,ON);
        g.drawString(font,"Meus benefícios",left+80,top+12,TEXT,false);
        int start=top+32,end=top+h-32;
        g.enableScissor(left+4,start,left+w-4,end);
        int y=start-scroll;
        for (Card card:cards()) {
            var lines=font.split(Component.literal(card.detail()),w-60);
            int size=32+lines.size()*10;
            g.fill(left+7,y,left+w-8,y+size,CARD);
            icon(g,card,left+13,y+6);
            g.drawString(font,font.plainSubstrByWidth(card.title(),w-60),left+41,y+5,TEXT,false);
            g.drawString(font,font.plainSubstrByWidth(card.status(),w-60),left+41,y+16,card.color(),false);
            int lineY=y+27;
            for (FormattedCharSequence line:lines) {
                g.drawString(font,line,left+41,lineY,MUTED,false);
                lineY+=10;
            }
            y+=size+4;
        }
        g.disableScissor();
        limit=Math.max(0,y+scroll-end);
        scroll=Math.min(scroll,limit);
        if (limit>0) {
            int pos=start+(end-start-15)*scroll/limit;
            g.fill(left+w-6,pos,left+w-4,pos+15,ON);
        }
        super.render(g,mouseX,mouseY,delta);
    }
    @Override public void renderBackground(GuiGraphics g,int x,int y,float delta) {}
}
