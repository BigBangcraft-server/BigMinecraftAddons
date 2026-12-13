package com.pedrodalben.bigminecraftaddons.mission;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

final class MissionCatalog {
    final MissionConfig config;
    final Map<String, MissionDefinition> fixedById;
    private final Map<MissionDefinition.Kind, List<MissionDefinition>> byKind;
    private final List<MissionDefinition> dailyCaptures;
    private final List<MissionDefinition> dailyVictories;

    MissionCatalog(MissionConfig config) {
        this.config = config;
        fixedById = config.fixed().stream().collect(Collectors.toUnmodifiableMap(MissionDefinition::id, Function.identity()));
        byKind = config.fixed().stream().collect(Collectors.groupingBy(mission -> mission.objective().type()));
        dailyCaptures = withKind(config.daily(), MissionDefinition.Kind.CAPTURE);
        dailyVictories = withKind(config.daily(), MissionDefinition.Kind.BATTLE_WIN);
    }

    List<MissionDefinition> fixedFor(MissionDefinition.Kind kind) {
        return byKind.getOrDefault(kind, List.of());
    }

    boolean complete(MissionState state, String id) {
        var mission = fixedById.get(id);
        if (mission == null) return false;
        var progress = state.progress(id, false);
        return progress.claimed() || progress.count() >= mission.objective().count();
    }

    boolean unlocked(MissionState state, MissionDefinition mission) {
        return mission.requires().isEmpty() || mission.requires().stream()
                .filter(id -> complete(state, id)).count() >= mission.threshold();
    }

    String lockReason(MissionState state, MissionDefinition mission) {
        if (unlocked(state, mission) || complete(state, mission.id())) return "";
        var pending = mission.requires().stream().filter(id -> !complete(state, id)).toList();
        int left = mission.threshold() - (mission.requires().size() - pending.size());
        return (left == pending.size() ? "Antes, conclua " : "Faltam " + left + " entre ")
                + pending.stream().map(id -> fixedById.get(id).title()).collect(Collectors.joining(" • "));
    }

    MissionState advance(MissionState state, MissionDefinition.Kind kind,
                         java.util.function.Predicate<MissionDefinition> matches) {
        MissionState updated = state.advance(fixedFor(kind), mission -> mission.objective().type() == kind
                && unlocked(state, mission) && matches.test(mission));
        for (var step : fixedFor(MissionDefinition.Kind.MILESTONE)) {
            if (!complete(updated, step.id()) && unlocked(updated, step)) {
                updated = updated.advance(List.of(step), candidate -> candidate == step);
            }
        }
        return updated;
    }

    MissionState.DailyBoard assign(UUID player, long day) {
        long seed = player.getMostSignificantBits() ^ Long.rotateLeft(player.getLeastSignificantBits(), 17)
                ^ day * 0x9E3779B97F4A7C15L;
        var random = new SplittableRandom(seed);
        MissionDefinition capture = dailyCaptures.get(random.nextInt(dailyCaptures.size()));
        MissionDefinition victory = dailyVictories.get(random.nextInt(dailyVictories.size()));
        var different = config.daily().stream().filter(mission ->
                mission.objective().type() != MissionDefinition.Kind.CAPTURE
                        && mission.objective().type() != MissionDefinition.Kind.BATTLE_WIN).toList();
        var pool = different.isEmpty() ? config.daily().stream()
                .filter(mission -> mission != capture && mission != victory).toList() : different;
        MissionDefinition third = pool.get(random.nextInt(pool.size()));
        return new MissionState.DailyBoard(day, List.of(capture, victory, third), Map.of());
    }

    private static List<MissionDefinition> withKind(List<MissionDefinition> missions, MissionDefinition.Kind kind) {
        return missions.stream().filter(mission -> mission.objective().type() == kind).toList();
    }
}
