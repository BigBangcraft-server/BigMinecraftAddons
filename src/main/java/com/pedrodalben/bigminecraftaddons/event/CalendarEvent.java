package com.pedrodalben.bigminecraftaddons.event;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

record CalendarEvent(String id, String name, String description, Instant start, Instant end,
                     Optional<Instant> registrationOpens, int capacity, Optional<Destination> destination,
                     Optional<String> communityGoal) {
    private static final Duration MAX_DURATION = Duration.ofDays(30);
    private static final Codec<Instant> DATE = Codec.STRING.comapFlatMap(value -> {
        try {
            var date = OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            if (date.getYear() < 2000 || date.getYear() > 2100) return DataResult.error(() -> "Unsupported event year");
            return DataResult.success(date.toInstant());
        } catch (DateTimeException failure) {
            return DataResult.error(() -> "Expected an ISO 8601 date with UTC offset");
        }
    }, Instant::toString);

    static final Codec<CalendarEvent> CODEC = RecordCodecBuilder.<CalendarEvent>create(instance -> instance.group(
            Codec.STRING.validate(id -> id.matches("[a-z0-9_-]{1,40}") ? DataResult.success(id)
                    : DataResult.error(() -> "Invalid calendar ID")).fieldOf("id").forGetter(CalendarEvent::id),
            caption(60).fieldOf("name").forGetter(CalendarEvent::name),
            caption(240).optionalFieldOf("description", "").forGetter(CalendarEvent::description),
            DATE.fieldOf("starts_at").forGetter(CalendarEvent::start),
            DATE.fieldOf("ends_at").forGetter(CalendarEvent::end),
            DATE.optionalFieldOf("registration_opens").forGetter(CalendarEvent::registrationOpens),
            Codec.intRange(0, 512).optionalFieldOf("capacity", 0).forGetter(CalendarEvent::capacity),
            Destination.CODEC.optionalFieldOf("destination").forGetter(CalendarEvent::destination),
            Codec.STRING.validate(id -> id.matches("[a-z0-9_-]{1,40}") ? DataResult.success(id)
                    : DataResult.error(() -> "Invalid required community goal"))
                    .optionalFieldOf("requires_community_goal").forGetter(CalendarEvent::communityGoal)
    ).apply(instance, CalendarEvent::new)).validate(event -> {
        if (!event.end.isAfter(event.start) || Duration.between(event.start, event.end).compareTo(MAX_DURATION) > 0) {
            return DataResult.error(() -> "Invalid date range for " + event.id);
        }
        if (event.registrationOpens.map(opens -> !opens.isBefore(event.start)).orElse(false)
                || event.capacity == 0 && event.registrationOpens.isPresent()) {
            return DataResult.error(() -> "Invalid sign-up window for " + event.id);
        }
        return DataResult.success(event);
    });

    static Codec<String> caption(int max) {
        return Codec.STRING.validate(value -> value.length() <= max && value.chars().noneMatch(Character::isISOControl)
                ? DataResult.success(value) : DataResult.error(() -> "Invalid calendar text"));
    }

    record Destination(ResourceLocation dimension, int x, int y, int z) {
        private static final Codec<Destination> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(Destination::dimension),
                Codec.intRange(-29_999_999, 29_999_999).fieldOf("x").forGetter(Destination::x),
                Codec.intRange(-2048, 2048).fieldOf("y").forGetter(Destination::y),
                Codec.intRange(-29_999_999, 29_999_999).fieldOf("z").forGetter(Destination::z)
        ).apply(instance, Destination::new));
    }

    enum Phase { UPCOMING, ACTIVE, ENDED }

    Phase phase(Instant now) {
        if (now.isBefore(start)) return Phase.UPCOMING;
        if (now.isBefore(end)) return Phase.ACTIVE;
        return Phase.ENDED;
    }

    boolean registrationOpen(Instant now) {
        return now.isBefore(start)
                && registrationOpens.map(opens -> !now.isBefore(opens)).orElse(true);
    }

    int registrationLimit() {
        return capacity == 0 ? 512 : capacity;
    }

    boolean overlaps(Instant from, Instant until) {
        return start.isBefore(until) && end.isAfter(from);
    }

    boolean admitsTravel(Instant now, boolean registered) {
        return destination.isPresent() && phase(now) == Phase.ACTIVE && (capacity == 0 || registered);
    }

    String occurrence() {
        return id + "/" + start.toEpochMilli();
    }
}
