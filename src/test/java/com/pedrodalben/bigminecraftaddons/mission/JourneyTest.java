package com.pedrodalben.bigminecraftaddons.mission;

import static com.pedrodalben.bigminecraftaddons.mission.MissionDefinition.Kind;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class JourneyTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final UUID PLAYER = new UUID(12, 34);
    private final JsonObject template = resource("mission_defaults.json");
    private final MissionCatalog catalog = catalog(template);

    private static JsonObject resource(String name) {
        try (var stream = JourneyTest.class.getResourceAsStream("/data/bigminecraftaddons/" + name)) {
            assertNotNull(stream, name);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException error) {
            throw new AssertionError(error);
        }
    }

    private static MissionCatalog catalog(JsonObject json) {
        return new MissionCatalog(MissionConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    private MissionState empty() {
        return MissionState.EMPTY.withDaily(catalog.assign(PLAYER, 12));
    }

    private MissionState signal(MissionState state, String id) {
        return catalog.advance(state, Kind.SIGNAL, mission -> mission.id().equals(id));
    }

    @Test
    void paidRaidWinIsDistinctFromAdmissionAndGenericResults() {
        String id = "farol_raid_vitoria";
        var entered = catalog.advance(empty(), Kind.RAID_ENTER, mission -> true);
        assertTrue(catalog.complete(entered, "raid"));
        assertFalse(catalog.complete(entered, id));
        var ordinary = catalog.advance(signal(entered, id), Kind.BATTLE_WIN, mission -> true);
        assertFalse(catalog.complete(ordinary, id));
        var won = catalog.advance(ordinary, Kind.RAID_WIN, mission -> true);
        assertTrue(catalog.complete(won, id));
        var saved = MissionState.CODEC.encodeStart(NbtOps.INSTANCE, won.claim(id, false)).getOrThrow();
        var loaded = MissionState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        var repeated = catalog.advance(loaded, Kind.RAID_WIN, mission -> true);
        assertTrue(repeated.progress(id, false).claimed());
        assertEquals(loaded.progress(id, false), repeated.progress(id, false));
    }

    @Test
    void firstBadgeRequiresCaptureAndCorrectTrainerAndSurvivesRestart() {
        var player = empty();
        player = catalog.advance(player, Kind.OPEN_DIARY, mission -> true);
        player = catalog.advance(player, Kind.PARTY, mission -> true);
        player = signal(player, "insignia_agua");
        player = signal(player, "treino_lago");
        player = signal(player, "medalha_local");
        player = catalog.advance(player, Kind.BATTLE_WIN, mission -> true);
        assertFalse(catalog.complete(player, "insignia_agua"));
        assertFalse(catalog.complete(player, "treino_lago"));
        assertFalse(catalog.complete(player, "rank_aprendiz"));
        player = catalog.advance(player, Kind.CAPTURE, mission -> mission.id().equals("primeira_captura"));
        assertTrue(catalog.complete(player, "rank_aprendiz"));
        player = signal(player, "visita_inicial");
        assertTrue(catalog.complete(player, "rank_aprendiz"));
        player = signal(player, "treino_lago");
        player = signal(player, "insignia_agua");
        assertTrue(catalog.complete(player, "rank_desafiante"));
        assertSame(player, signal(player, "insignia_agua"));
        assertTrue(catalog.unlocked(player, catalog.fixedById.get("farol_facil")));
        assertFalse(catalog.unlocked(player, catalog.fixedById.get("farol_medio")));
        player = player.claim("insignia_agua", false);
        var saved = MissionState.CODEC.encodeStart(NbtOps.INSTANCE, player).getOrThrow();
        var loaded = MissionState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(player, loaded);
        assertTrue(loaded.progress("insignia_agua", false).claimed());
    }

    @Test
    void proofOrderAndPermanentAccessDoNotDependOnContractsOrClaims() {
        var player = catalog.advance(empty(), Kind.CAPTURE, mission -> mission.id().equals("primeira_captura"));
        for (String id : List.of("treino_lago", "insignia_agua", "insignia_planta", "insignia_rocha",
                "insignia_eletrico", "insignia_fantasma", "insignia_sombrio", "exploracao",
                "prova_patio", "prova_mare", "elite", "campeao_liga")) player = signal(player, id);
        assertFalse(catalog.complete(player, "dois_marcos"));
        for (int i = 0; i < 20; i++) {
            player = catalog.advance(player, Kind.CAPTURE, mission -> mission.id().equals("colecao"));
        }
        assertTrue(catalog.complete(player, "dois_marcos"));
        assertFalse(catalog.complete(player, "rank_veterano"));
        assertFalse(catalog.complete(player, "elite"));
        player = signal(signal(player, "treino_50"), "prova_mare");
        assertFalse(catalog.complete(player, "rank_veterano"));
        player = signal(player, "prova_patio");
        assertTrue(catalog.complete(player, "rank_veterano"));
        assertFalse(catalog.complete(player, "rank_campeao"));
        assertSame(player, signal(player, "treino_100"));
        for (String id : List.of("elite", "campeao_liga", "mestre_bosque", "mestre_basalto",
                "mestre_serra", "mestre_eclipse", "treino_100", "revanche_final")) {
            player = signal(player, id);
            assertTrue(catalog.complete(player, id), id);
            assertSame(player, signal(player, id));
        }
        assertTrue(catalog.complete(player, "rank_campeao"));
    }

    @Test
    void readingIsVoluntaryAndCannotPayOrUnlockCampaign() {
        var player = empty();
        for (var guide : catalog.fixedFor(Kind.READ)) {
            assertEquals(0, guide.reward().count());
            player = player.claim(guide.id(), false);
        }
        assertFalse(catalog.complete(player, "rank_aprendiz"));
        var items = template.getAsJsonArray("fixed");
        var unsafe = items.get(0).getAsJsonObject().deepCopy();
        unsafe.addProperty("id", "unverified");
        unsafe.add("requires", JsonParser.parseString("[\"guia_chegada\"]"));
        items.add(unsafe);
        assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, template).isError());
    }

    @Test
    void rejectsInvalidGraphsAndDailySignals() {
        for (String prerequisite : List.of("not_found", "boas_vindas", "rank_aprendiz", "vitorias_selvagens")) {
            var array = new JsonArray();
            array.add(prerequisite);
            var copy = template.deepCopy();
            copy.getAsJsonArray("fixed").get(0).getAsJsonObject().add("requires", array);
            assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, copy).isError());
        }
        template.getAsJsonArray("daily").get(4).getAsJsonObject().getAsJsonObject("objective").addProperty("type", "signal");
        assertTrue(MissionConfig.CODEC.parse(JsonOps.INSTANCE, template).isError());
    }

    @Test
    void keepsOldDailyAssignmentsUntilResetAndRotatesThreeDifferentCategories() {
        var old = catalog(resource("mission_v1.json"));
        var oldBoard = old.assign(PLAYER, 42);
        var saved = MissionState.EMPTY.withDaily(oldBoard).claim("primeira_captura", false);
        var restored = MissionState.CODEC.parse(NbtOps.INSTANCE,
                MissionState.CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow()).getOrThrow();
        assertEquals(oldBoard, restored.daily().orElseThrow());
        var seen = new HashSet<String>();
        for (int day = 43; day < 143; day++) {
            var daily = catalog.assign(PLAYER, day);
            var first = daily.missions().getFirst();
            assertEquals(Kind.CAPTURE, first.objective().type());
            assertEquals(Kind.BATTLE_WIN, daily.missions().get(1).objective().type());
            assertEquals(3, daily.missions().stream().map(entry -> entry.objective().type()).distinct().count());
            assertTrue(catalog.complete(restored.withDaily(daily), "primeira_captura"));
            daily.missions().forEach(entry -> seen.add(entry.id()));
        }
        assertEquals(catalog.config.daily().size(), seen.size());
    }

    @Test
    void fullBoardFitsNetworkBudgetAndPreservesLockedAndReadingCards() {
        var state = empty();
        var entries = catalog.config.fixed().stream().map(m -> new MissionPackets.Entry(
                m.id(), false, m.title(), m.objective().count(), 0, m.reward().item(), m.reward().count(),
                false, m.group(), m.hint(), catalog.lockReason(state, m))).toList();
        var board = new MissionPackets.Board(1, 2, 1000, "00:00", MissionPackets.Notice.NONE, "Rank iniciante", entries);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            MissionPackets.Board.CODEC.encode(buf, board);
            assertTrue(buf.readableBytes() < 32_768);
            var decoded = MissionPackets.Board.CODEC.decode(buf);
            assertEquals(board, decoded);
            assertTrue(decoded.missions().stream().filter(MissionPackets.Entry::canClaim).allMatch(MissionPackets.Entry::reading));
            assertTrue(decoded.missions().stream().filter(e -> e.id().equals("insignia_agua"))
                    .findFirst().orElseThrow().lock().contains("Vigia"));
        } finally {
            buf.release();
        }
    }
}
