package com.pedrodalben.bigminecraftaddons.dungeon;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class DungeonDisplayTest {
    private static final Path ART = Path.of(System.getProperty("expedition.art"));

    @Test
    void onlyRecognizedFamilyAndVariantKeysCanSelectATexture() {
        for (String invalid : List.of("", "../normal.1", "normal/2", "normal.0", "normal.4",
                "elite.10", "unknown.1", "guard.2.png", "healerX1", "normal.1\n")) {
            assertFalse(DungeonDisplay.valid(invalid), invalid);
        }
    }

    @Test
    void everyRoleHasThreeDistinctFacesForBothEntityModels() throws IOException {
        for (String type : List.of("drowned", "skeleton")) {
            var files = new HashSet<String>();
            for (String role : List.of("normal", "healer", "elite", "cursed", "summoner", "guard", "sentinel", "vigia")) {
                var faces = new HashSet<String>();
                for (int variant = 1; variant <= 3; variant++) {
                    assertTrue(DungeonDisplay.valid(role + "." + variant));
                    var path = ART.resolve("entity/expedition/" + type + "/" + role + "_" + variant + ".png");
                    var image = ImageIO.read(path.toFile());
                    assertEquals(64, image.getWidth());
                    assertEquals(type.equals("skeleton") ? 32 : 64, image.getHeight());
                    var colors = image.getRGB(8, 8, 8, 8, null, 0, 8);
                    for (int pixel : colors) assertEquals(255, pixel >>> 24);
                    faces.add(java.util.Arrays.toString(colors));
                    files.add(java.util.Arrays.toString(image.getRGB(0, 0, 64, image.getHeight(), null, 0, 64)));
                }
                assertEquals(3, faces.size(), type + "/" + role);
            }
            assertEquals(24, files.size());
        }
        var hud = ImageIO.read(ART.resolve("gui/expedition.png").toFile());
        assertEquals(64, hud.getWidth());
        assertEquals(32, hud.getHeight());
    }
}
