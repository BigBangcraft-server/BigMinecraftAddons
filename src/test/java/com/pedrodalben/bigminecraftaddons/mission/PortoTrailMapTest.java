package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class PortoTrailMapTest {
    @Test
    void bundledMapHasTheThreeUpdatedDestinations() throws IOException {
        try (var stream = getClass().getResourceAsStream("/assets/bigminecraftaddons/porto.tsv")) {
            assertNotNull(stream);
            var map = PortoTrailMap.read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            var clinic = new BlockPos(2011, 68, -2279);
            assertEquals(clinic, map.destination("porto_p03").finish());
            assertEquals(clinic, map.destination("descoberta_p03").finish());
            assertEquals(new BlockPos(2118, 68, -2257), map.destination("porto_p07").finish());
        }
    }

    @Test
    void movedNpcUsesANearbyEntranceOnTheSameFloor() throws IOException {
        var map = read("""
                2010 68 -2279
                2011 75 -2279
                2014 68 -2279
                2119 68 -2257
                porto_p03 2119 -2257 2118 68 -2257
                """);
        var finish = new BlockPos(2011, 68, -2279);
        var original = map.destination("porto_p03");
        var moved = map.moved(original, finish);
        assertEquals(finish, moved.finish());
        assertEquals(new BlockPos(2010, 68, -2279), moved.entrance());
        assertSame(original, map.moved(original, original.finish()));
    }

    @Test
    void rejectsDestinationWithoutAnEntranceInTheMesh() {
        assertThrows(IOException.class, () -> read("""
                2010 68 -2279
                porto_p03 2119 -2257 2118 68 -2257
                """));
    }

    private static PortoTrailMap read(String text) throws IOException {
        return PortoTrailMap.read(new BufferedReader(new StringReader(text)));
    }
}
