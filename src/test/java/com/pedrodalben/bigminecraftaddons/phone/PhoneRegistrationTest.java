package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PhoneRegistrationTest {
    @Test void rejectsInvalidAndDuplicateNamesOrCallbacks() {
        assertThrows(IllegalArgumentException.class, () -> PhoneConfig.registerValue("missing_namespace", player -> "x"));
        assertThrows(IllegalArgumentException.class, () -> PhoneConfig.registerAction("test:missing_callback", null));
        assertThrows(IllegalArgumentException.class, () -> PhoneConfig.registerCondition("test:missing_condition", null));
        PhoneConfig.registerValue("test:registration_value", player -> "ok");
        assertThrows(IllegalArgumentException.class,
                () -> PhoneConfig.registerValue("test:registration_value", player -> "replacement"));
        PhoneConfig.registerAction("test:registration_action", player -> {});
        assertThrows(IllegalArgumentException.class,
                () -> PhoneConfig.registerFormAction("test:registration_action", (player, fields) -> {}));
    }
}
