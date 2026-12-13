package com.pedrodalben.bigminecraftaddons.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ServiceSlotsTest {
    @Test
    void teamSaveAndSecondaryRemovalAreIndependent() {
        var slots = new ServiceSlots(54, new int[0], (1L << 53) | (1L << 10), 1L << 10);
        assertTrue(slots.allows(53, 0));
        assertFalse(slots.allows(53, 1));
        assertTrue(slots.allows(10, 0));
        assertTrue(slots.allows(10, 1));
        assertFalse(slots.allows(10, 2));
        assertFalse(slots.allows(74, 0));
        assertFalse(slots.allows(-11, 0));
        assertFalse(slots.allows(21, 0));
    }

    @Test
    void dungeonUsesPhysicalActionMaskAndLogicalLayout() {
        int[] order = IntStream.range(0, 45).toArray();
        order[21] = 43;
        order[43] = 21;
        var slots = new ServiceSlots(45, order, 1L << 43, 0);
        assertEquals(43, slots.position(21));
        assertTrue(slots.allows(21, 0));
        assertFalse(slots.allows(43, 0));
    }

    @Test
    void remapMustBeAPermutationOfMenuSlots() {
        assertThrows(IllegalArgumentException.class, () -> new ServiceSlots(9, new int[8], 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ServiceSlots(9, new int[9], 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ServiceSlots(9, IntStream.rangeClosed(1, 9).toArray(), 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ServiceSlots(63, new int[0], 0, 0));
    }
}
