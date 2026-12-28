package com.pedrodalben.bigminecraftaddons.item;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class FieldItemsTest {
    private static final List<String> ITEMS = List.of("energetico", "globo_de_neve", "caixa_misteriosa",
            "incenso_pokemon", "amuleto_da_sorte", "radar_pokemon", "bussola_de_raids", "extrator_de_iv",
            "ticket_de_expedicao", "passe_de_pesca");

    @Test
    void incenseBoostsOnlyTheSelectedSpawnTypeWithinItsLifetimeAndWorld() {
        var overworld = ResourceLocation.withDefaultNamespace("overworld");
        var incense = new FieldTools.Incense("ice", overworld, 1000);
        assertTrue(incense.applies(overworld, 999));
        assertFalse(incense.applies(overworld, 1000));
        assertFalse(incense.applies(ResourceLocation.withDefaultNamespace("the_end"), 999));
        assertEquals(15f, incense.weight(10f, "Ice"));
        assertEquals(10f, incense.weight(10f, "Water"));
        assertEquals(0f, incense.weight(0f, "Ice"));
    }

    @Test
    void rewardRollCoversThePoolAndRejectsOutOfRangeReplays() {
        int[] counts = new int[MysteryLoot.LEGACY.entries.size()];
        for (int i = 0; i < MysteryLoot.LEGACY.total; i++) counts[MysteryLoot.LEGACY.entries.indexOf(MysteryLoot.LEGACY.pick(i))]++;
        assertArrayEquals(new int[]{50, 30, 15, 5}, counts);
        assertThrows(IllegalArgumentException.class, () -> MysteryLoot.LEGACY.pick(-1));
        assertThrows(IllegalArgumentException.class, () -> MysteryLoot.LEGACY.pick(MysteryLoot.LEGACY.total));
    }

    @Test
    void amuletHasABoundedBonusAndOnlyChangesEligibleClaims() {
        assertEquals(8, FieldPreferences.bonusCount(false, 8));
        assertEquals(1, FieldPreferences.bonusCount(true, 1));
        assertEquals(10, FieldPreferences.bonusCount(true, 8));
        assertEquals(64, FieldPreferences.bonusCount(true, 63));
        assertEquals(64, FieldPreferences.bonusCount(true, 64));
    }

    @Test
    void aFishingPermitOnlyAffectsTheConfiguredWorldAndArea() {
        var zone = new FieldOptions.FishingZone(ResourceLocation.withDefaultNamespace("overworld"),
                new BlockPos(-4, 50, -4), new BlockPos(4, 70, 4));
        assertTrue(zone.contains(ResourceLocation.withDefaultNamespace("overworld"), new BlockPos(4, 70, 4)));
        assertFalse(zone.contains(ResourceLocation.withDefaultNamespace("overworld"), new BlockPos(5, 70, 4)));
        assertFalse(zone.contains(ResourceLocation.withDefaultNamespace("the_nether"), new BlockPos(4, 70, 4)));
        assertTrue(FieldOptions.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"fishing_zone":{"dimension":"minecraft:overworld","from":[0,1,0],"to":[513,70,3]}}
                """)).error().isPresent());
    }

    @Test
    void tenItemsHaveSmallTexturesAndUseAnimationOverrides() throws Exception {
        for (var id : ITEMS) {
            String assets = "/assets/bigminecraftaddons/";
            for (var suffix : List.of("", "_uso")) {
                try (var image = getClass().getResourceAsStream(assets + "textures/item/" + id + suffix + ".png")) {
                    assertNotNull(image, id + suffix);
                    var art = ImageIO.read(image);
                    assertEquals(16, art.getWidth());
                    assertEquals(16, art.getHeight());
                    assertTrue(art.getColorModel().hasAlpha());
                }
            }
            try (var reader = new InputStreamReader(getClass().getResourceAsStream(assets + "models/item/" + id + ".json"),
                    StandardCharsets.UTF_8)) {
                var model = JsonParser.parseReader(reader).getAsJsonObject();
                assertEquals("bigminecraftaddons:item/" + id + "_uso", model.getAsJsonArray("overrides")
                        .get(0).getAsJsonObject().get("model").getAsString());
            }
        }
    }
}
