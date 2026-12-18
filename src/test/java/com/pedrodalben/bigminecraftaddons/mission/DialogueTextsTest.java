package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class DialogueTextsTest {
    @Test
    void acceptsAccentedTextAndMinecraftColors() throws IOException {
        var json = JsonParser.parseString("""
                {"visita.p03": "§bEnfermeira §f• Cuide bem dos seus Pokémon."}
                """).getAsJsonObject();
        assertEquals("§bEnfermeira §f• Cuide bem dos seus Pokémon.",
                DialogueTexts.parse(json).get("visita.p03"));
    }

    @Test
    void templateCoversEveryTutorialTitleAndLesson() throws Exception {
        try (var stream = getClass().getResourceAsStream("/porto/dialogos.json")) {
            var json = JsonParser.parseReader(new java.io.InputStreamReader(
                    java.util.Objects.requireNonNull(stream), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var texts = DialogueTexts.parse(json);
            DialogueTexts.reset();
            for (String id : new String[] {"spawn", "p01", "p02", "p03", "p04", "p05", "p06", "p07", "p08", "p09"}) {
                assertEquals(Porto.dialogue(id), texts.get("visita." + id), id);
            }
            for (String id : new String[] {"porto_dungeon", "rota_04", "rota_15", "rota_18", "insignia_rocha",
                    "insignia_sombrio", "rota_44", "rota_45", "rota_46", "rota_47", "rota_48", "rota_49", "rota_54"}) {
                assertEquals(PortoJourney.tale(id), texts.get("historia." + id), id);
            }
            for (var guide : com.pedrodalben.bigminecraftaddons.tutorial.GuideBook.ALL) {
                String prefix = "tutorial." + guide.id();
                assertEquals(guide.title(), texts.get(prefix + ".titulo"));
                for (int i = 0; i < guide.lessons().size(); i++) {
                    var lesson = guide.lessons().get(i);
                    String key = prefix + ".licao" + (i + 1);
                    assertEquals(lesson.title(), texts.get(key + ".titulo"));
                    assertEquals(lesson.text(), texts.get(key + ".texto"));
                }
            }
        }
    }

    @Test
    void rejectsMalformedOrEmptyMessages() {
        for (String input : new String[] {
                "{\"visita.p03\": 42}",
                "{\"visita.p03\": \"\"}",
                "{\"visita p03\": \"Olá\"}",
                "{\"visita.p03\": [\"Olá\"]}",
                "{\"opcao.kits\": \"linha 1\\nlinha 2\"}"
        }) {
            assertThrows(IOException.class,
                    () -> DialogueTexts.parse(JsonParser.parseString(input).getAsJsonObject()));
        }
    }
}
