package com.pedrodalben.bigminecraftaddons.event;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

record EventRecord(Set<UUID> registrations, List<String> winners, boolean announced) {
    static final EventRecord EMPTY = new EventRecord(Set.of(), List.of(), false);
    static final Codec<EventRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.listOf(0, 512).xmap(Set::copyOf, List::copyOf)
                    .optionalFieldOf("registrations", Set.of()).forGetter(EventRecord::registrations),
            CalendarEvent.caption(16).listOf(0, 16).optionalFieldOf("winners", List.of()).forGetter(EventRecord::winners),
            Codec.BOOL.optionalFieldOf("announced", false).forGetter(EventRecord::announced)
    ).apply(instance, EventRecord::new));

    EventRecord {
        registrations = Set.copyOf(registrations);
        winners = List.copyOf(winners);
    }

    EventRecord toggle(CalendarEvent event, Instant now, UUID player) {
        if (!event.registrationOpen(now)) return this;
        var next = new HashSet<>(registrations);
        if (!next.remove(player)) {
            if (next.size() >= event.registrationLimit()) return this;
            next.add(player);
        }
        return new EventRecord(next, winners, announced);
    }

    EventRecord announce(CalendarEvent event, Instant now, boolean unlocked) {
        if (announced || !unlocked || event.phase(now) != CalendarEvent.Phase.ACTIVE || registrations.isEmpty()) return this;
        return new EventRecord(registrations, winners, true);
    }

    EventRecord winners(CalendarEvent event, Instant now, List<String> names) {
        if (event.phase(now) != CalendarEvent.Phase.ENDED || names.isEmpty() || names.size() > 16
                || names.stream().anyMatch(name -> !name.matches("[a-zA-Z0-9_]{1,16}"))) return this;
        var distinct = names.stream().distinct().toList();
        return winners.equals(distinct) ? this : new EventRecord(registrations, distinct, announced);
    }
}
