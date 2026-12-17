package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PhoneInputsTest {
    private final PhonePage page = new PhonePage("Banco", PhonePage.Orientation.PORTRAIT, List.of(
            PhonePage.Element.input("amount", "Valor", "1"), PhonePage.Element.button("submit", "Enviar", "")));

    @Test void acceptsOnlyFieldsDeclaredByTheCurrentPage() {
        assertEquals(Map.of("amount", "10"), PhoneInputs.parse("{\"amount\":\"10\"}", page));
        assertThrows(IllegalArgumentException.class, () -> PhoneInputs.parse("{\"amount\":\"10\",\"price\":\"1\"}", page));
        assertThrows(IllegalArgumentException.class, () -> PhoneInputs.parse("{\"amount\":10}", page));
        assertThrows(IllegalArgumentException.class, () -> PhoneInputs.parse("{\"amount\":\"a\\nb\"}", page));
    }

    @Test void rejectsOversizedValues() {
        String json = "{\"amount\":\"" + "x".repeat(65) + "\"}";
        assertThrows(IllegalArgumentException.class, () -> PhoneInputs.parse(json, page));
    }
}
