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
            if (!id.equals("porto_p04")) assertFalse(catalog.complete(signal(state,"porto_p04"),"porto_p04"));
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
        assertEquals(16,balls);
        assertEquals("primeira_captura",Porto.next(catalog,state));
        state=catalog.advance(state,Kind.CAPTURE,m->true);
        assertTrue(catalog.complete(state,"rank_aprendiz"));
        assertEquals("",Porto.next(catalog,state));
        assertFalse(catalog.complete(signal(state,"insignia_agua"),"insignia_agua"));
        state=signal(signal(state,"treino_lago"),"insignia_agua");
        assertSame(state,signal(state,"insignia_agua"));
        assertFalse(catalog.complete(state,"insignia_planta"));
        assertTrue(catalog.unlocked(state,catalog.fixedById.get("insignia_planta")));
        assertSame(state, signal(state,"licenca_porto"));
        var won=signal(state,"insignia_planta");
        assertFalse(catalog.unlocked(won,catalog.fixedById.get("insignia_rocha")));
        var licensed=signal(won,"licenca_porto");
        assertTrue(catalog.unlocked(licensed,catalog.fixedById.get("insignia_rocha")));
        assertSame(licensed,signal(licensed,"licenca_porto"));
        for (var m:catalog.config.fixed()) {
            if (m.id().equals("insignia_planta") || (catalog.complete(state,"insignia_planta")
                    && (m.group().equals("league") || m.id().equals("revanche_final")))) {
                assertTrue(catalog.unlocked(state,m),m.id());
                state=signal(state,m.id());
                assertTrue(catalog.complete(state,m.id()),m.id());
            }
        }
        assertTrue(catalog.complete(state,"revanche_final"));
    }

    @Test void legacyCatchDoesNotPayAgain() {
        var old=new MissionState(Map.of("primeira_captura",new MissionState.Progress(1,false)),Optional.empty());
        var migrated=Porto.migrate(catalog,old);
        for (var id:Porto.TOUR) assertTrue(migrated.progress(id,false).claimed());
        assertSame(migrated,Porto.migrate(catalog,migrated));
        assertFalse(migrated.progress("primeira_captura",false).claimed());
    }

    @Test void liveBoardRoundtrip() {
        var state=MissionState.EMPTY.withDaily(catalog.assign(new UUID(0,1),1));
        var entries=Stream.concat(catalog.config.fixed().stream(),state.daily().orElseThrow().missions().stream())
                .map(m -> new MissionPackets.Entry(m.id(),!catalog.fixedById.containsKey(m.id()),m.title(),
                m.objective().count(),0,m.reward().item(),m.reward().count(),false,m.group(),m.hint(),catalog.lockReason(state,m))).toList();
        var board=new MissionPackets.Board(1,2,1000,"00:00",MissionPackets.Notice.NONE,"Rank iniciante",entries);
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            MissionPackets.Board.CODEC.encode(buf,board);
            assertTrue(buf.readableBytes()<32768,"payload "+buf.readableBytes());
            assertEquals(board,MissionPackets.Board.CODEC.decode(buf));
        } finally {buf.release();}
    }
}
