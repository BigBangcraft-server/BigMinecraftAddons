package com.pedrodalben.bigminecraftaddons.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class DialogueContentTest {
    @Test
    void avoidsRepeatingTheSameHintAfterItsDiscovery() {
        var discovery = "Banco do Porto • Troque moedas. Veja a cotação.";
        assertEquals(discovery, DialogueContent.combine(List.of(discovery), "§eTroque moedas. §fVeja a cotação."));
        assertEquals(discovery + "\n\nConfira os serviços.",
                DialogueContent.combine(List.of(discovery), "Confira os serviços."));
        assertEquals("Uma orientação", DialogueContent.combine(List.of(), "Uma orientação"));
    }
}
