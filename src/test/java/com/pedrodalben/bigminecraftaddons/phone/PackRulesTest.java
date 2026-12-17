package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PackRulesTest {
    private final PackRules rules = PackRules.parse("""
            {"schema":1,"version":"1.3.0","required_mods":{"cobblemon":"1.8.4","bigminecraftaddons":"0.8.0"}}
            """);

    @Test void acceptsRequiredVersionsAndIgnoresAdditionalMods() {
        assertNull(rules.mismatch("1.3.0", Map.of("cobblemon", "1.8.4", "bigminecraftaddons", "0.8.0", "sodium", "1.0")));
    }

    @Test void rejectsOldPackOrMissingAndDifferentMods() {
        assertNotNull(rules.mismatch("1.2.0", Map.of("cobblemon", "1.8.4", "bigminecraftaddons", "0.8.0")));
        assertNotNull(rules.mismatch("1.3.0", Map.of("cobblemon", "1.8.4")));
        assertNotNull(rules.mismatch("1.3.0", Map.of("cobblemon", "1.8.3", "bigminecraftaddons", "0.8.0")));
    }

    @Test void rejectsMalformedManifests() {
        assertThrows(IllegalArgumentException.class, () -> PackRules.parse("{}"));
        assertThrows(IllegalArgumentException.class, () -> PackRules.parse("{\"schema\":1,\"version\":\"1.3.0\",\"required_mods\":{\"!\":\"1\"}}"));
    }
}
