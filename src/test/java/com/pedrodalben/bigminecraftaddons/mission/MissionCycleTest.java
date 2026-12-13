package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class MissionCycleTest {
    @Test
    void resetsAtConfiguredLocalTimeOnTheBoundary() {
        var zone = ZoneId.of("America/Sao_Paulo");
        var reset = LocalTime.of(6, 0);
        var boundary = Instant.parse("2026-12-12T09:00:00Z");
        var previous = MissionCycle.at(boundary.minusMillis(1), zone, reset);
        var next = MissionCycle.at(boundary, zone, reset);

        assertEquals(LocalDate.of(2026, 12, 11).toEpochDay(), previous.day());
        assertEquals(boundary, previous.resetsAt());
        assertFalse(previous.contains(boundary));
        assertTrue(next.contains(boundary));
        assertEquals(previous.day() + 1, next.day());
        assertEquals(next.resetsAt(), MissionCycle.resetAfter(next.day(), zone, reset));
    }

    @Test
    void followsLocalCalendarInsteadOfAssumingEachDayLasts24Hours() {
        var zone = ZoneId.of("America/New_York");
        var spring = MissionCycle.at(Instant.parse("2026-03-08T12:00:00Z"), zone, LocalTime.MIDNIGHT);
        var autumn = MissionCycle.at(Instant.parse("2026-11-01T12:00:00Z"), zone, LocalTime.MIDNIGHT);

        assertEquals(Duration.ofHours(23), Duration.between(spring.startsAt(), spring.resetsAt()));
        assertEquals(Duration.ofHours(25), Duration.between(autumn.startsAt(), autumn.resetsAt()));
    }

    @Test
    void missingClockHourResolvesToNextValidLocalTime() {
        var zone = ZoneId.of("America/New_York");
        var time = LocalTime.of(2, 30);
        var cycle = MissionCycle.at(Instant.parse("2026-03-08T07:30:00Z"), zone, time);

        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), cycle.startsAt());
        assertEquals(Instant.parse("2026-03-09T06:30:00Z"), cycle.resetsAt());
    }
}
