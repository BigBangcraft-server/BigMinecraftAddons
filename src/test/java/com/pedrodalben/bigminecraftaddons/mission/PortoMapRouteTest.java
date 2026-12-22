package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;
import io.netty.buffer.Unpooled;
import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class PortoMapRouteTest {
    @Test void mapFollowsTheWholeStreetWhileParticlesKeepTheirShortHorizon() throws Exception {
        // A wall separates the ends: the street must turn south, east, then north.
        var data = new StringBuilder();
        for (int z = 0; z <= 30; z++) data.append("0 68 ").append(z).append('\n');
        for (int x = 1; x <= 10; x++) data.append(x).append(" 68 30\n");
        for (int z = 29; z >= 0; z--) data.append("10 68 ").append(z).append('\n');
        data.append("porto_p03 10 0 10 68 0\n");
        var map = PortoTrailMap.read(new BufferedReader(new StringReader(data.toString())));
        var start = new BlockPos(0, 68, 0); var target = map.destination("porto_p03");
        var full = map.mapRoute(null, start, target);
        assertEquals(71, full.size());
        assertEquals(start, full.getFirst()); assertEquals(target.finish(), full.getLast());
        for (int i = 1; i < full.size(); i++) assertEquals(1, full.get(i).distManhattan(full.get(i-1)));
        assertEquals(16, map.route(null, start, target).size());
        assertEquals(3, PortoMapRoute.strips(full).size());
        assertTrue(map.mapRoute(null, target.finish(), target).isEmpty());
    }

    @Test void surveyedClinicRouteConnectsTheCurrentLaboratoryAndNurseWithoutShortcuts() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/bigminecraftaddons/porto.tsv")) {
            var map = PortoTrailMap.read(new BufferedReader(new java.io.InputStreamReader(stream)));
            var clinic = map.moved(map.destination("porto_p03"), new BlockPos(2011,68,-2279));
            var full = map.mapRoute(null, new BlockPos(2146,68,-2228), clinic);
            assertEquals(187, full.size());
            assertEquals(clinic.finish(), full.getLast());
            assertTrue(full.size() > 135 + 51); // Follow surveyed streets rather than a diagonal shortcut.
            for (int i = 1; i < full.size(); i++) {
                var a = full.get(i-1); var b = full.get(i);
                assertEquals(1, Math.abs(a.getX()-b.getX()) + Math.abs(a.getZ()-b.getZ()));
                assertTrue(Math.abs(a.getY()-b.getY()) <= 1);
            }
        }
    }

    @Test void missingTilesAreNotBridgedAcrossBuildings() {
        var strips = PortoMapRoute.strips(List.of(new BlockPos(0,68,0), new BlockPos(1,68,0),
                new BlockPos(10,68,0), new BlockPos(10,68,1)));
        assertEquals(2, strips.size());
        assertEquals(2, strips.getFirst().southEast().getX());
        assertEquals(10, strips.getLast().northWest().getX());
    }

    @Test void snapshotRoundTripsRouteLabelsAndClearWithoutChangingOtherProtocols() {
        var value = new MissionPackets.MapGuide("porto_p03", List.of(new BlockPos(2146,68,-2227),new BlockPos(2145,68,-2227)),
                List.of(new MissionPackets.Place("p03", "Centro Pokémon", new BlockPos(2011,68,-2279))));
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            MissionPackets.MapGuide.CODEC.encode(buf, value);
            assertEquals(value, MissionPackets.MapGuide.CODEC.decode(buf));
            MissionPackets.MapGuide.CODEC.encode(buf, MissionPackets.MapGuide.EMPTY);
            assertEquals(MissionPackets.MapGuide.EMPTY, MissionPackets.MapGuide.CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally { buf.release(); }
        assertThrows(IllegalArgumentException.class, () -> new MissionPackets.MapGuide("porto_p03",
                java.util.Collections.nCopies(1101, BlockPos.ZERO), List.of()));
    }
}
