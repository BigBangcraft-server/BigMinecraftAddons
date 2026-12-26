package com.pedrodalben.bigminecraftaddons.effects;

import java.util.HashSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectsTest {
    @Test void timing() {
        EffectTiming t = new EffectTiming();
        t.arrived(100);
        t.arrived(101);
        assertTrue(t.consumeArrival(120));
        assertFalse(t.consumeArrival(121));
        t.arrived(150);
        assertFalse(t.consumeArrival(150));
        t.arrived(160);
        assertFalse(t.consumeArrival(200));
        assertTrue(t.capture(210));
        assertFalse(t.capture(239));
        assertTrue(t.capture(240));
    }
    @Test void catalog() throws Exception {
        var ids = new HashSet<String>();
        for (Effect e : Effect.values()) {
            assertTrue(ids.add(e.id));
            assertSame(e, Effect.lookup(e.id));
            assertEquals(16, ImageIO.read(getClass().getResource("/assets/bigminecraftaddons/" + e.texture())).getWidth());
            for (int i=0; i<8; i++) for (int j=0; j<=18; j++) {
                var p = e.pose(i,j/18.0);
                assertTrue(Math.hypot(p.x(),p.z()) < 1 && p.y() >= 0 && p.y() < 1.4);
                assertTrue(p.alpha() >= 0 && p.alpha() <= .7 && p.size() <= .21);
            }
        }
        assertEquals(12, ids.size());
        assertNull(Effect.lookup("wing_1"));
        assertNull(Effect.lookup(null));
    }
}
