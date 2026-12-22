package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JourneyTextsTest {
    @TempDir Path config;

    @Test void partialOverridesPreserveDefaultsAndTreatInterpolatedNamesLiterally() throws IOException {
        write("notificacoes.json", """
                {"daily":"Diária pronta • {missao}\\n{caminho}"}
                """);
        var texts = JourneyTexts.load(config);
        assertEquals("Diária pronta • A$1 {rótulo}\n/jornada → Prêmios → Resgatar",
                texts.notice("daily", Map.of("missao", "A$1 {rótulo}", "caminho", MissionGuidance.CLAIM)));
        assertEquals("Retirar", texts.reward("stored"));
        assertEquals("Recompensa resgatada.", texts.notice("claim_claimed", Map.of()));
    }

    @Test void rejectsMistypedVariablesRepeatedKeysAndLabelsTooLargeForACombinedCard() throws IOException {
        for (String invalid : new String[]{
                "{\"daily\":\"{nome}\\n{caminho}\"}",
                "{\"claim_claimed\":\"OK\",\"claim_claimed\":\"Duplicada\"}",
                "{\"claim_claimed\":7}"}) {
            write("notificacoes.json", invalid);
            assertTrue(assertThrows(IOException.class, () -> JourneyTexts.load(config))
                    .getMessage().contains("notificacoes.json"));
        }
        write("notificacoes.json", "{}");
        write("premios.json", "{\"received\":\"" + "x".repeat(63) + "\"}");
        assertTrue(assertThrows(IOException.class, () -> JourneyTexts.load(config)).getMessage().contains("received"));
    }

    private void write(String file, String text) throws IOException {
        var folder = Files.createDirectories(config.resolve("textos/pt_br/jornada"));
        Files.writeString(folder.resolve(file), text);
    }
}
