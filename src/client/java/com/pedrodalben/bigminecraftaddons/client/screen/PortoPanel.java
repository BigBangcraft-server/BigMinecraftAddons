package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.client.mission.CampaignGuide;
import com.pedrodalben.bigminecraftaddons.client.mission.MissionClient;
import com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud;
import com.pedrodalben.bigminecraftaddons.mission.MissionGuidance;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Board;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Entry;
import com.pedrodalben.bigminecraftaddons.mission.PortoJourney;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Sizing;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import static com.pedrodalben.bigminecraftaddons.client.mission.CampaignGuide.done;
import static com.pedrodalben.bigminecraftaddons.client.screen.MenuDefinition.MissionFilter;

/** The display reads the mission board. Only a real visit, battle or claim changes a receipt. */
final class PortoPanel {
    private final FlowLayout root;
    private final MenuTheme theme;
    private final int accent;
    private final Consumer<String> navigate;
    private final Consumer<Entry> card;
    private final Runnable clear;
    private int page;
    private boolean expanded, grade;
    private String topic = "";
    private Board board;
    private MissionFilter filter;

    PortoPanel(FlowLayout root, MenuTheme theme, int accent, Consumer<String> navigate,
               Consumer<Entry> card, Runnable clear) {
        this.root=root;
        this.theme=theme;
        this.accent=accent;
        this.navigate=navigate;
        this.card=card;
        this.clear=clear;
    }

    static boolean handles(MissionFilter f) {
        return f==MissionFilter.NEXT || f==MissionFilter.JOURNEY || f==MissionFilter.PORTO || f==MissionFilter.REWARDS;
    }

    void show(Board board, MissionFilter filter) {
        this.board=board;
        this.filter=filter;
        redraw();
    }

    private void redraw() {
        root.clearChildren();
        clear.run();
        switch (filter) {
            case NEXT -> home();
            case JOURNEY -> journey();
            case PORTO -> discover();
            case REWARDS -> rewards();
            default -> throw new IllegalStateException();
        }
    }

    private void line(String value, boolean heading) {
        if (value.isBlank()) return;
        var label=MenuScreen.label(Component.literal(value),heading?accent:theme.colors.text());
        label.horizontalSizing(Sizing.fill());
        root.child(label);
    }

    private void action(String title, Runnable work) {
        var button=Components.button(Component.literal(title), b -> work.run()).textShadow(false);
        button.sizing(Sizing.fill(),Sizing.fixed(18));
        button.renderer((context,widget,delta)->theme.drawButton(context,widget,MenuTheme.ButtonRole.STANDARD,accent));
        root.child(button);
    }

    private void tab(String label,String id) {
        action(label,()->navigate.accept(id));
    }

    private void command(String label, String command) {
        var mc=Minecraft.getInstance();
        var con=mc.getConnection();
        if (con==null || con.getCommands().getRoot().getChild(command)==null) return;
        action(label,()->{
            if (mc.getConnection()!=con) return;
            mc.setScreen(null);
            con.sendCommand(command);
        });
    }

    private boolean league() { return board.profile().startsWith(MissionPackets.LEAGUE_PROFILE); }

    private String nextRank() {
        if (!done(board,"primeira_captura")) return "Capture um selvagem na Jornada para chegar a Aprendiz.";
        if (!done(board,"insignia_agua")) return "Vença Marina para chegar a Desafiante.";
        if (!done(board,"rota_18")) return "Vença Miro para chegar a Veterano e conferir a ranqueada.";
        if (!done(board,"rota_54")) return "Conquiste a Liga para chegar a Campeão.";
        return "Liga concluída. Confira sua graduação no perfil.";
    }

    private void status() {
        var trail=MissionClient.trail();
        if (trail!=null) line(MissionClient.catalogText(trail.status()),false);
        line(board.profile(),false);
        action(grade?"Fechar explicação":"Como subir de graduação?",()->{grade=!grade;redraw();});
        if (grade) {
            line(nextRank(),true);
            line("A promoção segue a Jornada. O limite permite treinar até aquele nível. Cada Pokémon ainda precisa ganhar experiência.",false);
            line("Os seis líderes dão insígnias. Ginásios de jogadores dão medalhas. Elo é da ranqueada. XP de expedição pertence ao Farol.",false);
            command("Conferir graduação","rankup");
        }
    }

