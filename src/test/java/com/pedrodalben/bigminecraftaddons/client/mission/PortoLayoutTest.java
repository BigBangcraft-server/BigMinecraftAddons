package com.pedrodalben.bigminecraftaddons.client.mission;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class PortoLayoutTest {
    @Test void minimapAndHotbarRemainClearAtEverySupportedGuiHeight() {
        for (int h = 240; h <= 1080; h++) {
            for (int lines = 1; lines <= 15; lines++) {
                var layout = PortoLayout.belowMap(h, lines);
                assertTrue(layout.top() >= h / 3 + 24);
                assertTrue(layout.scale() > 0 && layout.scale() <= 1);
                assertTrue(layout.top() + (lines * 9 + 12) * layout.scale() <= h - 47.99f);
            }
        }
    }

    @Test void normalWindowsKeepVanillaFontSize() {
        var small = PortoLayout.belowMap(320, 13);
        assertEquals(72, small.vanillaTop());
        assertEquals(130, small.top());
        assertEquals(1f, small.scale());
        var large = PortoLayout.belowMap(720, 13);
        assertEquals(large.vanillaTop(), large.top());
        assertEquals(1f, large.scale());
    }
}
