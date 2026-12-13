package com.pedrodalben.bigminecraftaddons.event;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CalendarTest {
    private static final String EXAMPLE = """
            {"id":"copa","name":"Copa do Farol","starts_at":"2026-12-13T21:00:00-03:00",
            "ends_at":"2026-12-13T23:00:00-03:00","registration_opens":"2026-12-13T20:00:00-03:00",
            "capacity":1,"destination":{"dimension":"minecraft:overworld","x":12,"y":65,"z":8}}
            """;
    private static final Instant START = Instant.parse("2026-12-14T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-14T02:00:00Z");

    @Test
    void weeklyCalendarUsesOverlapAndFollowingDoesNotGatePublicTravel() {
        var open = decode(EXAMPLE.replace("\"registration_opens\":\"2026-12-13T20:00:00-03:00\",", "")
                .replace("\"capacity\":1", "\"capacity\":0"));
        assertTrue(open.overlaps(START.minusSeconds(2), START.plusSeconds(2)));
        assertFalse(open.overlaps(START.minusSeconds(2), START));
        assertFalse(open.overlaps(END, END.plusSeconds(2)));
        var person = UUID.randomUUID();
        var followed = EventRecord.EMPTY.toggle(open, START.minusSeconds(1), person);
        assertTrue(followed.registrations().contains(person));
        assertTrue(open.admitsTravel(START, false));
        assertSame(followed, followed.toggle(open, START, person));
    }

    @Test
    void startNotificationWaitsForCommunityGateAndIsRemembered() {
        var event = decode(EXAMPLE);
        var booked = EventRecord.EMPTY.toggle(event, START.minusSeconds(60), UUID.randomUUID());
        assertSame(booked, booked.announce(event, START.minusSeconds(1), true));
        assertSame(booked, booked.announce(event, START, false));
        assertSame(booked, booked.announce(event, END, true));
        assertSame(EventRecord.EMPTY, EventRecord.EMPTY.announce(event, START, true));

        var announced = booked.announce(event, START.plusSeconds(30), true);
        assertTrue(announced.announced());
        var data = EventRecord.CODEC.encodeStart(JsonOps.INSTANCE, announced).getOrThrow();
        var restored = EventRecord.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertSame(restored, restored.announce(event, START.plusSeconds(60), true));
    }

    @Test
    void phaseAndTravelRequireTheServerTimeAndValidRegistration() {
        var event = decode(EXAMPLE);
        assertEquals(START, event.start());
        assertEquals(CalendarEvent.Phase.UPCOMING, event.phase(START.minusMillis(1)));
        assertEquals(CalendarEvent.Phase.ACTIVE, event.phase(START));
        assertEquals(CalendarEvent.Phase.ENDED, event.phase(END));
        assertFalse(event.admitsTravel(START.minusMillis(1), true));
        assertFalse(event.admitsTravel(START, false));
        assertTrue(event.admitsTravel(START, true));
        assertFalse(event.admitsTravel(END, true));
    }

    @Test
    void aFullEventRejectsAnotherPlayerAndCancellationUpdatesTheCapacity() {
        var event = decode(EXAMPLE);
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        var registration = START.minusSeconds(60);
        var empty = EventRecord.EMPTY;
        assertSame(empty, empty.toggle(event, START.minusSeconds(3601), first));
        var booked = empty.toggle(event, registration, first);
        assertTrue(booked.registrations().contains(first));
        assertSame(booked, booked.toggle(event, registration, second));
        assertSame(booked, booked.toggle(event, START, first));
        assertTrue(booked.toggle(event, registration, first).toggle(event, registration, second)
                .registrations().contains(second));
    }

    @Test
    void winnersRequireAFinishedEventAndSafeMinecraftNames() {
        var event = decode(EXAMPLE);
        assertSame(EventRecord.EMPTY, EventRecord.EMPTY.winners(event, START, List.of("Dev")));
        assertSame(EventRecord.EMPTY, EventRecord.EMPTY.winners(event, END, List.of("@a")));
        var finalResult = EventRecord.EMPTY.winners(event, END, List.of("Dev", "Other", "Dev"));
        assertEquals(List.of("Dev", "Other"), finalResult.winners());
        var recorded = EventRecord.CODEC.encodeStart(JsonOps.INSTANCE, finalResult).getOrThrow();
        assertEquals(finalResult, EventRecord.CODEC.parse(JsonOps.INSTANCE, recorded).getOrThrow());
    }

    @Test
    void malformedSchedulesAndOutOfBoundsDestinationsFailValidation() {
        for (String invalid : List.of(EXAMPLE.replace("23:00:00", "20:00:00"),
                EXAMPLE.replace("20:00:00", "23:00:00"),
                EXAMPLE.replace("-03:00", ""),
                EXAMPLE.replace("\"capacity\":1", "\"capacity\":513"),
                EXAMPLE.replace("\"x\":12", "\"x\":90000000"))) {
            assertThrows(IllegalArgumentException.class, () -> decode(invalid));
        }
    }

    private static CalendarEvent decode(String json) {
        return CalendarEvent.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow(IllegalArgumentException::new);
    }
}
