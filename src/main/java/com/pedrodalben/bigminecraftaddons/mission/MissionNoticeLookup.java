package com.pedrodalben.bigminecraftaddons.mission;

import java.util.Optional;

/** Resolves a completion notice without advancing or resetting mission state. */
final class MissionNoticeLookup {
    record Result(MissionDefinition mission, boolean daily, boolean sameCycle, boolean currentCatalog, MissionState.Progress progress) {}

    static Optional<Result> pin(MissionCatalog catalog, MissionState state, String key, long day) {
        return find(catalog, state, key, day).filter(r -> r.sameCycle() && !r.currentCatalog()
                && !r.progress().claimed() && r.mission().reward().count() > 0
                && (r.daily() || catalog.unlocked(state, r.mission())));
    }

    static String status(Result result) {
        var mission = result.mission();
        boolean visit = !result.daily() && PortoJourney.visit(mission.id());
        String status;
        if (!result.sameCycle()) status = "O estado do resgate desta diária não está disponível.";
        else if (result.progress().claimed()) status = "Recompensa resgatada.";
        else if (result.progress().count() >= mission.objective().count() && mission.reward().count() > 0)
            status = "Concluída. " + MissionGuidance.claim(mission.id(), result.daily());
        else status = "Conclusão registrada neste aviso.";
        return visit ? "Visita registrada. As atividades descritas podem ser feitas depois. " + status : status;
    }

    static Optional<Result> find(MissionCatalog catalog, MissionState state, String noticeId, long currentDay) {
        if (catalog == null || state == null || noticeId == null) return Optional.empty();
        int separator = noticeId.indexOf('/');
        if (separator < 1 || separator == noticeId.length() - 1 || noticeId.indexOf('/', separator + 1) >= 0)
            return Optional.empty();
        String cycle = noticeId.substring(0, separator), id = noticeId.substring(separator + 1);
        if (cycle.equals("fixed")) {
            var mission = catalog.fixedById.get(id);
            return mission == null ? Optional.empty()
                    : Optional.of(new Result(mission, false, true, false, state.progress(id, false)));
        }
        final long day;
        try { day = Long.parseLong(cycle); }
        catch (NumberFormatException invalid) { return Optional.empty(); }
        var board = state.daily().orElse(null);
        if (board != null && board.day() == day) {
            return board.missions().stream().filter(mission -> mission.id().equals(id)).findFirst()
                    .map(mission -> new Result(mission, true, day == currentDay, false,
                            board.progress().getOrDefault(id, MissionState.Progress.EMPTY)));
        }
        return catalog.config.daily().stream().filter(mission -> mission.id().equals(id)).findFirst()
                .map(mission -> new Result(mission, true, false, true, MissionState.Progress.EMPTY));
    }
}