    private void home() {
        var current=CampaignGuide.objective(board);
        line(CampaignGuide.chapter(board),true);
        if (!CampaignGuide.licensed(board)) {
            if (!done(board,"boas_vindas")) line("Escolha seu parceiro, construa uma base e volte ao Porto para disputar a Liga.",false);
            if (current!=null) {
                line(current.title(),true);
                line(current.canClaim()?"Libere espaço para os suprimentos em Prêmios.":MissionGuidance.hint(current),false);
            }
            tab("Abrir Jornada","jornada");
            status();
            return;
        }
        if (league()) {
            line("Sua tentativa continua. Os prêmios chegam ao final. Use remédios entre as batalhas.",false);
            command("Ver próxima luta","trilha");
            return;
        }
        if (done(board,"rota_54")) {
            line("Liga conquistada! Prepare uma defesa, dispute a ranqueada ou complete sua coleção.",false);
            tab("Ginásios e competição","servicos");
        } else {
            line("Escolha um lugar para morar ou prepare a equipe para o próximo desafio.",false);
        }
        tab("Seguir a campanha","jornada");
        action("Explorar e proteger minha base",()->{ ObjectiveHud.interest("base"); expanded=!expanded; redraw(); });
        if (expanded) {
            line("A viagem leva a um local aleatório. Marque o terreno no mapa do FTB Chunks. Confira o nome da equipe e use /sethome casa antes de voltar ao Porto com /spawn.",false);
            command("Viajar para um local aleatório","rtp");
            tab("Ver equipe","equipe");
        }
        tab("Conhecer o Porto","porto");
        tab("Hoje • diárias e eventos","diarias");
        long ready=board.missions().stream().filter(e->!e.reading() && e.canClaim()).count();
        tab(ready==0?"Prêmios e histórico":"Prêmios • "+ready+" para retirar","premios");
        var idea=suggest(board,ObjectiveHud.interest());
        if (idea!=null) {
            line("Sugestão opcional • "+LABELS.get(TOPICS.indexOf(group(idea.id()))),true);
            card.accept(idea);
        }
        status();
    }

    private void journey() {
        line(CampaignGuide.chapter(board),true);
        if (CampaignGuide.licensed(board)) {
            command("Consultar Cartão de Treinador","trilha");
            return;
        }
        var next=CampaignGuide.objective(board);
        if (next!=null) {
            if (next.id().equals("parceiro") && CampaignGuide.pending(next)) action("Escolher meu parceiro",()->{
                var mc=Minecraft.getInstance();
                if (mc.getConnection()!=null) {
                    mc.setScreen(null);
                    new com.cobblemon.mod.common.net.messages.server.starter.RequestStarterScreenPacket().sendToServer();
                }
            });
            if (done(board,"insignia_agua") && !done(board,"porto_dungeon") && !done(board,"porto_safari"))
                line("Antes de Iara, entre no Farol e no Safári em qualquer ordem. Uma chave no Farol. Primeira visita gratuita no Safári.",false);
            card.accept(next);
            if (next.id().equals("porto_dungeon") && !done(board,"porto_safari"))
                board.missions().stream().filter(e->e.id().equals("porto_safari") && CampaignGuide.pending(e)).findFirst().ifPresent(card);
            if (PortoJourney.victory(next.id())) {
                var levels=PartySnapshot.read().slots().stream().flatMap(java.util.Optional::stream)
                        .map(m->String.valueOf(m.level())).toList();
                if (!levels.isEmpty()) line("Níveis da equipe • "+String.join(" · ",levels),false);
            }
        } else line("Você chegou ao fim da campanha. Escolha seu próximo desafio na Rede.",false);
        command("Minha trilha • Cartão e preparação","trilha");
        if (done(board,"treino_lago") && board.missions().stream().anyMatch(e->e.id().equals("doces_ponte")&&e.canClaim()))
            tab("Retirar os cinco Doces de EXP","premios");
        tab("Prêmios e histórico","premios");
        status();
        tab("Voltar ao início","inicio");
    }

