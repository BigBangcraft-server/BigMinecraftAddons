package com.pedrodalben.bigminecraftaddons.mission;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

record MissionCycle(long day, Instant startsAt, Instant resetsAt) {
    static MissionCycle at(Instant now, ZoneId zone, LocalTime resetTime) {
        LocalDate date = now.atZone(zone).toLocalDate();
        Instant boundary = boundary(date, zone, resetTime);
        if (now.isBefore(boundary)) {
            date = date.minusDays(1);
            boundary = boundary(date, zone, resetTime);
        }
        return new MissionCycle(date.toEpochDay(), boundary, boundary(date.plusDays(1), zone, resetTime));
    }

    static Instant resetAfter(long day, ZoneId zone, LocalTime time) {
        return boundary(LocalDate.ofEpochDay(day).plusDays(1), zone, time);
    }

    private static Instant boundary(LocalDate date, ZoneId zone, LocalTime time) {
        return date.atTime(time).atZone(zone).toInstant();
    }

    boolean contains(Instant instant) {
        return !instant.isBefore(startsAt) && instant.isBefore(resetsAt);
    }
}
