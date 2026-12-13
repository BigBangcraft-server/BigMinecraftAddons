package com.pedrodalben.bigminecraftaddons.season;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeasonProgressionTest {
    private static final Instant START = Instant.parse("2026-12-13T03:00:00Z");
    private static final Instant END = Instant.parse("2027-01-07T03:00:00Z");
    private static final Instant CLAIM_END = Instant.parse("2027-01-14T03:00:00Z");

    @Test
    void extraTrackUsesTheSameXpWithIndependentClaimsAndAnimation() {
        var window = new SeasonPlan.Window(START, END, END.plusSeconds(60));
        var stage = new SeasonPlan.Stage(100, java.util.Optional.empty(), 1, java.util.Optional.of("Aurora"));
        var waiting = PlayerSeasonState.EMPTY.update("passe", false, new PlayerSeasonState.Progress(90, 0), null);
        assertSame(waiting, waiting.prepareClaim("passe", false, true, window, START, 0, stage, true));
        var ready = waiting.update("passe", false, new PlayerSeasonState.Progress(100, 0), null);
        var view = ready.at("passe", false).view(1L, false);
        assertEquals(1L, view.unseen(0, 1, 1, true));
        var claimed = ready.prepareClaim("passe", false, true, window, END, 0, stage, true);
        assertTrue(claimed.at("passe", false).claimed(0, true));
        assertFalse(claimed.at("passe", false).claimed(0));
        assertEquals(100, claimed.at("passe", false).xp());
        assertTrue(claimed.cosmetics().contains("Aurora"));
        assertSame(claimed, claimed.prepareClaim("passe", false, true, window, END, 0, stage, true));
        assertSame(ready, ready.prepareClaim("passe", false, true, window, END.plusSeconds(60), 0, stage, true));
        var data = PlayerSeasonState.CODEC.encodeStart(JsonOps.INSTANCE, claimed).getOrThrow();
        assertTrue(PlayerSeasonState.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow().at("passe", false).claimed(0, true));
    }

    @Test
    void animationOnlyMarksUnseenUnlockedRewardsOnTheDisplayedPage() {
        var progress = new PlayerSeasonState.Progress(100, 1L);
        long firstPage = progress.unseen(0, 25, 27, false);
        assertEquals((1L << 25) - 2, firstPage);
        var opened = progress.view(firstPage, false);
        assertEquals(0, opened.unseen(0, 25, 27, false));
        assertEquals(3L << 25, opened.unseen(25, 50, 27, false));
        assertEquals(1L, opened.claimed());
        assertEquals(0, opened.unseen(25, 51, 30, false));
        assertEquals(opened.viewed(), opened.withXp(150).viewed());
    }

    @Test
    void globalEligibilityRequiresPersonalContributionAndTeamMilestone() {
        var own = UUID.randomUUID();
        var other = UUID.randomUUID();
        var contributions = new CommunityProgress();
        for (int i = 0; i < 4; i++) contributions.contribute(other);
        assertFalse(contributions.eligible(own, 4, 1));
        contributions.contribute(own);
        assertTrue(contributions.eligible(own, 5, 1));
        assertFalse(contributions.eligible(own, 5, 2));
        assertFalse(contributions.eligible(own, 6, 1));
        assertEquals(2, contributions.place(own));
        assertEquals(0, contributions.place(UUID.randomUUID()));
        var saved = CommunityProgress.CODEC.encodeStart(JsonOps.INSTANCE, contributions).getOrThrow();
        assertEquals(5, CommunityProgress.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().total());
    }

    @Test
    void claimingWindowPreventsEarlyAndExpiredClaimsAndRetainsOldUnlocks() {
        var period = new SeasonPlan.Window(START, END, CLAIM_END);
        assertFalse(period.scoring(END));
        assertTrue(period.claiming(END));
        var state = PlayerSeasonState.EMPTY.update("pass", false, new PlayerSeasonState.Progress(150, 0), null);
        var cosmetic = new SeasonPlan.Stage(100, Optional.empty(), 1, Optional.of("Floco"));
        assertSame(state, state.prepareClaim("pass", false, period, START.minusMillis(1), 0, cosmetic, true));
        assertSame(state, state.prepareClaim("pass", false, period, CLAIM_END, 0, cosmetic, true));
        assertSame(state, state.prepareClaim("pass", false, period, END, 0, cosmetic, false));
        assertSame(state, state.prepareClaim("different-pass", false, period, END, 0, cosmetic, true));
        var claimed = state.prepareClaim("pass", false, period, END, 0, cosmetic, true);
        assertTrue(claimed.at("pass", false).claimed(0));
        assertTrue(claimed.cosmetics().contains("Floco"));
        assertSame(claimed, claimed.prepareClaim("pass", false, period, END, 0, cosmetic, true));
        assertFalse(claimed.at("pass", true).claimed(0));
    }

    @Test
    void claimOfLevelFiftyStaysUniqueAfterSerialization() {
        var period = new SeasonPlan.Window(START, END, CLAIM_END);
        var cosmetic = new SeasonPlan.Stage(5000, Optional.empty(), 1, Optional.of("Inverno"));
        var state = PlayerSeasonState.EMPTY.update("pass", false, new PlayerSeasonState.Progress(5000, 0), null);
        var claimed = state.prepareClaim("pass", false, period, END, 49, cosmetic, true);
        var saved = PlayerSeasonState.CODEC.encodeStart(JsonOps.INSTANCE, claimed).getOrThrow();
        var restored = PlayerSeasonState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertTrue(restored.at("pass", false).claimed(49));
        assertFalse(restored.at("pass", false).claimed(17));
        assertSame(restored, restored.prepareClaim("pass", false, period, END, 49, cosmetic, true));
    }

    @Test
    void onlyEarnedCosmeticsCanChangeTheProfileAppearance() {
        var state = PlayerSeasonState.EMPTY.update("passe", false, new PlayerSeasonState.Progress(100, 1), "Floco");
        assertSame(state, state.equip("Cosmético não conquistado", true));
        var frame = state.equip("Floco", true);
        assertEquals(Optional.of("Floco"), frame.frame());
        assertEquals(Optional.empty(), frame.backdrop());
        var backdrop = frame.equip("Floco", false);
        assertEquals(Optional.of("Floco"), backdrop.backdrop());
        assertEquals(Optional.empty(), backdrop.equip("Floco", true).frame());
        assertEquals(Optional.of("Floco"), backdrop.equip("Floco", true).backdrop());
    }

    @Test
    void defaultConfigHasFiftyOrderedLevelsAndFourCommunityMilestones() throws Exception {
        try (var file = new InputStreamReader(getClass().getResourceAsStream("/data/bigminecraftaddons/season_defaults.json"),
                StandardCharsets.UTF_8)) {
            var plan = SeasonPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(file)).getOrThrow();
            assertEquals(50, plan.passes().getFirst().levels().size());
            assertEquals(4, plan.community().getFirst().stages().size());
            var levels = new ArrayList<>(plan.passes().getFirst().levels());
            levels.add(levels.getLast());
            assertFalse(SeasonPlan.ordered(levels));
        }
    }
}
