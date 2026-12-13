package com.pedrodalben.bigminecraftaddons.menu;

/** A logical slot in a layout can refer to a different physical slot in the server menu. */
record ServiceSlots(int size, int[] positions, long primary, long secondary) {
    ServiceSlots {
        if (size < 9 || size > 54 || size % 9 != 0 || (positions.length != 0 && positions.length != size)) {
            throw new IllegalArgumentException("Wrong service menu size");
        }
        long seen = 0;
        for (int slot : positions) {
            if (slot < 0 || slot >= size || (seen & (1L << slot)) != 0) {
                throw new IllegalArgumentException("Invalid service slot " + slot);
            }
            seen |= 1L << slot;
        }
    }

    int position(int logical) {
        return positions.length == 0 ? logical : positions[logical];
    }

    boolean allows(int logical, int button) {
        return logical >= 0 && logical < size && (button == 0 || button == 1)
                && ((button == 0 ? primary : secondary) & (1L << position(logical))) != 0;
    }
}
