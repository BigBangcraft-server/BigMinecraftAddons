package com.pedrodalben.bigminecraftaddons.mission;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MissionNoticeLookupTest {
    private static MissionDefinition mission(String id, String hint) {
        return new MissionDefinition(id, id,
                new MissionDefinition.Objective(MissionDefinition.Kind.SIGNAL, 1, Optional.empty(), Optional.empty(),
                        MissionDefinition.Opponent.ANY),
                new MissionDefinition.Reward(ResourceLocation.withDefaultNamespace("bread"), 1),
                "extras", hint, List.of(), 0);
    }

    @Test void pinsUseOwnSnapshotUntilClaimOrRollover() {
        var m = mission("fish", "Pesque");
        var catalog = new MissionCatalog(new MissionConfig(ZoneId.of("UTC"), LocalTime.MIDNIGHT, List.of(m), List.of()));
        var pending = new MissionState.Progress(1, false);
        var state = new MissionState(Map.of("fish", pending), Optional.of(
                new MissionState.DailyBoard(42, List.of(m), Map.of("fish", pending))));
        assertEquals(pending, MissionNoticeLookup.pin(catalog,state,"fixed/fish",42).orElseThrow().progress());
        assertEquals(pending, MissionNoticeLookup.pin(catalog,state,"42/fish",42).orElseThrow().progress());
        assertTrue(MissionNoticeLookup.pin(catalog,state,"42/fish",43).isEmpty());
        assertTrue(MissionNoticeLookup.pin(catalog,state,"fixed/not_found",42).isEmpty());
        var claimed = new MissionState(Map.of("fish", new MissionState.Progress(1,true)), Optional.empty());
        assertTrue(MissionNoticeLookup.pin(catalog,claimed,"fixed/fish",42).isEmpty());
    }

    @Test void onlyPendingNoticesPointToTheCorrectButton() {
        var pending = new MissionState.Progress(1, false);
        var daily = new MissionNoticeLookup.Result(mission("dia_treino_1", ""), true, true, false, pending);
        var stored = new MissionNoticeLookup.Result(mission("porto_p07", ""), false, true, false, pending);
        assertEquals("Concluída. " + MissionGuidance.CLAIM, MissionNoticeLookup.status(daily));
        assertTrue(MissionNoticeLookup.status(stored).endsWith(MissionGuidance.STORED));
    }

    @Test void resolvesTheFixedNoticeAndItsOwnClaimState() {
        var fixed = mission("porto_p04", "Troque moedas no banco.");
        var catalog = new MissionCatalog(new MissionConfig(ZoneId.of("UTC"), LocalTime.MIDNIGHT, List.of(fixed), List.of()));
        var state = new MissionState(Map.of(fixed.id(), new MissionState.Progress(1, true)), Optional.empty());
        var result = MissionNoticeLookup.find(catalog, state, "fixed/porto_p04", 42).orElseThrow();
        assertEquals("Troque moedas no banco.", result.mission().hint());
        assertTrue(PortoJourney.visit(result.mission().id()));
        assertTrue(result.progress().claimed());
        assertFalse(result.daily());
        assertTrue(MissionNoticeLookup.status(result).contains("Visita registrada"));
        assertTrue(MissionNoticeLookup.status(result).contains("podem ser feitas depois"));
    }

    @Test void usesThePlayersDailySnapshotAndDoesNotConfuseDifferentDays() {
        var currentDefinition = mission("daily_fish", "Orientação atual");
        var oldSnapshot = mission("daily_fish", "Orientação da diária atribuída");
        var catalog = new MissionCatalog(new MissionConfig(ZoneId.of("UTC"), LocalTime.MIDNIGHT, List.of(), List.of(currentDefinition)));
        var board = new MissionState.DailyBoard(42, List.of(oldSnapshot), Map.of("daily_fish", new MissionState.Progress(1, true)));
        var state = MissionState.EMPTY.withDaily(board);
        var sameDay = MissionNoticeLookup.find(catalog, state, "42/daily_fish", 42).orElseThrow();
        assertEquals("Orientação da diária atribuída", sameDay.mission().hint());
        assertTrue(sameDay.progress().claimed());
        var expiredStored = MissionNoticeLookup.find(catalog, state, "42/daily_fish", 43).orElseThrow();
        assertFalse(expiredStored.sameCycle());
        assertFalse(expiredStored.currentCatalog());
        assertTrue(MissionNoticeLookup.status(expiredStored).contains("não está disponível"));
        assertFalse(MissionNoticeLookup.status(expiredStored).contains("resgatada"));
        assertEquals("Orientação da diária atribuída", expiredStored.mission().hint());
        var expired = MissionNoticeLookup.find(catalog, state, "41/daily_fish", 42).orElseThrow();
        assertFalse(expired.sameCycle());
        assertTrue(expired.currentCatalog());
        assertFalse(expired.progress().claimed());
        assertEquals("Orientação atual", expired.mission().hint());
        assertSame(board, state.daily().orElseThrow());
        assertTrue(MissionNoticeLookup.find(catalog, state, "nope/daily_fish", 42).isEmpty());
        assertTrue(MissionNoticeLookup.find(catalog, state, "42/missing", 42).isEmpty());
        assertTrue(MissionNoticeLookup.find(catalog, state, "42/daily_fish/extra", 42).isEmpty());
    }
}
