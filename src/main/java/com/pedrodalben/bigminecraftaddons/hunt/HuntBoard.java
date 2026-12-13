package com.pedrodalben.bigminecraftaddons.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

record HuntBoard(long week, List<Entry> entries) {
    static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    static final int SLOTS = WeeklyHunt.Difficulty.values().length;
    static final HuntBoard EMPTY = new HuntBoard(Long.MIN_VALUE, List.of());
    static final Codec<HuntBoard> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("week").forGetter(HuntBoard::week),
            Entry.CODEC.listOf(0, SLOTS).fieldOf("entries").forGetter(HuntBoard::entries)
    ).apply(instance, HuntBoard::new));

    HuntBoard {
        entries = List.copyOf(entries);
    }

    record Entry(WeeklyHunt hunt, int count, Set<ResourceLocation> species, boolean claimed, int coinAttempt) {
        static final int MAX_ATTEMPTS = 64;

        Entry(WeeklyHunt hunt, int count, Set<ResourceLocation> species, boolean claimed) {
            this(hunt, count, species, claimed, 0);
        }

        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                WeeklyHunt.CODEC.fieldOf("hunt").forGetter(Entry::hunt),
                Codec.intRange(0, 1000).optionalFieldOf("count", 0).forGetter(Entry::count),
                ResourceLocation.CODEC.listOf(0, 1000).xmap(Set::copyOf, List::copyOf)
                        .optionalFieldOf("species", Set.of()).forGetter(Entry::species),
                Codec.BOOL.optionalFieldOf("claimed", false).forGetter(Entry::claimed),
                Codec.intRange(0, MAX_ATTEMPTS).optionalFieldOf("coin_attempt", 0).forGetter(Entry::coinAttempt)
        ).apply(instance, Entry::new));

        Entry {
            species = Set.copyOf(species);
        }

        Entry observe(WeeklyHunt.Event event) {
            if (claimed || count >= hunt.goal() || !hunt.objective().matches(event)) return this;
            var distinct = species;
            if (hunt.objective().distinct()) {
                if (event.species() == null || distinct.contains(event.species())) return this;
                distinct = new HashSet<>(distinct);
                distinct.add(event.species());
            }
            return new Entry(hunt, count + 1, distinct, false, coinAttempt);
        }

        boolean ready() {
            return !claimed && count >= hunt.goal();
        }
    }

    static long weekOf(Instant now) {
        return now.atZone(ZONE).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay();
    }

    static Instant resetsAt(long week) {
        return LocalDate.ofEpochDay(week).plusWeeks(1).atStartOfDay(ZONE).toInstant();
    }

    HuntBoard observe(WeeklyHunt.Event event) {
        var next = new ArrayList<>(entries);
        boolean changed = false;
        for (int i = 0; i < next.size(); i++) {
            var previous = next.get(i);
            var updated = previous.observe(event);
            if (updated != previous) {
                next.set(i, updated);
                changed = true;
            }
        }
        return changed ? new HuntBoard(week, next) : this;
    }

    Entry pending(long requestedWeek, long currentWeek, String mission) {
        if (week != requestedWeek || week != currentWeek) return null;
        return entries.stream().filter(entry -> entry.ready() && entry.hunt().id().equals(mission)).findFirst().orElse(null);
    }

    HuntBoard confirmCoins(long requestedWeek, String mission, int attempt, HuntEconomy.Result receipt) {
        return switch (receipt) {
            case UNKNOWN -> this;
            case CREDITED -> claim(requestedWeek, week, mission, reward -> {
                var pending = pending(requestedWeek, week, mission);
                return reward.coins() > 0 && pending != null && pending.coinAttempt() == attempt;
            });
            case REJECTED -> coinRetry(requestedWeek, mission, attempt);
        };
    }

    private HuntBoard coinRetry(long requestedWeek, String mission, int attempt) {
        if (week != requestedWeek || attempt >= Entry.MAX_ATTEMPTS) return this;
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if (entry.ready() && entry.hunt().id().equals(mission) && entry.hunt().reward().coins() > 0
                    && entry.coinAttempt() == attempt) {
                var updated = new ArrayList<>(entries);
                updated.set(i, new Entry(entry.hunt(), entry.count(), entry.species(), false, attempt + 1));
                return new HuntBoard(week, updated);
            }
        }
        return this;
    }

    /** Validate the displayed rotation and award once on the server thread. */
    HuntBoard claim(long requestedWeek, long currentWeek, String mission,
                    java.util.function.Predicate<WeeklyHunt.Reward> deliver) {
        if (week != requestedWeek || week != currentWeek) return this;
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if (entry.hunt().id().equals(mission) && entry.ready() && deliver.test(entry.hunt().reward())) {
                var updated = new ArrayList<>(entries);
                updated.set(i, new Entry(entry.hunt(), entry.count(), entry.species(), true, entry.coinAttempt()));
                return new HuntBoard(week, updated);
            }
        }
        return this;
    }
}
