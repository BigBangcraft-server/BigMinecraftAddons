package com.pedrodalben.bigminecraftaddons.notice;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class InboxStateTest {
    @Test
    void preferencesStayPrivateAndOptOutSuppressesFutureNotices() {
        var mission = InboxState.Category.MISSION;
        var one = notice(1, mission);
        var enabled = InboxState.EMPTY.post(one);
        var silenced = InboxState.EMPTY.set(mission, InboxState.Delivery.OFF);
        assertEquals(1, enabled.items().size());
        assertSame(silenced, silenced.post(one));
        assertEquals(InboxState.Delivery.SILENT, enabled.delivery(mission));
        assertEquals(InboxState.Delivery.OFF, silenced.delivery(mission));
    }

    @Test
    void duplicatesDoNotChangeReadStatusAndIdsAreScopedToCategory() {
        var mission = InboxState.Category.MISSION;
        var reward = InboxState.Category.REWARD;
        var one = notice(1, mission);
        var first = InboxState.EMPTY.post(one).mark(mission, one.id());
        assertTrue(first.items().getFirst().read());
        assertSame(first, first.post(one));
        var second = first.post(notice(1, reward));
        assertSame(second, second.mark(reward, "unknown"));
        assertFalse(second.items().getFirst().read());
        assertTrue(second.items().getLast().read());
    }

    @Test
    void historyIsBoundedAndPersistsReadStateAndDelivery() {
        var category = InboxState.Category.ACHIEVEMENT;
        var state = InboxState.EMPTY.set(category, InboxState.Delivery.ACTION_BAR);
        for (int i = 1; i <= 45; i++) state = state.post(notice(i, category));
        var recent = state.items().getFirst();
        state = state.mark(category, recent.id());
        assertEquals(40, state.items().size());
        assertEquals("case/6", state.items().getLast().id());
        var encoded = InboxState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        assertEquals(state, InboxState.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void noticesRejectBadIdsAndBoundTextWithoutCommandFormatting() {
        var category = InboxState.Category.EVENT;
        assertNull(InboxState.Notice.of(null, category, 1, "Message"));
        assertNull(InboxState.Notice.of("case id", category, 1, "Message"));
        var notice = InboxState.Notice.of("one", category, 1, "\0\n" + "😀".repeat(400));
        assertEquals(200, notice.text().length());
        assertFalse(notice.text().contains("\n"));
        assertNull(InboxState.Notice.of("two", category, 1, "\n"));
    }

    private static InboxState.Notice notice(int id, InboxState.Category category) {
        return InboxState.Notice.of("case/" + id, category, 1, "Message");
    }
}
