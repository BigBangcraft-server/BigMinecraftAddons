package com.pedrodalben.bigminecraftaddons.dungeon;

import static org.junit.jupiter.api.Assertions.*;

import com.pedrodalben.bigminecraftaddons.client.dungeon.FarolChestModel;
import com.pedrodalben.bigminecraftaddons.client.dungeon.FarolChestModel.Vertex;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class FarolChestModelTest {
    private static final List<Vertex> MESH = FarolChestModel.VERTICES;

    @Test
    void geometryAndTextureAreMirroredAcrossTheLock() {
        var points = new HashSet<>(MESH);
        assertFalse(points.isEmpty());
        for (var p : points) {
            var mirror = new Vertex(-p.x(), p.y(), p.z(), p.u(), p.v(), -p.nx(), p.ny(), p.nz());
            assertTrue(points.contains(mirror), p.toString());
        }
    }

    @Test
    void compassContinuesAcrossFacetsWithoutRestartingOrShifting() {
        record Joint(float x, float z) {}
        var edges = new HashMap<Joint, Vertex>();
        int shared = 0;
        for (var p : MESH) {
            if (p.ny() <= 0 || p.u() * 1254 > 157) continue;
            var previous = edges.putIfAbsent(new Joint(p.x(), p.z()), p);
            if (previous == null) continue;
            assertEquals(previous.y(), p.y());
            assertEquals(previous.u(), p.u());
            assertEquals(previous.v(), p.v(), 1e-6);
            shared++;
        }
        assertTrue(shared > 0);
    }

    @Test
    void onlyTheProjectingPlateUsesTheKeyhole() {
        float front = (float) MESH.stream().mapToDouble(Vertex::z).min().orElseThrow();
        int halves = 0;
        for (int i = 0; i < MESH.size(); i += 4) {
            var face = MESH.subList(i, i + 4);
            if (face.stream().anyMatch(v -> v.u() * 1254 < 472)
                    && face.stream().anyMatch(v -> v.u() * 1254 > 462)
                    && face.stream().anyMatch(v -> v.v() * 1254 < 535)
                    && face.stream().anyMatch(v -> v.v() * 1254 > 500)) {
                assertTrue(face.stream().allMatch(v -> v.z() == front && v.nz() == -1));
                halves++;
            }
        }
        assertEquals(2, halves);
    }

    @Test
    void everyQuadFacesOutAndSamplesTheAtlas() throws IOException {
        var texture = Path.of(System.getProperty("expedition.art"), "entity/expedition/bau_farol.png");
        var atlas = ImageIO.read(texture.toFile());
        assertEquals(1254, atlas.getWidth());
        assertEquals(1254, atlas.getHeight());
        assertEquals(0, MESH.size() % 4);
        for (int i = 0; i < MESH.size(); i += 4) {
            var face = MESH.subList(i, i + 4);
            for (var p : face) {
                assertEquals(1, p.nx() * p.nx() + p.ny() * p.ny() + p.nz() * p.nz(), 1e-5);
                assertEquals(255, atlas.getRGB((int) (1254 * p.u()), (int) (1254 * p.v())) >>> 24);
            }
            // Use the two diagonals so a triangle at the foot of an arch is valid too.
            Vertex a = face.get(0), b = face.get(1), c = face.get(2), d = face.get(3);
            float x = c.x() - a.x(), y = c.y() - a.y(), z = c.z() - a.z();
            float u = d.x() - b.x(), v = d.y() - b.y(), w = d.z() - b.z();
            assertTrue((y * w - z * v) * a.nx() + (z * u - x * w) * a.ny()
                    + (x * v - y * u) * a.nz() > 0, face.toString());
        }
    }
}
