package com.pedrodalben.bigminecraftaddons.tutorial;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.mission.JourneyRewards;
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
            var root = Commands.literal("guias")
                    .executes(c -> { index(c.getSource().getPlayerOrException(), false); return 1; })
                    .then(Commands.literal("celular").executes(c -> {
                        index(c.getSource().getPlayerOrException(), true);
                        return 1;
                    }));
            for(var g:GuideBook.ALL){
                root.then(Commands.literal(g.id()).executes(c->{
                    show(c.getSource().getPlayerOrException(),guide(g.id()),false,g.id());return 1;
                }));
                if(Set.of("terrenos","contratos","raids").contains(g.id()))
                    root.then(Commands.literal("iniciar").then(Commands.literal(g.id()).executes(c->{
                        require(c.getSource().getPlayerOrException(),g.id());return 1;
                    })));
            }
            dispatcher.register(root);
        });
    }
    public static boolean needsFaroleiro(ServerPlayer player) {
        return !read(player, "dungeon");
    }

    private static boolean nearFaroleiro(ServerPlayer player) {
        boolean fallback = player.level() == player.getServer().overworld()
                && player.distanceToSqr(2056.5, 80, -2317.5) <= 100;
        return com.pedrodalben.bigminecraftaddons.mission.PortoNpcLocations.nearby(player, "f03", 100, fallback);
    }

    private static boolean read(ServerPlayer p,String id){return p.getTags().contains(PREFIX+id);}
    private static void sync(ServerPlayer p,String tab){
        if(ServerPlayNetworking.canSend(p,State.TYPE)){
            var ids=GuideBook.ALL.stream().map(Guide::id).filter(id->read(p,id)).toList();
            ServerPlayNetworking.send(p,new State(String.join(",",ids),tab));
        }
    }
    private static Guide guide(String id){
        return configured(GuideBook.ALL.stream().filter(g->g.id().equals(id)).findFirst().orElseThrow());
    }

    private static Guide configured(Guide guide) {
        var lessons = new ArrayList<GuideBook.Lesson>();
        for (int i = 0; i < guide.lessons().size(); i++) {
            var lesson = guide.lessons().get(i);
            String key = "tutorial." + guide.id() + ".licao" + (i + 1);
            lessons.add(new GuideBook.Lesson(
                    com.pedrodalben.bigminecraftaddons.mission.DialogueTexts.text(key + ".titulo", lesson.title()),
                    com.pedrodalben.bigminecraftaddons.mission.DialogueTexts.text(key + ".texto", lesson.text()),
                    lesson.item()));
        }
        return new Guide(guide.id(),
                com.pedrodalben.bigminecraftaddons.mission.DialogueTexts.text(
                        "tutorial." + guide.id() + ".titulo", guide.title()), guide.item(), List.copyOf(lessons));
    }
    /** Only called by the proximity-checked guide interaction. Reading the library never unlocks the altar. */
    public static boolean npc(ServerPlayer p,String npc){
        if(npc.equals("f03")&&!read(p,"dungeon")){
            String story = com.pedrodalben.bigminecraftaddons.mission.PortoJourney.tale("porto_dungeon");
            String prefix = "Faroleiro • ";
            String speech = story.startsWith(prefix) ? story.substring(prefix.length()) : story;
            Runnable tutorial = () -> show(p, guide("dungeon"), true, "dungeon");
            if (!com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.open(
                    p, npc, "Faroleiro", speech, tutorial)) {
                p.sendSystemMessage(text("§6" + story));
                tutorial.run();
            }
            return true;
        }
        if(npc.equals("p07")){
            if(require(p,"contratos"))sync(p,"diarias");
            return true;
        }
        return false;
    }
    /** The reception dialogue already teaches the introductory Safari lesson. */
    public static void safariReceptionExplained(ServerPlayer player) {
        if (!com.pedrodalben.bigminecraftaddons.mission.Missions.safariLocked(player))
            player.addTag(PREFIX + "safari");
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
    private static void index(ServerPlayer p, boolean fromHome){
        var elements=new ArrayList<PhonePage.Element>();
        var actions=new LinkedHashMap<String,Runnable>();
        for(var original:GuideBook.ALL){
            var g = configured(original);
            elements.add(new PhonePage.Element(g.id(),PhonePage.Kind.BUTTON,g.title(),
                    read(p,g.id())?"Rever guia":g.lessons().getFirst().title(),g.item()));
            actions.put(g.id(),()->show(p,g,false,g.id(),fromHome));
        }
        elements.add(PhonePage.Element.button("back","Voltar","minecraft:arrow"));
        actions.put("back", () -> returnFromIndex(p, fromHome));
        if(openPhone(p,"Guias do Porto",elements,actions))return;
        var page=new ServerPage(p,"tutorial_index",text("Guias do Porto"),()->true);
        int slot=9;
        for(var original:GuideBook.ALL){
            var g = configured(original);
            page.card(slot++,icon(g.item()),text(g.title()),()->show(p,g,false,g.id(),fromHome),
              text(read(p,g.id())?"Rever guia":g.lessons().getFirst().title()));
        }
        page.back(() -> returnFromIndex(p, fromHome));
        page.open();
    }
    private static void returnFromIndex(ServerPlayer player, boolean fromHome) {
        if (fromHome && PhoneConfig.openHome(player)) return;
        PhoneMenus.dismiss(player);
        player.closeContainer();
        sync(player, "guia");
    }

    private static void show(ServerPlayer p, Guide g, boolean entry, String service) {
        show(p, g, entry, service, false);
    }

    private static void show(ServerPlayer p,Guide g,boolean entry,String service,boolean fromHome){
        boolean farol=g.id().equals("dungeon");
        var label=entry?(farol?"Entendi, quero explorar!":"Entendi, continuar"):"Voltar aos guias";
        Runnable complete=()->{
            if(!entry){index(p, fromHome);return;}
            if(farol && !nearFaroleiro(p)){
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
            else if(farol) {
                String speech = com.pedrodalben.bigminecraftaddons.mission.DialogueTexts.text(
                        "tutorial.dungeon.concluido",
                        "Após vencer Marina, use uma Chave do Farol no pedestal e escolha Fácil. Entrar na arena já conta, mesmo se perder. Confira /dungeon resgates se faltar a chave.");
                if (!com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.open(p, "f03", "Faroleiro", speech, () -> {}))
                    p.sendSystemMessage(text("§6Faroleiro §f• " + speech));
            }
            else if(service.equals("raids"))p.sendSystemMessage(text("Clique de novo no cristal com a chave certa. Consulte Celular → Chaves."));
            else if(service.equals("terrenos"))p.sendSystemMessage(text("Abra o mapa de terrenos no inventário para escolher os chunks da sua base."));
        };
        var elements=new ArrayList<PhonePage.Element>();
        int number=0;
        for(var lesson:g.lessons()){
            String guidance = JourneyRewards.orient(p, lesson.text());
            if (guidance.length() > 240) break;
            elements.add(new PhonePage.Element("lesson_"+number++,PhonePage.Kind.TEXT,lesson.title(),guidance,lesson.item()));
        }
        if (g.id().equals("contratos") && JourneyRewards.supports(p)) {
            int limit = com.pedrodalben.bigminecraftaddons.mission.Missions.dailyRaidLimit(p);
            if (limit > 0 && elements.size() >= 2) {
                String goals = limit == 2 ? "na primeira e na terceira tarefas" : "na primeira tarefa";
                String path = com.pedrodalben.bigminecraftaddons.phone.PhoneConfig.journeyRewardsLabel();
                elements.set(1, PhonePage.Element.text("lesson_1", "Chaves de raid",
                        "Ganhe uma chave " + goals + ". Em /jornada → " + path
                        + ", resgate os itens e escolha as estrelas da chave até meia-noite de Brasília."));
            }
        }
        String hint=!entry&&farol&&!read(p,"dungeon")?"Na primeira visita, fale com o Faroleiro em /warp dungeon."
                :entry?"Você poderá rever em Celular → Guias.":"Todos os tutoriais";
        if(!entry&&farol&&!read(p,"dungeon")){
            elements.add(PhonePage.Element.text("first_visit","Primeira visita",hint));
        }
        String action = entry ? "continue" : "back";
        elements.add(new PhonePage.Element(action,PhonePage.Kind.BUTTON,label,hint,
                entry ? "minecraft:lime_dye" : "minecraft:arrow"));
        if(number==g.lessons().size()&&openPhone(p,g.title(),elements,Map.of(action,complete)))return;
        var page=new ServerPage(p,"tutorial",text(g.title()),()->true);
        int slot=10;
        for(var lesson:g.lessons()){
            page.card(slot++,icon(lesson.item()),text(lesson.title()),null,text(JourneyRewards.orient(p,lesson.text())));
        }
        if(!entry)page.back(() -> index(p, fromHome));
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
