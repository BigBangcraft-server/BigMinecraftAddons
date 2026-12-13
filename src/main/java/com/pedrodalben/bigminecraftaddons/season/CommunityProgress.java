package com.pedrodalben.bigminecraftaddons.season;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class CommunityProgress {
    static final int MAX_TOTAL = 10_000_000;
    static final int MAX_PLAYERS = 100_000;
    static final Codec<CommunityProgress> CODEC = Codec.unboundedMap(Codec.STRING, Codec.intRange(1, MAX_TOTAL))
            .comapFlatMap(source -> {
                if (source.size() > MAX_PLAYERS) return DataResult.error(() -> "Too many contributors");
                var counts = new HashMap<UUID, Integer>();
                try {
                    for (var entry : source.entrySet()) counts.put(UUID.fromString(entry.getKey()), entry.getValue());
                } catch (IllegalArgumentException invalid) {
                    return DataResult.error(() -> "Invalid contributor ID");
                }
                return DataResult.success(new CommunityProgress(counts));
            }, progress -> {
                var serialized = new HashMap<String, Integer>();
                progress.counts.forEach((id, count) -> serialized.put(id.toString(), count));
                return serialized;
            });

    private final Map<UUID, Integer> counts;
    private int total;

    CommunityProgress() {
        this(Map.of());
    }

    private CommunityProgress(Map<UUID, Integer> counts) {
        this.counts = new HashMap<>(counts);
        total = (int) Math.min(MAX_TOTAL, counts.values().stream().mapToLong(Integer::longValue).sum());
    }

    int total() {
        return total;
    }

    int count(UUID player) {
        return counts.getOrDefault(player, 0);
    }

    long place(UUID player) {
        int score = count(player);
        if (score == 0) return 0;
        return 1 + counts.values().stream().filter(candidate -> candidate > score).count();
    }

    boolean contribute(UUID player) {
        if (count(player) >= MAX_TOTAL || (!counts.containsKey(player) && counts.size() >= MAX_PLAYERS)) return false;
        counts.merge(player, 1, Integer::sum);
        if (total < MAX_TOTAL) total++;
        return true;
    }

    boolean eligible(UUID player, int goalRequired, int minimumContribution) {
        return total >= goalRequired && count(player) >= minimumContribution;
    }
}
