package com.pedrodalben.bigminecraftaddons.client.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class DialogueClientTest {
    @Test
    void keepsSentencesTogetherAcrossPages() {
        assertEquals(List.of(2, 3), DialoguePagination.pageSizes(List.of(
                "Após vencer Marina, use a chave", "no pedestal e escolha Fácil.",
                "Entrar na arena já conta, mesmo se", "perder. Confira /dungeon resgates",
                "se faltar a chave.")));
        assertEquals(List.of(3, 2), DialoguePagination.pageSizes(List.of("a", "b", "c", "d", "e")));
        assertEquals(List.of(4, 4), DialoguePagination.pageSizes(List.of("a", "b", "c", "d", "e", "f", "g", "h")));
    }
}
