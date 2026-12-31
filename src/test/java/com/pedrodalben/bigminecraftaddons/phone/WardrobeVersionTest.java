package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WardrobeVersionTest {
    @Test void wardrobeFitsExistingHandshake() throws Exception {
        String id;
        try (var stream = WardrobeVersionTest.class.getResourceAsStream("/client-version.txt")) {
            assertNotNull(stream);
            id = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).strip();
        }
        var rules = new PackRules(1, "lab", Map.of("bigminecraftaddons", id));
        assertTrue(id.length() <= 64);
        assertNull(rules.mismatch("lab", Map.of("bigminecraftaddons", id)));
        var hud = id + ".hud.1";
        assertTrue(hud.length() <= 64);
        assertNull(new PackRules(1, "lab", Map.of("bigminecraftaddons", hud))
                .mismatch("lab", Map.of("bigminecraftaddons", hud)));
        assertNotNull(rules.mismatch("lab", Map.of("bigminecraftaddons", "0.8.23")));
        assertThrows(IllegalArgumentException.class, () ->
            new PackRules(1, "lab", Map.of("bigminecraftaddons", "x".repeat(65))));
    }
}
