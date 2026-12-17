package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class PhoneOpenPolicyTest {
    @Test void acceptsOnlyTheLoadingRequestOrThePageThatStartedNavigation() {
        assertTrue(PhoneOpenPolicy.accepts(7, 7, "", null, false));
        assertFalse(PhoneOpenPolicy.accepts(7, 8, "", null, false));
        assertTrue(PhoneOpenPolicy.accepts(0, 0, "old-session", "old-session", false));
        assertFalse(PhoneOpenPolicy.accepts(0, 0, "old-session", "new-session", false));
        assertFalse(PhoneOpenPolicy.accepts(0, 0, "old-session", null, true));
        assertFalse(PhoneOpenPolicy.accepts(0, 0, "old-session", null, false));
    }

    @Test void unsolicitedOpeningNeverReplacesAnExistingScreen() {
        assertTrue(PhoneOpenPolicy.accepts(0, 0, "", null, false));
        assertFalse(PhoneOpenPolicy.accepts(0, 0, "", null, true));
        assertFalse(PhoneOpenPolicy.accepts(0, 0, "", "other", false));
        assertFalse(PhoneOpenPolicy.accepts(0, 12, "", null, false));
        assertFalse(PhoneOpenPolicy.accepts(-1, 0, "", null, false));
    }
}
