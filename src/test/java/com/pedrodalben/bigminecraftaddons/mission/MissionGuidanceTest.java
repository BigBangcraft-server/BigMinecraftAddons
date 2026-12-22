package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class MissionGuidanceTest {
    @Test void routesMatchTheButtonForEachPendingReward() {
        assertEquals("/jornada → Prêmios → Resgatar", MissionGuidance.claim("dia_treino_1", true));
        assertEquals("/jornada → Prêmios → Resgatar", MissionGuidance.claim("aprendizado", false));
        assertEquals("/jornada → Prêmios → Retirar", MissionGuidance.claim("porto_p07", false));
        assertEquals("/jornada → Prêmios → Retirar", MissionGuidance.claim("rota_54", false));
        assertEquals(MissionGuidance.CLAIM, MissionGuidance.claim("porto_p07", true));
        assertEquals("Use " + MissionGuidance.STORED + ".",
                MissionGuidance.hint("treino_lago", false, "Use B → Jornada → Resgatar."));
    }

    @Test void separatesTheRouteFromTheTitleAndKeepsTheLeagueRestriction() {
        assertEquals("Diária concluída • Treine sua equipe\n/jornada → Prêmios → Resgatar",
                MissionGuidance.completion("Treine sua equipe", true, false));
        assertEquals("Objetivo concluído • Primeiro treino\nApós a Liga, use /jornada → Prêmios → Resgatar",
                MissionGuidance.completion("Primeiro treino", false, true));
    }

    @Test void correctsSavedHintsWithoutChangingOtherKeyBindings() {
        for (var old : new String[]{"B → Hoje", "B → Diárias", "Celular → Hoje"}) {
            assertEquals("Use " + MissionGuidance.CLAIM + " antes da meia-noite.",
                    MissionGuidance.directions("Use " + old + " → Resgatar antes da meia-noite."));
        }
        String unrelated = "Use B → Chaves. Pressione M. ";
        assertEquals(unrelated + "Use " + MissionGuidance.CLAIM + ".",
                MissionGuidance.directions(unrelated + "Resgate em B."));
        assertEquals(MissionGuidance.CLAIM, MissionGuidance.directions(MissionGuidance.CLAIM));
    }

    @Test void presentsSavedRoutesWithTheServerLabels() {
        String claim = "/jornada → Recompensas → Receber";
        String stored = "/jornada → Recompensas → Recolher";
        String campaign = "/jornada → Objetivos";
        String original = "Use §a/jornada → Prêmios → Resgatar§f ou /jornada → Prêmios → Retirar."
                + " Veja /jornada → Hoje ou /jornada → Desafios. Pressione B para abrir o relógio.";
        assertEquals("Use §a" + claim + "§f ou " + stored
                        + ". Veja " + campaign + " → Hoje ou " + campaign + " → Desafios. Pressione B para abrir o relógio.",
                MissionGuidance.presentRoutes(original, claim, stored, campaign));
        assertEquals("Veja /jornada.", MissionGuidance.presentRoutes("Veja /jornada → Hoje.", claim, stored, "/jornada"));
    }

    @Test void adaptsOnlyMissionDirectionsInPersistedDialogues() throws Exception {
        var json = JsonParser.parseString("""
                {"tutorial.contratos.licao2.texto":"Use B → Hoje → Resgatar.",
                 "visita.p07":"§eAbra Celular → Hoje", "custom":"B → Hoje"}
                """).getAsJsonObject();
        var texts = DialogueTexts.parse(json);
        assertEquals("Use " + MissionGuidance.CLAIM + ".", texts.get("tutorial.contratos.licao2.texto"));
        assertEquals("§eAbra /jornada → Hoje", texts.get("visita.p07"));
        assertEquals("B → Hoje", texts.get("custom"));
    }
}
