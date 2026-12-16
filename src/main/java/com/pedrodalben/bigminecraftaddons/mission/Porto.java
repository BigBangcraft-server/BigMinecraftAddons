package com.pedrodalben.bigminecraftaddons.mission;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

/** Optional season itinerary. Only enabled by the Porto catalog, never in a standalone world. */
final class Porto {
    static final List<String> TOUR = List.of("visita_inicial", "boas_vindas", "porto_p01", "porto_p02",
            "parceiro", "porto_p06", "porto_p08", "porto_p07", "porto_p03", "porto_p09", "porto_p05", "porto_p04");
    private Porto() {}

    static boolean enabled(MissionCatalog catalog) {
        return catalog != null && catalog.fixedById.containsKey("porto_p01");
    }
    static String next(MissionCatalog catalog, MissionState state) {
        if (!enabled(catalog) || catalog.complete(state,"primeira_captura")) return "";
        for (var id : TOUR) if (!catalog.complete(state,id)) return id;
        return "primeira_captura";
    }
    static String visit(String npc) {
        return npc.equals("spawn") ? "visita_inicial" : "porto_" + npc;
    }
    static MissionState migrate(MissionCatalog catalog, MissionState state) {
        if (!enabled(catalog) || !catalog.complete(state,"primeira_captura")
                || catalog.complete(state,"porto_p04")) return state;
        var done = new HashMap<>(state.fixed());
        for (String id : TOUR) done.putIfAbsent(id,new MissionState.Progress(1,true));
        return new MissionState(Map.copyOf(done),state.daily());
    }
    static String dialogue(String npc) {
        return switch (npc) {
            case "spawn" -> "Bem-vindo ao Porto! Sou Lia. Leve estes pães e abra a Central com B. Abra Jornada. Explore o Porto até vencer Marina e Iara. Depois, volte ao laboratório para liberar o mundo aberto.";
            case "p01" -> "Sou o sineiro. As vitórias nos ginásios liberam novos níveis de treino. Guarde estas bolas até terminar a visita. O laboratório fica a oeste.";
            case "p02" -> "As frutas ajudam seu parceiro a recuperar a vida. Escolha seu inicial com M. Se já escolheu, siga para a Casa das Caixas.";
            case "p06" -> "Aqui você pode ver os prêmios das caixas antes de abrir uma. A chave do Farol é diferente. O comandante da estação vai explicar.";
            case "p08" -> "A primeira insígnia libera o Farol. Quando tiver a chave, use-a no altar de /warp dungeon. Agora procure a Casa dos Contratos.";
            case "p07" -> "Aqui na Casa dos Contratos, você recebe três desafios por dia. Eles já estão ativos!\n§fSe a meta for capturar três Pokémon, cada captura conta automaticamente.\n§eAbra B → Diárias §fpara acompanhar cada meta e clicar em §aResgatar§f quando terminar. Os contratos mudam à meia-noite (Brasília).\n§bPela visita, leve três Mounjaros. Agora siga até o Centro Pokémon.";
            case "p03" -> "Use a máquina para curar sua equipe e o PC para trocar reservas. A seguir, conheça a loja dos treinadores.";
            case "p09" -> "No PokéMarket, o preço é definido pelos jogadores. Confira a espécie antes de comprar. Vá ao mercado municipal para conhecer a loja oficial.";
            case "p05" -> "Aqui você compra suprimentos na loja oficial. Não precisa gastar nada agora. Visite o banco para terminar o passeio.";
            case "p04" -> "Confira a cotação antes de trocar CobbleDollars por coins. Agora siga a trilha azul até a ponte e capture um Pokémon selvagem.";
            default -> "";
        };
    }
}
