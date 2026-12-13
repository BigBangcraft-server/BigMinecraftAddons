package com.pedrodalben.bigminecraftaddons.season;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

record PlayerSeasonState(Map<String, Progress> passes, Map<String, Progress> goals, Set<String> cosmetics,
                         Optional<String> frame, Optional<String> backdrop) {
    private static final int MAX_HISTORY = 96;
    static final PlayerSeasonState EMPTY = new PlayerSeasonState(Map.of(), Map.of(), Set.of(), Optional.empty(), Optional.empty());
    static final Codec<PlayerSeasonState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Progress.CODEC).optionalFieldOf("passes", Map.of())
                    .forGetter(PlayerSeasonState::passes),
            Codec.unboundedMap(Codec.STRING, Progress.CODEC).optionalFieldOf("claims", Map.of())
                    .forGetter(PlayerSeasonState::goals),
            Codec.STRING.listOf(0, MAX_HISTORY).xmap(Set::copyOf, List::copyOf)
                    .optionalFieldOf("cosmetics", Set.of()).forGetter(PlayerSeasonState::cosmetics),
            Codec.STRING.optionalFieldOf("frame").forGetter(PlayerSeasonState::frame),
            Codec.STRING.optionalFieldOf("backdrop").forGetter(PlayerSeasonState::backdrop)
    ).apply(instance, PlayerSeasonState::new));

    PlayerSeasonState {
        passes = Map.copyOf(passes);
        goals = Map.copyOf(goals);
        cosmetics = Set.copyOf(cosmetics);
    }

    record Progress(int xp, long claimed, long viewed, long cosmeticClaims, long cosmeticViewed) {
        private static final long LEVELS_MASK = (1L << 50) - 1;
        private static final Codec<Long> MASK = Codec.LONG.validate(value -> value >= 0 && value <= LEVELS_MASK
                ? DataResult.success(value) : DataResult.error(() -> "Invalid season level mask"));

        Progress(int xp, long claimed) {
            this(xp, claimed, 0, 0, 0);
        }
        static final Progress EMPTY = new Progress(0, 0);
        private static final Codec<Progress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 10_000_000).fieldOf("xp").forGetter(Progress::xp),
                MASK.fieldOf("claimed").forGetter(Progress::claimed),
                MASK.optionalFieldOf("viewed", 0L).forGetter(Progress::viewed),
                MASK.optionalFieldOf("cosmetic_claims", 0L).forGetter(Progress::cosmeticClaims),
                MASK.optionalFieldOf("cosmetic_viewed", 0L).forGetter(Progress::cosmeticViewed)
        ).apply(instance, Progress::new));

        Progress withXp(int value) {
            return new Progress(value, claimed, viewed, cosmeticClaims, cosmeticViewed);
        }

        long unseen(int first, int end, int unlocked, boolean bonus) {
            if (first < 0 || end < first || end > 50 || unlocked <= first) return 0;
            long through = (1L << Math.min(end, unlocked)) - 1;
            long before = (1L << first) - 1;
            return through & ~before & ~(bonus ? cosmeticViewed : viewed) & ~(bonus ? cosmeticClaims : claimed);
        }

        Progress view(long mask, boolean bonus) {
            long next = (bonus ? cosmeticViewed : viewed) | (mask & LEVELS_MASK);
            return bonus ? new Progress(xp, claimed, viewed, cosmeticClaims, next)
                    : new Progress(xp, claimed, next, cosmeticClaims, cosmeticViewed);
        }

        boolean claimed(int index) {
            return claimed(index, false);
        }

        boolean claimed(int index, boolean bonus) {
            long mask = bonus ? cosmeticClaims : claimed;
            return index >= 0 && index < 50 && (mask & 1L << index) != 0;
        }

        Progress recordClaim(int index, boolean bonus) {
            if (index < 0 || index >= 50 || claimed(index, bonus)) return this;
            long bit = 1L << index;
            return bonus ? new Progress(xp, claimed, viewed, cosmeticClaims | bit, cosmeticViewed)
                    : new Progress(xp, claimed | bit, viewed, cosmeticClaims, cosmeticViewed);
        }
    }

    PlayerSeasonState equip(String cosmetic, boolean border) {
        if (!cosmetics.contains(cosmetic)) return this;
        var previous = border ? frame : backdrop;
        var selected = previous.filter(cosmetic::equals).isPresent() ? Optional.<String>empty() : Optional.of(cosmetic);
        return new PlayerSeasonState(passes, goals, cosmetics, border ? selected : frame, border ? backdrop : selected);
    }

    Progress at(String id, boolean community) {
        return (community ? goals : passes).getOrDefault(id, Progress.EMPTY);
    }

    PlayerSeasonState prepareClaim(String id, boolean community, SeasonPlan.Window window, java.time.Instant now,
                                   int index, SeasonPlan.Stage stage, boolean eligible) {
        return prepareClaim(id, community, false, window, now, index, stage, eligible);
    }

    PlayerSeasonState prepareClaim(String id, boolean community, boolean bonus, SeasonPlan.Window window,
                                   java.time.Instant now, int index, SeasonPlan.Stage stage, boolean eligible) {
        var current = at(id, community);
        if (!eligible || !window.claiming(now) || !community && current.xp() < stage.required()
                || bonus && (community || stage.cosmetic().isEmpty())) return this;
        var next = current.recordClaim(index, bonus);
        if (next == current) return this;
        return update(id, community, next, stage.cosmetic().orElse(null));
    }

    PlayerSeasonState grant(String cosmetic) {
        if (cosmetics.contains(cosmetic) || cosmetics.size() >= MAX_HISTORY) return this;
        var prizes = new LinkedHashSet<>(cosmetics);
        prizes.add(cosmetic);
        return new PlayerSeasonState(passes, goals, prizes, frame, backdrop);
    }

    PlayerSeasonState update(String id, boolean community, Progress progress, String cosmetic) {
        var map = new HashMap<>(community ? goals : passes);
        if (map.size() >= MAX_HISTORY && !map.containsKey(id)) return this;
        var prizes = cosmetics;
        if (cosmetic != null && !cosmetics.contains(cosmetic)) {
            if (cosmetics.size() >= MAX_HISTORY) return this;
            prizes = new LinkedHashSet<>(cosmetics);
            prizes.add(cosmetic);
        }
        map.put(id, progress);
        return community ? new PlayerSeasonState(passes, map, prizes, frame, backdrop)
                : new PlayerSeasonState(map, goals, prizes, frame, backdrop);
    }
}
