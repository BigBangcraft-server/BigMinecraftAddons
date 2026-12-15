package com.pedrodalben.bigminecraftaddons.dungeon;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class DungeonDisplayTest {
    private static final Path ART = Path.of(System.getProperty("expedition.art"));

    @Test
    void lighthouseCreaturesHaveCuboidsAndFourIndependentLenses() throws IOException {
        var root = ART.resolveSibling("models").resolve("item/expedition");
        for (String name : List.of("pavio", "nacar")) {
            var model = JsonParser.parseString(Files.readString(root.resolve(name + ".json"))).getAsJsonObject();
            assertTrue(model.getAsJsonObject("display").has("head"));
            var parts = model.getAsJsonArray("elements");
            assertTrue(parts.size() > 30);
            for (var part : parts) {
                var box = part.getAsJsonObject();
                for (int axis = 0; axis < 3; axis++) {
                    float lo = box.getAsJsonArray("from").get(axis).getAsFloat();
                    float hi = box.getAsJsonArray("to").get(axis).getAsFloat();
                    assertTrue(-16 <= lo && lo < hi && hi <= 32);
                }
                var faces = box.getAsJsonObject("faces");
                assertEquals(6, faces.size());
                for (var face : faces.entrySet()) {
                    String key = face.getValue().getAsJsonObject().get("texture").getAsString();
                    assertTrue(model.getAsJsonObject("textures").has(key.substring(1)), key);
                }
            }
        }
        for (int lit = 0; lit <= 4; lit++) {
            var model = JsonParser.parseString(Files.readString(root.resolve("nacar_" + lit + ".json"))).getAsJsonObject();
            assertEquals("bigminecraftaddons:item/expedition/nacar", model.get("parent").getAsString());
            for (int i = 0; i < 4; i++) {
                assertEquals(i < lit ? "minecraft:block/glowstone" : "minecraft:block/deepslate",
                        model.getAsJsonObject("textures").get("lens" + i).getAsString());
            }
        }
    }

    @Test
    void equipmentModelsHaveDistinctArtAndWearableLayers() throws IOException {
        var sprites = new HashSet<String>();
        var root = ART.resolveSibling("models").resolve("item/expedition");
        for (var name : List.of("espada", "curativo", "bussola", "pluma", "diario", "escudo",
                "elmo", "peitoral", "calcas", "botas", "medalha", "reliquia", "chave_caixa",
                "lente", "tonico", "provisoes", "coroa", "arco", "arco_1", "arco_2", "arco_3")) {
            var model = JsonParser.parseString(Files.readString(root.resolve(name + ".json"))).getAsJsonObject();
            var textures = model.getAsJsonObject("textures");
            String path = textures.get(textures.has("layer1") ? "layer1" : "layer0").getAsString();
            assertEquals("bigminecraftaddons:item/expedition/" + name, path);
            for (var texture : textures.entrySet()) {
                assertTrue(Files.isRegularFile(ART.resolve(texture.getValue().getAsString().split(":")[1] + ".png")));
            }
            var image = ImageIO.read(ART.resolve(path.split(":")[1] + ".png").toFile());
            assertEquals(128, image.getWidth());
            assertEquals(128, image.getHeight());
            int[] pixels = image.getRGB(0, 0, 128, 128, null, 0, 128);
            long filled = java.util.Arrays.stream(pixels).filter(x -> x >>> 24 == 255).count();
            assertTrue(filled > 1400 && filled < 14500, name);
            assertTrue(java.util.Arrays.stream(pixels).allMatch(p -> p == 0 || p >>> 24 == 255), name);
            assertTrue(java.util.Arrays.stream(pixels).distinct().count() > 512, name);
            assertTrue(sprites.add(java.util.Arrays.toString(pixels)), name);
        }
        assertNotEquals(Files.readString(root.resolve("escudo.json")), Files.readString(root.resolve("escudo_erguido.json")));
        for (var layer : List.of("farol_1", "farol_2", "farol_3", "vigia")) {
            var image = ImageIO.read(ART.resolve("models/armor/" + layer + ".png").toFile());
            assertEquals(256, image.getWidth());
            assertEquals(128, image.getHeight());
            if (layer.equals("farol_1") || layer.equals("vigia")) {
                for (int y = 46; y < 55; y++) {
                    for (int x = 38; x < 58; x++) {
                        assertEquals(0, image.getRGB(x, y) >>> 24, "Área dos olhos deve ficar aberta");
                    }
                }
            }
        }
    }

    @Test
    void bucklerMovesIntoGuardOnBothSides() throws IOException {
        var root = ART.resolveSibling("models/item/expedition");
        var idle = JsonParser.parseString(Files.readString(root.resolve("escudo.json"))).getAsJsonObject();
        var guard = JsonParser.parseString(Files.readString(root.resolve("escudo_erguido.json"))).getAsJsonObject();
        assertEquals("bigminecraftaddons:item/expedition/escudo", guard.get("parent").getAsString());
        assertFalse(guard.has("elements"));
        for (String hand : List.of("lefthand", "righthand")) {
            var first = "firstperson_" + hand;
            var third = "thirdperson_" + hand;
            var rest = idle.getAsJsonObject("display");
            var raised = guard.getAsJsonObject("display");
            assertTrue(raised.getAsJsonObject(first).getAsJsonArray("translation").get(1).getAsDouble()
                    > rest.getAsJsonObject(first).getAsJsonArray("translation").get(1).getAsDouble());
            assertTrue(raised.getAsJsonObject(third).getAsJsonArray("translation").get(0).getAsDouble()
                    < rest.getAsJsonObject(third).getAsJsonArray("translation").get(0).getAsDouble());
        }
    }

    @Test
    void swordKeepsTheGripAtTheHandAndPointsOutward() throws IOException {
        var path = ART.resolveSibling("models/item/expedition/espada.json");
        var model = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertFalse(model.has("parent"));
        for (String hand : List.of("lefthand", "righthand")) {
            var transform = model.getAsJsonObject("display").getAsJsonObject("thirdperson_" + hand);
            var rotation = transform.getAsJsonArray("rotation");
            var offset = transform.getAsJsonArray("translation");
            double yaw = Math.toRadians(rotation.get(1).getAsDouble());
            // The grip is on the Y axis, seven units below the model centre.
            // Vanilla mirrors both the offset and the rotation on the left.
            double roll = Math.toRadians(rotation.get(2).getAsDouble());
            double reach = 7 * transform.getAsJsonArray("scale").get(1).getAsDouble();
            double lateral = -Math.sin(roll) * Math.cos(yaw);
            assertTrue(lateral > 0);
            assertEquals(reach * lateral, offset.get(0).getAsDouble(), .05);
            assertEquals(reach * Math.cos(roll), offset.get(1).getAsDouble(), .05);
            assertEquals(reach * Math.sin(roll) * Math.sin(yaw), offset.get(2).getAsDouble(), .05);
            assertTrue(model.getAsJsonObject("display").has("firstperson_" + hand));
        }
    }

    @Test
    void trainerItemsHaveSolidGeometryAndAnimatedCores() throws IOException {
        var root = ART.resolveSibling("models/item/expedition");
        for (String name : List.of("espada", "escudo")) {
            var model = JsonParser.parseString(Files.readString(root.resolve(name + ".json"))).getAsJsonObject();
            var depths = new HashSet<Double>();
            boolean pulse = false;
            for (var part : model.getAsJsonArray("elements")) {
                var box = part.getAsJsonObject();
                for (int axis = 0; axis < 3; axis++) {
                    double low = box.getAsJsonArray("from").get(axis).getAsDouble();
                    double high = box.getAsJsonArray("to").get(axis).getAsDouble();
                    assertTrue(-16 <= low && low < high && high <= 32, name);
                    if (axis == 2) depths.add(high - low);
                }
                var faces = box.getAsJsonObject("faces");
                assertEquals(6, faces.size());
                for (var face : faces.entrySet()) {
                    String ref = face.getValue().getAsJsonObject().get("texture").getAsString();
                    assertTrue(model.getAsJsonObject("textures").has(ref.substring(1)), ref);
                    pulse |= ref.equals("#pulse");
                }
            }
            assertTrue(depths.size() >= 3 && pulse, name);
        }
        var pulse = ART.resolve("item/expedition/pulso.png");
        var image = ImageIO.read(pulse.toFile());
        assertEquals(8 * image.getWidth(), image.getHeight());
        assertTrue(Files.exists(Path.of(pulse + ".mcmeta")));
    }

    @Test
    void allRaisedDetailsCoverTheirModelFaces() throws IOException {
        var trim = ImageIO.read(ART.resolve("models/armor/farol_3.png").toFile());
        record Box(String part, int u, int v, int w, int h, int d) {}
        for (var box : List.of(new Box("cinto", 0, 11, 10, 1, 6),
                new Box("aba", 0, 0, 8, 1, 3), new Box("antena", 24, 0, 1, 3, 1),
                new Box("ponta", 24, 6, 1, 1, 1), new Box("cápsula", 30, 0, 2, 2, 2),
                new Box("asa interna", 40, 0, 2, 6, 1), new Box("asa central", 48, 0, 2, 5, 1),
                new Box("asa externa", 56, 0, 2, 3, 1))) {
            int x = box.u * 4;
            int y = box.v * 4;
            int[] sides = trim.getRGB(x, y + box.d * 4, (box.w + box.d) * 8, box.h * 4,
                    null, 0, (box.w + box.d) * 8);
            int[] caps = trim.getRGB(x + box.d * 4, y, box.w * 8, box.d * 4, null, 0, box.w * 8);
            assertTrue(java.util.Arrays.stream(sides).allMatch(p -> p >>> 24 == 255), box.part);
            assertTrue(java.util.Arrays.stream(caps).allMatch(p -> p >>> 24 == 255), box.part);
        }
    }

    @Test
    void lighthouseKeyModelUsesOurTransparentItemTexture() throws IOException {
        var model = ART.resolveSibling("models").resolve("item/chave_do_farol.json");
        var json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
        assertEquals("minecraft:item/generated", json.get("parent").getAsString());
        var sprite = json.getAsJsonObject("textures").get("layer0").getAsString();
        assertEquals("bigminecraftaddons:item/chave_do_farol", sprite);
        var key = ImageIO.read(ART.resolve(sprite.split(":")[1] + ".png").toFile());
        assertEquals(128, key.getWidth());
        assertEquals(128, key.getHeight());
        assertEquals(0, key.getRGB(0, 0) >>> 24);
        assertEquals(255, key.getRGB(88, 36) >>> 24);
        assertEquals(255, key.getRGB(24, 100) >>> 24);
    }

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
