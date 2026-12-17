package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PhoneRateLimitTest {
    @Test void boundsRequestsPerConnectionAcrossPageChangesAndResetsWithTime() {
        var limit = new PhoneRateLimit<Object>();
        var first = new Object();
        var second = new Object();
        for (int i = 0; i < 12; i++) assertTrue(limit.allow(first, 100));
        assertFalse(limit.allow(first, 100));
        assertTrue(limit.allow(second, 100));
        assertTrue(limit.allow(first, 100 + TimeUnit.SECONDS.toNanos(1)));
        limit.remove(second);
        for (int i = 0; i < 12; i++) assertTrue(limit.allow(second, 200));
        assertFalse(limit.allow(second, 200));
    }
}