    private static final List<String> TOPICS=List.of("base","mercado","equipe","hoje","lutas","colecao");
    private static final List<String> LABELS=List.of("Casa e proteção","Suprimentos e comércio","Equipe e viagens","Atividades do dia","Batalhas e Liga","Coleção e pesquisa");
    static String group(String key) {
        return switch (key) {
            case "descoberta_s08","descoberta_v09","descoberta_s09" -> "base";
            case "porto_p04","porto_p05","porto_p06","porto_p09","descoberta_p02" -> "mercado";
            case "descoberta_p03","descoberta_r01","descoberta_s01","porto_p08","descoberta_e09" -> "equipe";
            case "porto_p07","descoberta_e01","descoberta_c04","descoberta_e08" -> "hoje";
            case "descoberta_e05","descoberta_c06","descoberta_c07","descoberta_c08","descoberta_c09" -> "lutas";
            default -> "colecao";
        };
    }

    static Entry suggest(Board b,String interest) {
        if (!CampaignGuide.licensed(b)) return null;
        var priority = done(b,"rota_34") ? "descoberta_c08" : done(b,"rota_18") ? "descoberta_c09" : "descoberta_s08";
        return b.missions().stream().filter(e->!e.daily() && PortoJourney.visit(e.id()) && CampaignGuide.pending(e))
                .filter(e->!e.id().equals("descoberta_c08") || done(b,"rota_34"))
                .filter(e->!e.id().equals("descoberta_c09") || done(b,"rota_18"))
                .min(Comparator.comparingInt(e->(group(e.id()).equals(interest)?0:10)
                        + (e.id().equals(priority)?0:e.id().equals("descoberta_s08")?1:e.id().equals("descoberta_v09")?2:3)))
                .orElse(null);
    }

    private void discover() {
        line("Conhecer o Porto • visitas opcionais",true);
        line("Converse com o guia para receber o prêmio uma vez. Nenhuma compra ou inscrição é necessária. Caminho fixa o destino no placar.",false);
        if (topic.isEmpty()) {
            for (String key : TOPICS) action(LABELS.get(TOPICS.indexOf(key)),()->{
                topic=key; page=0; ObjectiveHud.interest(key); redraw();
            });
            tab("Voltar ao início","inicio");
            return;
        }
        action("Voltar aos assuntos",()->{topic="";page=0;redraw();});
        var visits=board.missions().stream().filter(e->!e.daily() && PortoJourney.visit(e.id()) && topic.equals(group(e.id())))
                .sorted(Comparator.comparingInt(e->e.claimed()?2:e.canClaim()?0:1)).toList();
        line(LABELS.get(TOPICS.indexOf(topic)),true);
        visits.forEach(card);
    }

    private void rewards() {
        line("Prêmios e histórico", true);
        var all=board.missions().stream().filter(MissionFilter.REWARDS::accepts)
                .sorted(Comparator.comparingInt(e->!e.claimed()?0:1)).toList();
        long pending=all.stream().filter(e->!e.claimed()).count();
        line(league()?"Liga em curso. Os prêmios serão entregues ao encerrar a tentativa.":
                pending==0?"Nenhum prêmio pendente.":pending+" para retirar. Confira o espaço na mochila. As diárias expiram à meia-noite de Brasília.",false);
        tab("Voltar ao início","inicio");
        int last=Math.max(0,(all.size()-1)/5);
        page=Math.min(page,last);
        if (last>0) {
            line("Página "+(page+1)+" de "+(last+1),true);
            if (page>0) action("Anterior",()->{page--;redraw();});
            if (page<last) action("Próximo",()->{page++;redraw();});
        }
        for (var e : all.stream().skip(5L*page).limit(5).toList()) {
            if (e.claimed()) {
                var item=new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(e.rewardItem()));
                line((e.daily()?"Hoje • ":"")+e.title()+" • Recebido",true);
                line(e.rewardCount()+" × "+MissionClient.rewardName(item).getString(),false);
            } else card.accept(e);
        }
    }
}
