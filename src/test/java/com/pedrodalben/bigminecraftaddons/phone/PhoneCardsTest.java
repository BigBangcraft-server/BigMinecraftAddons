package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PhoneCardsTest {
    @Test void preservesCardsAndUsesIdsForActionsWithDuplicateLabels() {
        var cards = List.of(
                Map.of("id", "slot_1", "label", "Escolher", "description", "Primeira opção", "icon", "minecraft:book"),
                Map.of("id", "slot_2", "label", "Escolher", "description", "Segunda opção"),
                Map.of("id", "info", "label", "Regras", "description", "Leia antes de confirmar"));
        var page = PhoneCards.page("Menu", cards, Set.of("slot_1", "slot_2"));
        assertEquals(PhonePage.Kind.BUTTON, page.elements().getFirst().kind());
        assertEquals("Primeira opção", page.elements().getFirst().value());
        assertEquals(PhonePage.Kind.VALUE, page.elements().getLast().kind());
        assertEquals(page, PhonePage.fromJson(page.toJson()));
        assertThrows(IllegalArgumentException.class, () -> PhoneCards.page("Menu", cards, Set.of("unknown")));
        assertThrows(IllegalArgumentException.class, () -> PhoneCards.page("Menu",
                List.of(Map.of("id", "x", "label", "x", "description", "x".repeat(241))), Set.of()));
    }
}
