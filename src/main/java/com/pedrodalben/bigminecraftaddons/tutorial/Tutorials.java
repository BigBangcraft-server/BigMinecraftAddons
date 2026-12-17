package com.pedrodalben.bigminecraftaddons.tutorial;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import com.pedrodalben.bigminecraftaddons.tutorial.GuideBook.Guide;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import java.util.*;

public final class Tutorials {
    private Tutorials(){}
    private static final String PREFIX="bma_tutorial_";
    public record State(String read,String tab) implements CustomPacketPayload {
        public static final Type<State> TYPE=new Type<>(BigMinecraftAddons.id("tutorials_v1"));
        static final StreamCodec<FriendlyByteBuf,State> CODEC=StreamCodec.of((b,v)->{
            b.writeUtf(v.read(),256);b.writeUtf(v.tab(),24);
        },b->new State(b.readUtf(256),b.readUtf(24)));
        public Type<State> type(){return TYPE;}
    }
    public static void init(){
        PayloadTypeRegistry.playS2C().register(State.TYPE,State.CODEC);
        ServerPlayConnectionEvents.JOIN.register((h,s,server)->sync(h.player,""));
        ServerPlayerEvents.COPY_FROM.register((old,p,alive)->{
            for(var g:GuideBook.ALL) if(read(old,g.id())) p.addTag(PREFIX+g.id());
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->{
            var root=Commands.literal("guias").executes(c->{index(c.getSource().getPlayerOrException());return 1;});
            for(var g:GuideBook.ALL){
                root.then(Commands.literal(g.id()).executes(c->{
                    show(c.getSource().getPlayerOrException(),g,false,g.id());return 1;
                }));
                if(Set.of("terrenos","contratos","raids").contains(g.id()))
                    root.then(Commands.literal("iniciar").then(Commands.literal(g.id()).executes(c->{
                        require(c.getSource().getPlayerOrException(),g.id());return 1;
                    })));
            }
            dispatcher.register(root);
        });
    }
    private static boolean read(ServerPlayer p,String id){return p.getTags().contains(PREFIX+id);}
    private static void sync(ServerPlayer p,String tab){
        if(ServerPlayNetworking.canSend(p,State.TYPE)){
            var ids=GuideBook.ALL.stream().map(Guide::id).filter(id->read(p,id)).toList();
            ServerPlayNetworking.send(p,new State(String.join(",",ids),tab));
        }
    }
    private static Guide guide(String id){
        return GuideBook.ALL.stream().filter(g->g.id().equals(id)).findFirst().orElseThrow();
    }
    /** Only called by the proximity-checked guide interaction. Reading the library never unlocks the altar. */
    public static boolean npc(ServerPlayer p,String npc){
        if(npc.equals("f03")&&!read(p,"dungeon")){
            p.sendSystemMessage(text("§6"+com.pedrodalben.bigminecraftaddons.mission.PortoJourney.tale("porto_dungeon")));
            show(p,guide("dungeon"),true,"dungeon");return true;
        }
        if(npc.equals("p07")){
            if(require(p,"contratos"))sync(p,"diarias");
            return true;
        }
        return false;
    }
    public static boolean require(ServerPlayer p,String service){
        String id=service.equals("chaves")?"contratos":service;
        if(read(p,id))return true;
        if(id.equals("dungeon")){
            p.sendSystemMessage(Component.literal("§6Primeira expedição §f• Fale com o Faroleiro ao lado do altar em /warp dungeon. Sua chave continua com você."));
        }else show(p,guide(id),true,service);
        return false;
    }
    private static ItemStack icon(String id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
    private static Component text(String s){return Component.literal(s);}
    private static void index(ServerPlayer p){
        var elements=new ArrayList<PhonePage.Element>();
        var actions=new LinkedHashMap<String,Runnable>();
        for(var g:GuideBook.ALL){
            elements.add(new PhonePage.Element(g.id(),PhonePage.Kind.BUTTON,g.title(),
                    read(p,g.id())?"Rever guia":g.lessons().getFirst().title(),g.item()));
            actions.put(g.id(),()->show(p,g,false,g.id()));
        }
        elements.add(PhonePage.Element.button("back","Voltar","minecraft:arrow"));
        actions.put("back",()->{PhoneMenus.dismiss(p);p.closeContainer();sync(p,"guia");});
        if(openPhone(p,"Guias do Porto",elements,actions))return;
        var page=new ServerPage(p,"tutorial_index",text("Guias do Porto"),()->true);
        int slot=9;
        for(var g:GuideBook.ALL){
            page.card(slot++,icon(g.item()),text(g.title()),()->show(p,g,false,g.id()),
              text(read(p,g.id())?"Rever guia":g.lessons().getFirst().title()));
        }
        page.back(()->{p.closeContainer();sync(p,"guia");});
        page.open();
    }
    private static void show(ServerPlayer p,Guide g,boolean entry,String service){
        boolean farol=g.id().equals("dungeon");
        var label=entry?(farol?"Entendi, quero explorar!":"Entendi, continuar"):"Voltar aos guias";
        Runnable complete=()->{
            if(!entry){index(p);return;}
            if(farol && (p.level()!=p.getServer().overworld()||p.distanceToSqr(2056.5,80,-2317.5)>100)){
                PhoneMenus.dismiss(p);p.closeContainer();p.sendSystemMessage(text("Volte ao Faroleiro em /warp dungeon."));return;
            }
            PhoneMenus.dismiss(p);p.closeContainer();
            if(!p.addTag(PREFIX+g.id())&&!read(p,g.id())){
                p.sendSystemMessage(text("Não foi possível registrar a leitura. Avise a equipe."));return;
            }
            sync(p,service.equals("contratos")?"diarias":"");
            String command=switch(service){
                case "banco","ginasios","ranked","safari" -> service.equals("ginasios")?"ginasio":service;
                case "chaves" -> "dungeon contratos";
                default -> "";
            };
            if(!command.isBlank())p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),command);
            else if(farol)p.sendSystemMessage(text("§6Faroleiro §f• Após vencer Marina, use uma Chave do Farol no pedestal e escolha Fácil. Entrar na arena já conta, mesmo se perder. Confira /dungeon resgates se faltar a chave."));
            else if(service.equals("raids"))p.sendSystemMessage(text("Clique de novo no cristal com a chave certa. Consulte B → Chaves."));
            else if(service.equals("terrenos"))p.sendSystemMessage(text("Abra o mapa de terrenos no inventário para escolher os chunks da sua base."));
        };
        var elements=new ArrayList<PhonePage.Element>();
        int number=0;
        for(var lesson:g.lessons()){
            elements.add(new PhonePage.Element("lesson_"+number++,PhonePage.Kind.TEXT,lesson.title(),lesson.text(),lesson.item()));
        }
        String hint=!entry&&farol&&!read(p,"dungeon")?"Na primeira visita, fale com o Faroleiro em /warp dungeon."
                :entry?"Você poderá rever em B → Guias.":"Todos os tutoriais";
        if(!entry&&farol&&!read(p,"dungeon")){
            elements.add(PhonePage.Element.text("first_visit","Primeira visita",hint));
        }
        elements.add(new PhonePage.Element("continue",PhonePage.Kind.BUTTON,label,hint,"minecraft:lime_dye"));
        if(openPhone(p,g.title(),elements,Map.of("continue",complete)))return;
        var page=new ServerPage(p,"tutorial",text(g.title()),()->true);
        int slot=10;
        for(var lesson:g.lessons()){
            page.card(slot++,icon(lesson.item()),text(lesson.title()),null,text(lesson.text()));
        }
        if(!entry)page.back(()->index(p));
        page.card(31,new ItemStack(Items.LIME_DYE),text(label),complete,text(hint));
        page.highlight(31);
        page.open();
    }

    private static boolean openPhone(ServerPlayer p,String title,List<PhonePage.Element> elements,Map<String,Runnable> actions){
        try{
            return PhoneMenus.open(p,new PhonePage(title,PhonePage.Orientation.PORTRAIT,elements,PhoneConfig.theme()),actions,()->true);
        }catch(IllegalArgumentException error){
            return false;
        }
    }
}
