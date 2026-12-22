package com.pedrodalben.bigminecraftaddons.mission;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

/** Optional season itinerary. Only enabled by the Porto catalog, never in a standalone world. */
final class Porto {
    static final List<String> TOUR = List.of("visita_inicial", "boas_vindas", "porto_p01", "porto_p02",
            "parceiro", "porto_p03");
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
                || catalog.complete(state,"porto_p03")) return state;
        var done = new HashMap<>(state.fixed());
        for (String id : TOUR) done.putIfAbsent(id,new MissionState.Progress(1,true));
        return new MissionState(Map.copyOf(done),state.daily());
    }
    static boolean acceptsVisit(String npc) {
        return npc != null && ("spawn".equals(npc) || npc.matches("p0[1-3]") || !PortoJourney.visits(npc).isEmpty());
    }
    static String dialogue(String npc) {
        String fallback = switch (npc) {
            case "spawn" -> "Aqui você pode construir uma casa e treinar uma equipe para a Liga. Abra o Celular do Treinador e selecione Jornada para encontrar o Sineiro.";
            case "p01" -> "Você pode treinar seus Pokémon até o nível 10. Sua primeira captura libera a graduação Aprendiz. Vá ao Laboratório da Maré, a sudeste da Praça dos Sinos. Fale com a pesquisadora no balcão. J abre o mapa; procure o ! da missão. Se remapeou J, use o controle do mapa do JourneyMap. A trilha azul também ajuda. Atalho: /warp laboratorio.";
            case "p02" -> "Pressione M para escolher seu primeiro parceiro. Depois, Vá ao Centro Pokémon, a oeste e um pouco ao norte do Laboratório. Fale com a enfermeira. J abre o mapa; procure o ! da missão. Se remapeou J, use o controle do mapa do JourneyMap. A trilha azul também ajuda. Não vê a trilha? Use o mapa e procure o !; se quiser ver a trilha azul, confira Partículas nas opções de vídeo. Releia em B → Jornada. Atalho: /warp centro.";
            case "p06" -> "Aqui você pode ver os prêmios das caixas antes de abrir uma. A chave do Farol é diferente. O comandante da estação vai explicar.";
            case "p08" -> "Depois de vencer Marina, fale com o Faroleiro em /warp dungeon e use a chave no pedestal. O cofre de vitória pode conter uma chave de raid para usar no cristal do nível correspondente.";
            case "p07" -> "Aqui na Casa dos Contratos, você recebe três desafios por dia. Eles já estão ativos!\n§fSe a meta for capturar três Pokémon, cada captura conta automaticamente.\n§eConfira as metas em /jornada → Hoje.§f Ao terminar, use §a/jornada → Prêmios → Resgatar§f. Os contratos mudam à meia-noite (Brasília).\n§bPara outras tarefas, use /jornada → Desafios.";
            case "p03" -> "Use a máquina para curar sua equipe e o PC para guardar Pokémon. Siga a trilha até a ponte e capture um selvagem na grama.";
            case "p09" -> "No PokéMarket, o preço é definido pelos jogadores. Confira a espécie antes de comprar. Vá ao mercado municipal para conhecer a loja oficial.";
            case "p05" -> "Aqui você compra suprimentos na loja oficial. Para negociar com outros jogadores, visite /warp lojas.";
            case "p04" -> "Confira a cotação antes de trocar CobbleDollars por coins. Você pode consultar os preços sem fechar a troca.";
            default -> "";
        };
        return DialogueTexts.text("visita." + npc, fallback);
    }
}
