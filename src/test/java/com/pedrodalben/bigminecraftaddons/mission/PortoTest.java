package com.pedrodalben.bigminecraftaddons.mission;

import static com.pedrodalben.bigminecraftaddons.mission.MissionDefinition.Kind;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class PortoTest {
    static MissionCatalog catalog;
    @org.junit.jupiter.api.BeforeAll
    static void load() throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        try (var stream = PortoTest.class.getResourceAsStream("/porto/missions.json")) {
            var json = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8));
            catalog = new MissionCatalog(MissionConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        }
    }

    private MissionState signal(MissionState state, String id) {
        return catalog.advance(state, Kind.SIGNAL, m -> m.id().equals(id));
    }

    @Test void everyStopIsRequiredBeforeTheFirstCatchAndBattle() {
        var state = MissionState.EMPTY.withDaily(catalog.assign(new UUID(0,1),1));
        int balls = 0;
        for (String id : Porto.TOUR) {
            assertEquals(id, Porto.next(catalog,state));
            var def = catalog.fixedById.get(id);
            assertTrue(catalog.unlocked(state,def));
            assertFalse(catalog.complete(catalog.advance(state,Kind.CAPTURE,m->true),"primeira_captura"));
            assertFalse(catalog.complete(signal(state,"treino_lago"),"treino_lago"));
            if (!id.equals("porto_p03")) assertFalse(catalog.complete(signal(state,"porto_p03"),"porto_p03"));
            if (def.objective().type()==Kind.SIGNAL) {
                var npc = id.equals("visita_inicial") ? "spawn" : id.substring(6);
                assertFalse(Porto.dialogue(npc).isBlank());
                state=signal(state,Porto.visit(npc));
            } else state=catalog.advance(state,def.objective().type(),m->true);
            assertTrue(catalog.complete(state,id),id);
            if (def.reward().item().toString().equals("cobblemon:poke_ball")) balls+=def.reward().count();
            state=state.claim(id,false);
            state=MissionState.CODEC.parse(NbtOps.INSTANCE,MissionState.CODEC.encodeStart(NbtOps.INSTANCE,state).getOrThrow()).getOrThrow();
            assertSame(state,signal(state,id));
            assertTrue(state.progress(id,false).claimed());
        }
        assertEquals(10,balls);
        assertEquals("primeira_captura",Porto.next(catalog,state));
        state=catalog.advance(state,Kind.CAPTURE,m->true);
        assertTrue(catalog.complete(state,"rank_aprendiz"));
        assertEquals("",Porto.next(catalog,state));
        assertFalse(catalog.complete(signal(state,"insignia_agua"),"insignia_agua"));
        state=signal(signal(state,"treino_lago"),"insignia_agua");
        assertSame(state,signal(state,"insignia_agua"));
        assertFalse(catalog.complete(state,"insignia_planta"));
        assertSame(state,signal(state,"insignia_planta"));
        assertSame(state,signal(state,"licenca_porto"));
        var safariFirst = signal(state, "porto_safari");
        assertSame(safariFirst,signal(safariFirst,"insignia_planta"));
        assertSame(safariFirst,signal(safariFirst,"porto_safari"));
        var dungeonFirst = signal(state,"porto_dungeon");
        assertSame(dungeonFirst,signal(dungeonFirst,"insignia_planta"));
        state=signal(dungeonFirst,"porto_safari");
        assertEquals(state,signal(safariFirst,"porto_dungeon"));
        state=signal(state,"insignia_planta");
        assertTrue(catalog.complete(state,"insignia_planta"));
        assertSame(state,signal(state,"rota_04"));
        state=signal(state,"licenca_porto");
        assertSame(state,signal(state,"licenca_porto"));
        int battles=3;
        for (var m : catalog.config.fixed()) {
            if (m.id().startsWith("rota_") || (m.id().startsWith("insignia_") && !catalog.complete(state,m.id()))) {
                assertTrue(catalog.unlocked(state,m),m.id());
                assertFalse(catalog.complete(state, m.id()));
                if (battles<53) assertSame(state,signal(state,"rota_54"));
                state=signal(state,m.id());
                assertTrue(catalog.complete(state,m.id()),m.id());
                assertSame(state,signal(state,m.id()));
                battles++;
                assertEquals(battles>=18,catalog.complete(state,"rank_veterano"));
                assertEquals(battles==54,catalog.complete(state,"rank_campeao"));
                state=MissionState.CODEC.parse(NbtOps.INSTANCE,MissionState.CODEC.encodeStart(NbtOps.INSTANCE,state).getOrThrow()).getOrThrow();
            }
        }
        assertEquals(54,battles);
    }

    @Test void legacyCatchDoesNotPayAgain() {
        var old=new MissionState(Map.of("primeira_captura",new MissionState.Progress(1,false)),Optional.empty());
        var migrated=Porto.migrate(catalog,old);
        for (var id:Porto.TOUR) assertTrue(migrated.progress(id,false).claimed());
        assertSame(migrated,Porto.migrate(catalog,migrated));
        assertFalse(migrated.progress("primeira_captura",false).claimed());
    }

    @Test void allPortoObjectivesHaveActionableInstructionsAndPersistAfterClaim() {
        var state=MissionState.EMPTY.withDaily(catalog.assign(new UUID(0, 12),1));
        for (var m : catalog.config.fixed()) {
            assertTrue(catalog.unlocked(state,m),m.id());
            assertFalse(m.hint().isBlank(),m.id());
            if (PortoJourney.victory(m.id()) || PortoJourney.visit(m.id()) || m.id().equals("licenca_porto")) {
                assertFalse(m.hint().contains("Resgat"),m.id());
            } else if (m.objective().type()!=Kind.READ && !Porto.TOUR.contains(m.id())) {
                assertTrue(MissionGuidance.hint(m.id(),false,m.hint()).contains(MissionGuidance.CLAIM),m.id());
            }
            if (m.objective().type()!=Kind.MILESTONE && m.objective().type()!=Kind.READ) {
                for (int i=0;i<m.objective().count();i++) {
                    state=catalog.advance(state,m.objective().type(),candidate->candidate.id().equals(m.id()));
                }
                assertTrue(catalog.complete(state,m.id()),m.id());
            } else if (m.objective().type()==Kind.MILESTONE) {
                assertTrue(catalog.complete(state,m.id()),m.id());
            }
            state=state.claim(m.id(),false);
            assertTrue(state.progress(m.id(),false).claimed(),m.id());
        }
        assertEquals(173,state.fixed().size());
        for (var m : catalog.config.daily()) {
            assertTrue(MissionGuidance.hint(m.id(),true,m.hint()).contains(MissionGuidance.CLAIM),m.id());
            var day=new MissionState.DailyBoard(1,List.of(m), Map.of());
            var today=state.withDaily(day);
            for (int i=0;i<m.objective().count();i++) {
                today=catalog.advance(today, m.objective().type(), candidate -> candidate.id().equals(m.id()));
            }
            assertEquals(m.objective().count(),today.progress(m.id(),true).count(),m.id());
            today=today.claim(m.id(),true);
            assertTrue(today.progress(m.id(),true).claimed(),m.id());
            assertEquals(state.fixed(),today.fixed());
        }
    }

    @Test void discoveriesAreOptionalAndSingleUseFromArrival() {
        var visits = catalog.config.fixed().stream().filter(m->PortoJourney.visit(m.id())).toList();
        assertEquals(25, visits.size());
        assertEquals(19,visits.stream().filter(m->PortoJourney.newVisit(m.id())).count());
        var state = MissionState.EMPTY.withDaily(catalog.assign(new UUID(0,2),1));
        for (var m:visits) {
            assertTrue(m.requires().isEmpty());
            String npc=m.id().substring(m.id().lastIndexOf('_')+1);
            assertTrue(Porto.acceptsVisit(npc),npc);
            assertTrue(PortoJourney.visits(npc).contains(m.id()));
            state=signal(state,m.id());
            assertTrue(catalog.complete(state,m.id()));
            state=state.claim(m.id(),false);
            assertSame(state,signal(state,m.id()));
            assertEquals("visita_inicial",Porto.next(catalog,state));
        }
        assertEquals(2, PortoJourney.visits("p09").size());
        assertEquals(PortoJourney.visits("c04"),PortoJourney.visits("c05"));
        assertEquals(PortoJourney.visits("v09"),PortoJourney.visits("v09_6"));
        assertEquals(PortoJourney.visits("e01"),PortoJourney.visits("e04b"));
        assertTrue(PortoJourney.visits("g07").isEmpty());
        assertFalse(Porto.acceptsVisit("g07"));
        assertTrue(Porto.acceptsVisit("e06b"));
        assertTrue(Porto.acceptsVisit("v09_6"));
        assertTrue(Porto.acceptsVisit("c05"));
        assertFalse(catalog.complete(state,"porto_safari"));
        assertFalse(catalog.complete(state,"base"));
        assertFalse(catalog.fixedById.containsKey("descoberta_v08"));
        assertTrue(PortoJourney.visits("v08").isEmpty());
        assertEquals(54,catalog.config.fixed().stream().filter(m->PortoJourney.victory(m.id())).count());
        assertEquals(10,PortoJourney.LEAGUE.stream().mapToInt(id->catalog.fixedById.get(id).reward().count()).sum());
        for (String id:PortoJourney.LIGHTS) assertFalse(PortoJourney.tale(id).isEmpty());
    }

    @Test void cardDiscoveryDoesNotAskThePlayerToOpenThePackBeforeItIsRecorded() {
        var discovery = catalog.fixedById.get("descoberta_p09").hint();
        var mission = catalog.fixedById.get("cartas").hint();
        assertTrue(discovery.contains("fechado") && discovery.contains("inventário")
                && discovery.contains("antes de abri-lo"), discovery);
        assertTrue(mission.contains("fechado") && mission.contains("antes de abri-lo"), mission);
    }

    @Test void liveBoardRoundtrip() {
        // Exercise large daily descriptions and every campaign checkpoint, including the last
        // locked trainer becoming the active one while the five League hints are retained.
        var daily=catalog.config.daily().stream().sorted(Comparator.comparingInt((MissionDefinition m) ->
                (m.hint()+m.title()+m.id()+m.reward().item()).getBytes(StandardCharsets.UTF_8).length).reversed())
                .limit(3).toList();
        var state=MissionState.EMPTY.withDaily(new MissionState.DailyBoard(1,daily,Map.of()));
        checkBoard(state);
        for(var m:catalog.config.fixed()) {
            if (!Set.of("intro","league").contains(m.group())) continue;
            if (catalog.unlocked(state,m)) state=state.claim(m.id(),false);
            checkBoard(state);
        }
    }

    private void checkBoard(MissionState state) {
        var entries=Stream.concat(catalog.config.fixed().stream(),state.daily().orElseThrow().missions().stream())
                .map(m -> new MissionPackets.Entry(m.id(),!catalog.fixedById.containsKey(m.id()),m.title(),
                m.objective().count(),state.progress(m.id(),false).claimed()?m.objective().count():0,
                m.reward().item(),m.reward().count(),state.progress(m.id(),false).claimed(),m.group(),m.hint(),catalog.lockReason(state,m))).toList();
        var board=new MissionPackets.Board(Integer.MAX_VALUE,2,86400000,"2026-12-17 00:00 -03:00",MissionPackets.Notice.NONE,
                "Graduação desafiante  •  Medalhas 10  •  Elo 1250",entries);
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            MissionPackets.Board.CODEC.encode(buf,board);
            assertTrue(buf.readableBytes()<32768,"payload "+buf.readableBytes());
            assertEquals(board,MissionPackets.Board.CODEC.decode(buf));
        } finally {buf.release();}
    }
}
