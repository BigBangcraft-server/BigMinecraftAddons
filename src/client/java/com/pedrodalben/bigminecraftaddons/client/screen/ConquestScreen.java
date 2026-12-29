package com.pedrodalben.bigminecraftaddons.client.screen;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** The server owns the defense team, the travel destination and all action permissions. */
final class ConquestScreen extends Screen implements MenuAccess<ServiceMenu> {
    private static final int INK=0xff0b1c30, TILE=0xff183550, EDGE=0xff365473,
            WHITE=0xfff5faff, MUTED=0xffadc7dc, GOLD=0xffffd486, CYAN=0xff62e5ef;
    private final ServiceMenu menu;
    private final ItemStack clock = new ItemStack(Items.CLOCK);
    private final List<Portrait> team = new ArrayList<>();
    private ConquestView leader;
    private ItemStack lastLeader;
    private int x,y,w,h,bar,foot,revision=-1,detail=-1,scroll;
    private List<FormattedCharSequence> lines = List.of();
    private long sent=-1;
    private String notice="";

    ConquestScreen(ServiceMenu menu, Component title) {
        super(title);
        this.menu=menu;
    }

    @Override public ServiceMenu getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        if (minecraft.player!=null && minecraft.player.containerMenu==menu) minecraft.player.closeContainer();
        else super.onClose();
    }
    @Override public void removed() {
        if (minecraft.player!=null) menu.removed(minecraft.player);
        super.removed();
    }
    private ItemStack item(int slot) { return menu.getSlot(menu.position(slot)).getItem(); }
    private String name(int slot) { return item(slot).isEmpty() ? "" : item(slot).getHoverName().getString(); }
    private List<Component> lore(int slot) {
        return item(slot).getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines();
    }
    private boolean allowed(int slot) { return menu.allows(slot,0) && !item(slot).isEmpty(); }

    private record Portrait(String name, String form, String identity, PhonePokemonPortrait model) {
        static Portrait of(ConquestView.Member member) {
            var id=ResourceLocation.tryParse(member.species());
            var species=id==null ? null : PokemonSpecies.getByIdentifier(id);
            String form=member.form();
            if (species==null) return new Portrait(id==null ? "Indisponível" : id.getPath(),form,"",null);
            String label=species.getTranslatedName().getString();
            if (form.isBlank() || species.getStandardForm().getName().equalsIgnoreCase(form))
                return new Portrait(label,"",id.toString(),new PhonePokemonPortrait());
            for (var variant : species.getForms()) {
                if (variant.getName().equalsIgnoreCase(form))
                    return new Portrait(label,form,id+"|"+String.join(",",variant.getAspects()),new PhonePokemonPortrait());
            }
            return new Portrait(label,form,"",null);
        }
    }

    private void sync() {
        revision=menu.revision();
        var stack=item(13);
        if (stack.isEmpty()) {
            leader=null;
            lastLeader=null;
            team.clear();
            return;
        }
        if (lastLeader!=null && ItemStack.isSameItemSameComponents(lastLeader,stack)) return;
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .getCompound("bigbanggyms:conquest");
        leader=ConquestView.read(name(13),lore(13).stream().map(Component::getString).toList(),
                data.getString("leader"),data.getInt("defenses"),data.getBoolean("guardian"),
                data.contains("elapsed_ms") ? data.getLong("elapsed_ms") : -1,Util.getMillis());
        lastLeader=stack.copy();
        team.clear();
        for (var member : leader.members()) team.add(Portrait.of(member));
    }

    @Override protected void init() {
        w=Math.min(width-40,510);
        h=Math.min(height-40,264);
        x=(width-w)/2;
        y=(height-h)/2;
        bar=Math.clamp(h/11,18,23);
        foot=y+h-2*bar-3;
        sync();
        buttons();
    }

    @Override public void tick() {
        if (revision!=menu.revision()) {
            sync();
            buttons();
        }
        if (sent>=0 && Util.getMillis()-sent>5000) {
            sent=-1;
            notice="Confira o estado no servidor e atualize.";
            buttons();
        }
    }

    private void send(int slot) {
        if (sent>=0 || minecraft.screen!=this || minecraft.player==null || minecraft.gameMode==null
                || minecraft.player.containerMenu!=menu || !allowed(slot)) return;
        sent=Util.getMillis();
        notice="Aguardando o servidor…";
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId,menu.position(slot),0,ClickType.PICKUP,minecraft.player);
    }

    private void show(int slot) {
        detail=slot;
        scroll=0;
        if (sent<0) notice="";
        buttons();
    }
    private int capacity() { return (h-2*bar-24)/12; }
    private void buttons() {
        clearWidgets();
        int right=x+w;
        button(x,y,48,"Voltar",EDGE,()->{
            if (detail>=0) show(-1);
            else if (allowed(menu.back)) send(menu.back);
            else onClose();
        });
        button(right-69,y,46,"Início",EDGE,()->{onClose();MenuFiles.openDefault(minecraft);});
        button(right-20,y,20,"×",EDGE,this::onClose);
        if (leader==null) return;
        if (detail>=0) {
            var formatted=new ArrayList<FormattedCharSequence>();
            for (var line : lore(detail)) formatted.addAll(font.split(line,w-24));
            lines=formatted;
            scroll=Math.clamp(scroll,0,Math.max(0,lines.size()-capacity()));
            if (lines.size()>capacity()) {
                button(x,y+h-bar,32,"<",EDGE,scroll>0 ? ()->page(-1) : null);
                button(right-32,y+h-bar,32,">",EDGE,scroll+capacity()<lines.size() ? ()->page(1) : null);
            }
            int slot=detail;
            if (allowed(slot)) button(x+36,y+h-bar,w-72,name(slot),CYAN,()->send(slot));
            else button(x+36,y+h-bar,w-72,"Ver equipe",EDGE,()->show(-1));
            return;
        }
        int n=2+(item(30).isEmpty()?0:1)+(item(33).isEmpty()?0:1);
        int i=0;
        for (int slot : new int[]{31,33,30,40}) {
            if ((slot==30||slot==33) && item(slot).isEmpty()) continue;
            String label=switch(slot) {
                case 31 -> "Top 10";
                case 33 -> "Benefícios";
                case 30 -> "Retornar";
                default -> "Atualizar";
            };
            int left=x+i*(w+3)/n;
            i++;
            button(left,foot,x+i*(w+3)/n-left-3,label,EDGE,slot==31 ? ()->show(31)
                    : allowed(slot) ? ()->send(slot) : null);
        }
        int half=(w-3)/2;
        button(x,y+h-bar,half,name(21),EDGE,item(21).isEmpty()?null:()->show(21));
        button(x+half+3,y+h-bar,w-half-3,allowed(23)?"Desafiar líder":name(23),
                allowed(23)?CYAN:EDGE,item(23).isEmpty()?null:()->show(23));
    }
    private void page(int direction) {
        scroll+=direction*capacity();
        buttons();
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (key==256 && detail>=0) { show(-1);return true; }
        return super.keyPressed(key,scan,mods);
    }

    private void button(int left,int up,int width,String label,int accent,Runnable action) {
        var b=addRenderableWidget(new Button(left,up,width,bar,Component.literal(label),
                pressed->{if(action!=null) action.run();},message->message.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float delta) {
                boolean hover=active && isHoveredOrFocused();
                g.fill(left,up,left+getWidth(),up+getHeight(),hover ? WHITE : accent);
                g.fill(left+1,up+1,left+getWidth()-1,up+getHeight()-1,
                        hover ? 0xff305878 : accent==CYAN ? 0xff10505d : TILE);
                ConquestScreen.this.text(g,label,left+getWidth()/2,up+getHeight()/2-4,getWidth()-6,active?WHITE:MUTED,1);
            }
        });
        b.active=action!=null;
    }
    private void text(GuiGraphics g,String s,int middle,int top,int limit,int color,float max) {
        float z=Math.min(max,(float)limit/Math.max(1,font.width(s)));
        g.pose().pushPose();
        g.pose().translate(middle,top,0);
        g.pose().scale(z,z,1);
        g.drawCenteredString(font,s,0,0,color);
        g.pose().popPose();
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        g.fill(0,0,width,height,0x98050e1b);
        TrainerCase.draw(g,x-14,y-14,w+28,h+28,0xffd43a32,0xff28ddf4);
        g.fillGradient(x-4,y-4,x+w+4,y+h+4,INK,0xff081827);
        String header=!notice.isBlank()?notice:detail<0?title.getString():name(detail);
        text(g,header,x+(w-21)/2,y+bar/2-5,w-125,notice.isEmpty()?WHITE:GOLD,1.15f);
        if (leader==null) text(g,"Carregando equipe…",x+w/2,y+h/2,w,MUTED,1);
        else if (detail>=0) {
            g.fill(x,y+bar+5,x+w,y+h-bar-5,TILE);
            for(int i=0;i<capacity() && i+scroll<lines.size();i++)
                g.drawString(font,lines.get(i+scroll),x+12,y+bar+12+i*12,WHITE);
        } else {
            overview(g);
        }
        super.render(g,mx,my,partial);
    }

    private void overview(GuiGraphics g) {
        int top=y+bar+5, bottom=top+bar*2+5;
        int first=w*43/100, second=w*80/100;
        g.fillGradient(x,top,x+w,bottom,0xff203e5e,0xff122a43);
        g.fill(x,top,x+2,bottom,GOLD);
        g.fill(x+first,top+6,x+first+1,bottom-6,EDGE);
        g.fill(x+second,top+6,x+second+1,bottom-6,EDGE);
        g.renderItem(item(13),x+6,(top+bottom)/2-8);
        int center=x+12+first/2;
        text(g,leader.guardian()?"Guardião inicial":"Líder",center,top+6,first-30,MUTED,1);
        text(g,leader.name(),center,bottom-20,first-30,GOLD,1.4f);
        int inset=second-first>=131 ? 20 : 0;
        if (inset>0) g.renderItem(clock,x+first+5,(top+bottom)/2-8);
        center=x+(first+second+inset)/2;
        text(g,"Tempo no posto",center,top+6,second-first-inset-8,MUTED,1);
        text(g,leader.clock(Util.getMillis()),center,bottom-20,second-first-inset-8,CYAN,1.4f);
        center=x+(second+w)/2;
        text(g,"Defesas",center,top+6,w-second-6,MUTED,1);
        text(g,leader.defenses(),center,bottom-20,w-second-6,WHITE,1.4f);

        String rules=lore(23).isEmpty()?"":lore(23).getFirst().getString();
        int heading=bottom+6;
        text(g,"Equipe de defesa",x+42,heading,84,WHITE,1);
        text(g,rules,x+46+w/2,heading,w-96,MUTED,1);
        int count=team.size();
        if (count==0) {
            text(g,"Equipe indisponível",x+w/2,(bottom+foot)/2,w,MUTED,1);
            return;
        }
        int gap=3, stride=Math.min(87,(w+gap)/count);
        int start=x+(w-count*stride+gap)/2;
        top=bottom+19;
        bottom=foot-5;
        for (int i=0;i<count;i++) {
            int left=start+i*stride, right=left+stride-gap;
            int cx=(left+right)/2;
            var mon=team.get(i);
            g.fillGradient(left,top,right,bottom,0xff1c4059,0xff102842);
            g.fill(left,top,right,top+1,EDGE);
            int label=bottom-(mon.form().isBlank()?14:24);
            int size=Math.min(56,Math.min(right-left-2,label-top-2));
            int py=(top+label-size)/2;
            if(mon.model()!=null) mon.model().render(g,mon.identity(),cx-size/2,py,size,true);
            else text(g,"?",cx,(top+label)/2-4,size,MUTED,1);
            text(g,mon.name(),cx,label,right-left-3,WHITE,1);
            if(!mon.form().isBlank()) text(g,mon.form(),cx,label+11,right-left-3,CYAN,1);
        }
    }
}
