package com.pedrodalben.bigminecraftaddons;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ModulesTest {
    @Test
    void modulesCanBeDisabledIndependently() {
        var modules = Modules.parse("{\"hud\":false,\"profile\":false,\"season_pass\":true}");
        assertFalse(modules.contains(Modules.HUD));
        assertFalse(modules.contains(Modules.PROFILE));
        assertTrue(modules.contains(Modules.ACHIEVEMENTS));
        assertTrue(modules.contains(Modules.COMMUNITY));
        assertTrue(modules.contains(Modules.SEASON_PASS));
    }

    @Test
    void modulesRejectUnknownNamesAndNonBooleanValues() {
        assertThrows(IllegalArgumentException.class, () -> Modules.parse("{\"unrecognized\":false}"));
        assertThrows(IllegalArgumentException.class, () -> Modules.parse("{\"hud\":\"false\"}"));
        assertThrows(IllegalArgumentException.class, () -> Modules.parse("{\"hud\":null}"));
    }
}
