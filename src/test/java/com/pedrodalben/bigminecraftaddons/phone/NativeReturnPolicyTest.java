package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class NativeReturnPolicyTest {
    @Test void returnsOnlyAfterTheOriginalContainerClosesWhileAccessRemainsValid() {
        assertEquals(NativeReturnPolicy.Decision.WAIT, NativeReturnPolicy.decide(true, false, false, true, false));
        assertEquals(NativeReturnPolicy.Decision.RETURN, NativeReturnPolicy.decide(true, false, false, false, true));
        assertEquals(NativeReturnPolicy.Decision.CANCEL, NativeReturnPolicy.decide(false, false, false, false, true));
        assertEquals(NativeReturnPolicy.Decision.CANCEL, NativeReturnPolicy.decide(true, true, false, false, true));
        assertEquals(NativeReturnPolicy.Decision.CANCEL, NativeReturnPolicy.decide(true, false, true, false, true));
        assertEquals(NativeReturnPolicy.Decision.CANCEL, NativeReturnPolicy.decide(true, false, false, false, false));
    }
}
