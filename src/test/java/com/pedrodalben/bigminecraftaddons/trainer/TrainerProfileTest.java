package com.pedrodalben.bigminecraftaddons.trainer;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class TrainerProfileTest {
    @Test
    void ownerHasAccessButOtherPlayersNeedExplicitConsent() {
        var owner = UUID.randomUUID();
        var other = UUID.randomUUID();
        assertTrue(TrainerProfile.EMPTY.canView(owner, owner));
        assertFalse(TrainerProfile.EMPTY.canView(other, owner));
        assertTrue(TrainerProfile.EMPTY.toggleVisibility().canView(other, owner));
        assertFalse(TrainerProfile.EMPTY.toggleVisibility().toggleVisibility().canView(other, owner));
    }

    @Test
    void captureReplayCannotGrantProgressAndSpeciesCountDistinct() {
        var pikachu = ResourceLocation.parse("cobblemon:pikachu");
        var catchShiny = new TrainerActivity(TrainerActivity.Kind.CAPTURE, UUID.randomUUID(), pikachu, true);
        var catchNormal = new TrainerActivity(TrainerActivity.Kind.CAPTURE, UUID.randomUUID(), pikachu, false);
        var first = TrainerProfile.EMPTY.record(catchShiny);
        assertSame(first, first.record(catchShiny));
        var second = first.record(catchNormal);
        assertEquals(2, second.activity().count(TrainerActivity.Kind.CAPTURE));
        assertEquals(1, second.activity().count(TrainerActivity.Kind.SHINY));
        assertEquals(1, second.activity().species().size());
    }

    @Test
    void reconnectRestoresPrivacyFavoriteAndReplayWindow() {
        var player = UUID.randomUUID();
        var win = new TrainerActivity(TrainerActivity.Kind.VICTORY, UUID.randomUUID(), null, false);
        var profile = TrainerProfile.EMPTY.record(win).favorite(java.util.Optional.of(player)).equip("batalhas");
        var json = TrainerProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
        var restored = TrainerProfile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(profile, restored);
        assertSame(restored, restored.record(win));
        assertFalse(restored.visible());
    }

    @Test
    void titlesOnlyAppearWithTheirAchievementAndConfiguredThreshold() throws IOException {
        var catalog = AchievementCatalog.defaults();
        var pretending = TrainerProfile.EMPTY.equip("shiny");
        assertNull(catalog.equipped(pretending));
        var capture = new TrainerActivity(TrainerActivity.Kind.CAPTURE, UUID.randomUUID(),
                ResourceLocation.parse("cobblemon:eevee"), true);
        assertEquals("Caçador de Shiny", catalog.equipped(pretending.record(capture)).title());
        assertNull(catalog.equipped(pretending.record(capture).equip("unknown")));
    }

    @Test
    void duplicateAndInvalidAchievementDefinitionsAreRejected() {
        var valid = """
                {"id":"test","name":"Test","title":"Test title","metric":"victories","goal":3}
                """;
        assertThrows(IllegalArgumentException.class,
                () -> AchievementCatalog.decode("{\"achievements\":[" + valid + "," + valid + "]}"));
        assertThrows(IllegalArgumentException.class,
                () -> AchievementCatalog.decode("{\"achievements\":[" + valid.replace("\"goal\":3", "\"goal\":-3") + "]}"));
        assertThrows(IllegalArgumentException.class,
                () -> AchievementCatalog.decode("{\"achievements\":[" + valid.replace("\"test\"", "\"../test\"") + "]}"));
    }
}
