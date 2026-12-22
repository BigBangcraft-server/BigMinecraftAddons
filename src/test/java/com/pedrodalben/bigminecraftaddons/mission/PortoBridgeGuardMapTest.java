package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class PortoBridgeGuardMapTest {
    @Test void nameAndStreetRouteUseTheSameBridgeObjectiveAsTheExistingMarker() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/bigminecraftaddons/porto.tsv")) {
            var map = PortoTrailMap.read(new BufferedReader(new InputStreamReader(stream)));
            var destination = map.destination("treino_lago");
            var place = PortoMapRoute.bridgeGuard(map).orElseThrow();
            assertEquals("Vigia da Ponte", place.name());
            assertEquals("treino_lago", place.id());
            assertEquals(new BlockPos(2072,68,-2311), place.pos());
            assertEquals(destination.finish(), place.pos());
            var path = map.mapRoute(null, new BlockPos(2011,68,-2279), destination);
            assertEquals(129, path.size());
            assertTrue(path.getLast().distManhattan(place.pos()) <= 1);
            for (int i = 1; i < path.size(); i++) {
                var a = path.get(i-1); var b = path.get(i);
                assertEquals(1, Math.abs(a.getX()-b.getX()) + Math.abs(a.getZ()-b.getZ()));
                assertTrue(Math.abs(a.getY()-b.getY()) <= 1);
            }
            assertEquals(path, PortoMapRoute.visiblePath("treino_lago", "treino_lago", place.pos(), path));
        }
    }

    @Test void missingBridgeDestinationDoesNotCreateAnInventedMarker() throws Exception {
        assertTrue(PortoMapRoute.bridgeGuard(null).isEmpty());
        var map = PortoTrailMap.read(new BufferedReader(new StringReader("0 68 0\nporto_p03 0 0 0 68 0\n")));
        assertTrue(PortoMapRoute.bridgeGuard(map).isEmpty());
    }

    @Test void focusChangesCompletionAndStaleEndpointsHideTheRoute() {
        var finish = new BlockPos(2072,68,-2311);
        var path = List.of(finish.north(), finish);
        assertEquals(path, PortoMapRoute.visiblePath("treino_lago", "treino_lago", finish, path));
        assertEquals(path, PortoMapRoute.visiblePath("porto_p03", "porto_p03", finish, path));
        assertTrue(PortoMapRoute.visiblePath("treino_lago", "porto_p03", finish, path).isEmpty());
        assertTrue(PortoMapRoute.visiblePath("treino_lago", "", null, path).isEmpty());
        assertTrue(PortoMapRoute.visiblePath("treino_lago", "treino_lago", finish.east(10), path).isEmpty());
        assertTrue(PortoMapRoute.visiblePath("rota_04", "rota_04", finish, path).isEmpty());
        assertTrue(PortoMapRoute.visiblePath("treino_lago", "treino_lago", finish, List.of()).isEmpty());
        assertEquals("Caminho até o Vigia da Ponte", PortoMapRoute.title("treino_lago"));
    }
}
