package com.pedrodalben.bigminecraftaddons.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

record MissionState(Map<String, MissionState.Progress> fixed, Optional<MissionState.DailyBoard> daily) {
    static final MissionState EMPTY = new MissionState(Map.of(), Optional.empty());
    static final Codec<MissionState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Progress.MAP_CODEC.optionalFieldOf("fixed", Map.of()).forGetter(MissionState::fixed),
            DailyBoard.CODEC.optionalFieldOf("daily").forGetter(MissionState::daily)
    ).apply(instance, MissionState::new));

    MissionState withDaily(DailyBoard board) {
        return new MissionState(fixed, Optional.of(board));
    }

    Progress progress(String id, boolean isDaily) {
        var values = isDaily ? daily.orElseThrow().progress : fixed;
        return values.getOrDefault(id, Progress.EMPTY);
    }

    MissionState claim(String id, boolean isDaily) {
        Progress old = progress(id, isDaily);
        Progress claimed = new Progress(old.count, true);
        if (isDaily) {
            DailyBoard oldBoard = daily.orElseThrow();
            return withDaily(new DailyBoard(oldBoard.day, oldBoard.missions, updated(oldBoard.progress, id, claimed), oldBoard.raidKeys));
        }
        return new MissionState(updated(fixed, id, claimed), daily);
    }

    MissionState advance(List<MissionDefinition> candidates, Predicate<MissionDefinition> matches) {
        DailyBoard board = daily.orElseThrow();
        var fixedProgress = advance(fixed, candidates, matches);
        var dailyProgress = advance(board.progress, board.missions, matches);
        if (fixedProgress == fixed && dailyProgress == board.progress) {
            return this;
        }
        return new MissionState(fixedProgress, Optional.of(new DailyBoard(board.day, board.missions, dailyProgress, board.raidKeys)));
    }

    private static Map<String, Progress> advance(Map<String, Progress> existing, List<MissionDefinition> candidates,
                                                  Predicate<MissionDefinition> matches) {
        Map<String, Progress> changed = null;
        for (MissionDefinition mission : candidates) {
            Progress progress = existing.getOrDefault(mission.id(), Progress.EMPTY);
            if (!progress.claimed && progress.count < mission.objective().count() && matches.test(mission)) {
                if (changed == null) {
                    changed = new HashMap<>(existing);
                }
                changed.put(mission.id(), new Progress(progress.count + 1, false));
            }
        }
        return changed == null ? existing : Map.copyOf(changed);
    }

    private static Map<String, Progress> updated(Map<String, Progress> values, String id, Progress progress) {
        var updated = new HashMap<>(values);
        updated.put(id, progress);
        return Map.copyOf(updated);
    }

    record Progress(int count, boolean claimed) {
        static final Progress EMPTY = new Progress(0, false);
        static final Codec<Progress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 100_000).fieldOf("count").forGetter(Progress::count),
                Codec.BOOL.optionalFieldOf("claimed", false).forGetter(Progress::claimed)
        ).apply(instance, Progress::new));
        static final Codec<Map<String, Progress>> MAP_CODEC = Codec.unboundedMap(MissionDefinition.ID, CODEC);
    }

    record DailyBoard(long day, List<MissionDefinition> missions, Map<String, Progress> progress, List<Integer> raidKeys) {
        DailyBoard(long day, List<MissionDefinition> missions, Map<String, Progress> progress) {
            this(day, missions, progress, List.of());
        }

        int completed() {
            return (int) missions.stream().filter(m -> progress.getOrDefault(m.id(), Progress.EMPTY).count()
                    >= m.objective().count()).count();
        }

        int earned(int limit) {
            int done = completed();
            return Math.min(limit, done == missions.size() ? 2 : done > 0 ? 1 : 0);
        }

        DailyBoard redeem(int limit, long expectedDay, int ordinal, int tier, int maxTier) {
            if (expectedDay != day || ordinal != raidKeys.size() || ordinal >= earned(limit)
                    || tier < 1 || tier > maxTier || tier > DailyRaidKeys.MAX_TIER) return this;
            var receipts = new java.util.ArrayList<>(raidKeys);
            receipts.add(tier);
            return new DailyBoard(day, missions, progress, List.copyOf(receipts));
        }

        static final Codec<DailyBoard> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("day").forGetter(DailyBoard::day),
                MissionDefinition.CODEC.listOf(MissionConfig.DAILY_COUNT, MissionConfig.DAILY_COUNT)
                        .fieldOf("missions").forGetter(DailyBoard::missions),
                Progress.MAP_CODEC.optionalFieldOf("progress", Map.of()).forGetter(DailyBoard::progress),
                Codec.intRange(1, 7).listOf(0, 2).optionalFieldOf("raid_keys", List.of()).forGetter(DailyBoard::raidKeys)
        ).apply(instance, DailyBoard::new));
    }
}
