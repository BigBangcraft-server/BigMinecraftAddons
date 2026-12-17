package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PhoneSessionTest {
    @Test void acceptsOnlyCurrentAuthorizedActionsOncePerSequence() {
        var allowed = new AtomicBoolean(true);
        var count = new AtomicInteger();
        var session = new PhoneSession(3, Map.of("history", count::incrementAndGet), allowed::get);
        assertFalse(session.invoke("another-session", 3, 1, "history"));
        assertFalse(session.invoke(session.id, 2, 1, "history"));
        assertFalse(session.invoke(session.id, 3, 1, "unknown"));
        assertTrue(session.invoke(session.id, 3, 1, "history"));
        assertFalse(session.invoke(session.id, 3, 1, "history"));
        assertFalse(session.invoke(session.id, 3, 2, "history"));
        assertTrue(session.invoke(session.id, 4, 2, "history"));
        allowed.set(false);
        assertFalse(session.invoke(session.id, 5, 3, "history"));
        assertEquals(2, count.get());
    }

    @Test void preventsReentrantActions() {
        var count = new AtomicInteger();
        PhoneSession[] session = new PhoneSession[1];
        session[0] = new PhoneSession(1, Map.of("click", () -> {
            count.incrementAndGet();
            assertFalse(session[0].invoke(session[0].id, session[0].revision, 2, "click"));
        }), () -> true);
        assertTrue(session[0].invoke(session[0].id, 1, 1, "click"));
        assertEquals(1, count.get());
    }

    @Test void forwardsOnlyTheValidatedFormDataToTheChosenAction() {
        var result = new java.util.concurrent.atomic.AtomicReference<Map<String, String>>();
        var session = new PhoneSession(1, Map.of(), Map.of("submit", result::set), () -> true, null, "{}");
        assertTrue(session.invoke(session.id, 1, 1, "submit", Map.of("amount", "10")));
        assertEquals(Map.of("amount", "10"), result.get());
        assertFalse(session.invoke(session.id, 1, 1, "submit", Map.of("amount", "100")));
    }

    @Test void consumesARevisionEvenWhenTheCallbackFailsAfterStarting() {
        var count = new AtomicInteger();
        var session = new PhoneSession(1, Map.of("confirm", () -> {
            count.incrementAndGet();
            throw new IllegalStateException("failure after beginning");
        }), () -> true);
        assertThrows(IllegalStateException.class, () -> session.invoke(session.id, 1, 1, "confirm"));
        assertFalse(session.invoke(session.id, 1, 2, "confirm"));
        assertEquals(1, count.get());
    }

    @Test void operationIdentityChangesOnAnActionButNotADataRefresh() {
        var session = new PhoneSession(1, Map.of("read", () -> {}), () -> true);
        String before = session.operationToken();
        session.revision++;
        assertEquals(before, session.operationToken());
        assertTrue(session.invoke(session.id, 2, 1, "read"));
        assertNotEquals(before, session.operationToken());
    }

    @Test void missingOptionalClassesDoNotLeaveAnActionRunning() {
        var calls = new AtomicInteger();
        var session = new PhoneSession(1, Map.of("optional", () -> {
            calls.incrementAndGet();
            throw new NoClassDefFoundError("optional integration");
        }), () -> true);
        assertThrows(NoClassDefFoundError.class, () -> session.invoke(session.id, 1, 1, "optional"));
        assertFalse(session.invoke(session.id, 1, 2, "optional"));
        assertThrows(NoClassDefFoundError.class, () -> session.invoke(session.id, 2, 2, "optional"));
        assertEquals(2, calls.get());
    }
}
