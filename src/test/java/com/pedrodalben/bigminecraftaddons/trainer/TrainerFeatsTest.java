package com.pedrodalben.bigminecraftaddons.trainer;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class TrainerFeatsTest {
    @Test
    void anEarnedTitleSurvivesRaisedThresholdsAndSerialization() throws Exception {
        var earned = TrainerProfile.EMPTY.remember("shiny").equip("shiny");
        var saved = TrainerProfile.CODEC.encodeStart(JsonOps.INSTANCE, earned).getOrThrow();
        var restored = TrainerProfile.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        var catalog = AchievementCatalog.defaults();
        assertEquals("Caçador de Shiny", catalog.equipped(restored).title());
        assertSame(restored, restored.remember("shiny"));
    }

    @Test
    void winsRequireOneSharedTypeAndProgressStaysSeparateByType() {
        var electricAndFlying = Set.of("electric", "flying");
        var flying = Set.of("flying");
        var electric = Set.of("electric");
        var progress = TrainerFeats.EMPTY.wonWith(List.of(electricAndFlying, flying));
        assertEquals(1, progress.strongestType());
        assertSame(progress, progress.wonWith(List.of(flying, electric)));
        assertSame(progress, progress.wonWith(List.of()));
        var differentType = progress.wonWith(List.of(electricAndFlying, electric));
        assertEquals(1, differentType.strongestType());
        assertEquals(2, differentType.wonWith(List.of(flying, flying)).strongestType());
    }

    @Test
    void authoritativeMilestonesRemainUnlockedAfterTheSeasonOrTeamChanges() throws Exception {
        var catalog = AchievementCatalog.defaults();
        var training = TrainerFeats.EMPTY.reconcile(6, 4, 10, 3, 100_000);
        assertEquals(training, training.reconcile(1, 1, 0, 0, 12));
        var profile = TrainerProfile.EMPTY.feats(training);
        var unlocked = catalog.entries().stream().filter(a -> a.unlocked(profile)).map(AchievementCatalog.Definition::id).toList();
        assertTrue(unlocked.containsAll(List.of("monocromatico", "explorador", "invencivel", "magnata", "veterano")));
        assertFalse(unlocked.contains("especialista"));
    }

    @Test
    void lockedRewardCannotBeClaimedAndReceiptSurvivesReload() throws Exception {
        var achievement = AchievementCatalog.defaults().entries().stream().filter(entry -> entry.id().equals("shiny"))
                .findFirst().orElseThrow();
        assertSame(TrainerProfile.EMPTY, TrainerProfile.EMPTY.prepareClaim(achievement));
        var ready = TrainerProfile.EMPTY.record(new TrainerActivity(TrainerActivity.Kind.CAPTURE, java.util.UUID.randomUUID(),
                ResourceLocation.parse("cobblemon:eevee"), true));
        var claimed = ready.prepareClaim(achievement);
        assertTrue(claimed.claimed().contains("shiny"));
        var data = TrainerProfile.CODEC.encodeStart(JsonOps.INSTANCE, claimed).getOrThrow();
        var loaded = TrainerProfile.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertSame(loaded, loaded.prepareClaim(achievement));
    }

    @Test
    void rewardConfigurationsRejectMultiplePayoutsAndInvalidCounts() {
        var prefix = """
                {"achievements":[{"id":"test","name":"Test","title":"Test","metric":"captures","goal":1,"reward":
                """;
        assertThrows(IllegalArgumentException.class, () ->
                AchievementCatalog.decode(prefix + "{\"item\":\"minecraft:diamond\",\"cosmetic\":\"A\"}}]}"));
        assertThrows(IllegalArgumentException.class, () ->
                AchievementCatalog.decode(prefix + "{\"item\":\"minecraft:diamond\",\"count\":65}}]}"));
    }
}
