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

    @Test
    void dailyRaidKeysAreOptionalBoundedAndIndependentFromNormalClaims() {
        var doc = MissionConfig.CODEC.encodeStart(JsonOps.INSTANCE, CATALOG.config).getOrThrow().getAsJsonObject();
        assertEquals(0, MissionConfig.CODEC.parse(JsonOps.INSTANCE, doc).getOrThrow().dailyRaidKeys());
        doc.addProperty("daily_raid_keys", 3);
        assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, doc).error().isPresent());
        var state = MissionState.EMPTY.withDaily(CATALOG.assign(PLAYER, 20));
        var empty = state.daily().orElseThrow();
        assertSame(empty, empty.redeem(2, 20, 0, 1, 1));
        state = state.advance(List.of(), m -> m == CAPTURE_ONE);
        var one = state.daily().orElseThrow();
        assertSame(one, one.redeem(0, 20, 0, 1, 1));
        assertSame(one, one.redeem(2, 20, 0, 2, 1));
        assertSame(one, one.redeem(2, 20, 0, 0, 1));
        assertSame(one, one.redeem(2, 19, 0, 1, 1));
        assertEquals(1, one.earned(2));
        state = state.withDaily(one.redeem(2, 20, 0, 1, 1)).claim(CAPTURE_ONE.id(), true)
                .advance(List.of(), m -> true);
        assertEquals(1, state.daily().orElseThrow().earned(2));
        state = state.advance(List.of(), m -> true);
        var saved = MissionState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
        var all = MissionState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().daily().orElseThrow();
        assertEquals(2, all.earned(2));
        assertSame(all, all.redeem(1, 20, 1, 1, 5));
        assertSame(all, all.redeem(2, 20, 0, 3, 5));
        assertSame(all, all.redeem(2, 20, 1, 6, 7));
        var done = all.redeem(2, 20, 1, 4, 5);
        assertEquals(List.of(1, 4), done.raidKeys());
        assertSame(done, done.redeem(2, 20, 2, 1, 5));
        assertTrue(CATALOG.assign(PLAYER, 21).raidKeys().isEmpty());
    }

    @Test
    void dailyTierRequiresTrainingCap() {
        int[] thresholds = {10, 20, 35, 45, 75};
        for (int i = 0; i < thresholds.length; i++) {
            assertEquals(i, DailyRaidKeys.unlocked(thresholds[i] - 1));
            assertEquals(i + 1, DailyRaidKeys.unlocked(thresholds[i]));
        }
        assertEquals(5, DailyRaidKeys.unlocked(100));
        assertEquals(0, DailyRaidKeys.unlocked(101));
    }
}
