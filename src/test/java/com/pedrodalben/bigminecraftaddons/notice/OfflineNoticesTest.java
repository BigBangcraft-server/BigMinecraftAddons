package com.pedrodalben.bigminecraftaddons.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class OfflineNoticesTest {
    private static final long NOW = Duration.ofDays(90).toMillis();
    private final UUID ana = UUID.randomUUID();
    private final UUID bia = UUID.randomUUID();

    @Test
    void routesToTheRecipientAndDeliversExactlyOnceAfterReload() {
        var stored = new OfflineNotices();
        stored.queue(ana, notice("treino1", NOW - 10), NOW);
        stored.queue(ana, notice("treino2", NOW - 5), NOW);
        stored.queue(ana, notice("treino2", NOW - 5), NOW);
        stored.queue(bia, notice("outro_ginasio", NOW), NOW);

        var restored = OfflineNotices.load(stored.save(new CompoundTag(), null), null);
        var inbox = restored.deliver(ana, InboxState.EMPTY, NOW);
        assertEquals(List.of("treino2", "treino1"), inbox.items().stream().map(InboxState.Notice::id).toList());
        assertSame(inbox, restored.deliver(ana, inbox, NOW));
        assertEquals("outro_ginasio", restored.deliver(bia, InboxState.EMPTY, NOW).items().getFirst().id());
    }

    @Test
    void discardsExpiredNoticesAndRespectsRecipientsDeliveryPreference() {
        var queue = new OfflineNotices();
        queue.queue(ana, notice("expirado", NOW - Duration.ofDays(31).toMillis()), NOW);
        queue.queue(ana, notice("futuro", NOW + 10), NOW);
        assertSame(InboxState.EMPTY, queue.deliver(ana, InboxState.EMPTY, NOW));
        queue.queue(ana, notice("recente", NOW), NOW);
        var muted = InboxState.EMPTY.set(InboxState.Category.GYM, InboxState.Delivery.OFF);
        assertSame(muted, queue.deliver(ana, muted, NOW));
    }

    private static InboxState.Notice notice(String id, long time) {
        return InboxState.Notice.of(id, InboxState.Category.GYM, time, "Ginásio aprovado");
    }
}
