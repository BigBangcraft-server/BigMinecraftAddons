package com.pedrodalben.bigminecraftaddons.phone;

/** A native container can return only to the phone session that opened it. */
final class NativeReturnPolicy {
    enum Decision { WAIT, RETURN, CANCEL }

    private NativeReturnPolicy() {}

    static Decision decide(boolean eligible, boolean expired, boolean newerPhone,
                           boolean originalContainer, boolean inventoryContainer) {
        if (!eligible || expired || newerPhone) return Decision.CANCEL;
        if (originalContainer) return Decision.WAIT;
        return inventoryContainer ? Decision.RETURN : Decision.CANCEL;
    }
}
