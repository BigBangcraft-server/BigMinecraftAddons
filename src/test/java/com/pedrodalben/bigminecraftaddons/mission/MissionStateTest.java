package com.pedrodalben.bigminecraftaddons.mission;

import static com.pedrodalben.bigminecraftaddons.mission.MissionDefinition.Kind.BATTLE_WIN;
import static com.pedrodalben.bigminecraftaddons.mission.MissionDefinition.Kind.CAPTURE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class MissionStateTest {
    private static final UUID PLAYER = UUID.fromString("bbe30c85-c606-4939-aa0f-1cda480c0a7f");
    private static final MissionDefinition FIXED = definition("permanent", CAPTURE, 2);
    private static final MissionDefinition CAPTURE_ONE = definition("daily_capture", CAPTURE, 1);
    private static final MissionDefinition CAPTURE_TWO = definition("daily_double", CAPTURE, 2);
    private static final MissionDefinition VICTORY = definition("daily_victory", BATTLE_WIN, 1);
    private static final MissionCatalog CATALOG = new MissionCatalog(new MissionConfig(ZoneId.of("UTC"),
            LocalTime.MIDNIGHT, List.of(FIXED), List.of(CAPTURE_ONE, CAPTURE_TWO, VICTORY)));

    @Test
    void createsThreeDistinctMissionsWithBothObjectivesAndStableOrderForTheCycle() {
        var board = CATALOG.assign(PLAYER, 20);
        assertEquals(board, CATALOG.assign(PLAYER, 20));
        assertEquals(3, board.missions().stream().map(MissionDefinition::id).distinct().count());
        assertTrue(board.missions().stream().anyMatch(mission -> mission.objective().type() == CAPTURE));
        assertTrue(board.missions().stream().anyMatch(mission -> mission.objective().type() == BATTLE_WIN));
    }

    @Test
    void capsProgressPreservesClaimThroughPersistenceAndResetsOnlyDailies() {
        MissionState state = MissionState.EMPTY.withDaily(CATALOG.assign(PLAYER, 20));
        for (int attempt = 0; attempt < 4; attempt++) {
            state = state.advance(CATALOG.fixedFor(CAPTURE), mission -> mission.objective().type() == CAPTURE);
        }
        assertEquals(2, state.progress(FIXED.id(), false).count());
        assertEquals(1, state.progress(CAPTURE_ONE.id(), true).count());
        assertEquals(0, state.progress(VICTORY.id(), true).count());
        assertSame(state, state.advance(CATALOG.fixedFor(CAPTURE), mission -> mission.objective().type() == CAPTURE));

        state = state.claim(FIXED.id(), false).claim(CAPTURE_ONE.id(), true);
        var saved = MissionState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
        MissionState loaded = MissionState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(state, loaded);
        assertTrue(loaded.progress(CAPTURE_ONE.id(), true).claimed());

        MissionState renewed = loaded.withDaily(CATALOG.assign(PLAYER, 21));
        assertTrue(renewed.progress(FIXED.id(), false).claimed());
        assertFalse(renewed.progress(CAPTURE_ONE.id(), true).claimed());
        assertEquals(0, renewed.progress(CAPTURE_ONE.id(), true).count());
    }

    @Test
    void rejectsDuplicateIdsAndPoolWithoutVictories() {
        var valid = MissionConfig.CODEC.encodeStart(JsonOps.INSTANCE, CATALOG.config).getOrThrow();
        var duplicate = valid.deepCopy().getAsJsonObject();
        duplicate.getAsJsonArray("daily").get(0).getAsJsonObject().addProperty("id", FIXED.id());
        assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, duplicate).error().orElseThrow()
                .message().contains("Duplicate mission id"));

        var captureOnly = valid.deepCopy().getAsJsonObject();
        captureOnly.getAsJsonArray("daily").get(2).getAsJsonObject().add("objective",
                JsonParser.parseString("{\"type\": \"capture\", \"count\": 1}"));
        assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, captureOnly).error().orElseThrow()
                .message().contains("battle_win"));
    }

    private static MissionDefinition definition(String id, MissionDefinition.Kind kind, int count) {
        var objective = new MissionDefinition.Objective(kind, count, Optional.empty(), Optional.empty(),
                MissionDefinition.Opponent.ANY);
        var reward = new MissionDefinition.Reward(ResourceLocation.withDefaultNamespace("bread"), 1);
        return new MissionDefinition(id, id, objective, reward);
    }
}
