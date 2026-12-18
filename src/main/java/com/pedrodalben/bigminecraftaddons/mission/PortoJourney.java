package com.pedrodalben.bigminecraftaddons.mission;

import java.util.List;
import java.util.Set;

/** Stable campaign and guide identities shared by the Central and the server. */
public final class PortoJourney {
    private PortoJourney() {}
    private static final Set<String> NEW_GUIDES = Set.of("p02","p03","s01","e09","e05","s08","s09",
            "v09","r01","c07","e01","c04","v01","e08","c09","c08","p09","c06","e07");
    private static final Set<String> VISITS = Set.of("porto_p04","porto_p05","porto_p06","porto_p07","porto_p08","porto_p09");
    private static final Set<String> LEADERS = Set.of("treino_lago","insignia_agua","insignia_planta",
            "insignia_rocha","insignia_eletrico","insignia_fantasma","insignia_sombrio");
    public static final List<String> LEAGUE = List.of("rota_50","rota_51","rota_52","rota_53","rota_54");
    public static final List<String> LIGHTS = List.of("rota_45","rota_46","rota_47","rota_48","rota_49");
    public static final List<String> STORY = List.of("porto_dungeon","insignia_planta","rota_04","rota_15","rota_18","insignia_rocha",
            "insignia_sombrio","rota_44","rota_45","rota_46","rota_47","rota_48","rota_49","rota_54");
    public static boolean newVisit(String id) {
        return id.startsWith("descoberta_") && NEW_GUIDES.contains(id.substring(11));
    }
    public static boolean visit(String id) { return VISITS.contains(id) || newVisit(id); }
    public static boolean victory(String id) {
        return LEADERS.contains(id) || id.matches("rota_(0[4-9]|1[0-8]|2[01245689]|30|3[2-9]|4[0-9]|5[0-4])");
    }

    // Only the validated physical NPC interaction calls this. A visit never grants access to an activity.
    static List<String> visits(String npc) {
        String key = switch (npc) {
            case "v01_1" -> "v01";
            case "v09_1","v09_2","v09_3","v09_4","v09_5","v09_6" -> "v09";
            case "c01","c05" -> "c04";
            case "e02","e03","e04","e04b","e04c","e06","e06b" -> "e01";
            default -> npc;
        };
        if (key.equals("p09")) return List.of("porto_p09","descoberta_p09");
        if (VISITS.contains("porto_"+key)) return List.of("porto_"+key);
        return NEW_GUIDES.contains(key) ? List.of("descoberta_"+key) : List.of();
    }

    public static String tale(String id) {
        String fallback = switch (id) {
            case "porto_dungeon" -> "Faroleiro • Na noite da neblina, acendi o Farol e cinco luzes me responderam. Todas do lado de terra.";
            case "insignia_planta" -> "Você venceu o desafio do Bosque. A missão foi concluída."
                    + "\n\nPróximo passo: vá ao Laboratório da Maré com /warp laboratorio. Deixe 8 espaços livres no inventário e fale com a pesquisadora no balcão para receber a Licença de Explorador e sua mochila.";
            case "rota_04" -> "Bia • Minha avó deixa uma lamparina na janela quando alguém sai pra treinar.";
            case "rota_15" -> "Luna • Do alto, vi as janelas piscarem. Três vezes depressa, duas bem devagar.";
            case "rota_18" -> "Miro • Três clarões curtos, dois longos… Bento bate esse ritmo na bigorna. Procure a Ferraria no Porto.";
            case "insignia_rocha" -> "Bento • As famílias já tinham passado. Faltava saber se os guias também tinham voltado.";
            case "insignia_sombrio" -> "Noah • O Farol continuou aceso mesmo depois que a última família chegou.";
            case "rota_44" -> "Mel • A Guardiã do Coral estava na estrada naquela noite.";
            case "rota_45" -> "Coral • Segui com a primeira família até a ponte. De lá ainda dava pra ver o Farol.";
            case "rota_46" -> "Cinzas • Acendi duas lamparinas com a mesma brasa. Uma ficou com um menino que tinha medo do escuro.";
            case "rota_47" -> "Aurora • Quando a última família passou, fiz a conta. Ainda faltava gente na estrada.";
            case "rota_48" -> "Trovão • Vi quatro respostas. Deixei minha luz acesa pra última pessoa achar o caminho.";
            case "rota_49" -> "Abismo • A quinta luz era a minha. Nós cinco guiamos as famílias e respondemos ao Farol. Três curtos, dois longos. Todos de volta.";
            case "rota_54" -> "Campeã • Quando você chegou, alguém te mostrou o caminho. Se acender uma luz na sua janela, alguém saberá que pode bater à porta.";
            default -> "";
        };
        return DialogueTexts.text("historia." + id, fallback);
    }
}
