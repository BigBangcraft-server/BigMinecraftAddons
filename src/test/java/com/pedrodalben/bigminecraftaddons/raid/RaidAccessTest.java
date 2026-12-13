package com.pedrodalben.bigminecraftaddons.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.necro.raid.dens.common.data.raid.RaidTier;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RaidAccessTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everyNativeTierMatchesItsStarsAndHasItsOwnAssets() throws IOException {
        assertEquals(7, RaidTier.values().length);
        for (RaidTier tier : RaidTier.values()) {
            int number = RaidAccess.tierNumber(tier);
            assertEquals(tier.getStars().length(), number);
            String id = "raid_key_" + number;
            String path = "/assets/bigminecraftaddons/";
            try (var in = getClass().getResourceAsStream(path + "models/item/" + id + ".json")) {
                assertNotNull(in);
                var model = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals("bigminecraftaddons:item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString());
            }
            var sheet = ImageIO.read(getClass().getResource(path + "textures/item/" + id + ".png"));
            assertEquals(32, sheet.getWidth());
            assertEquals(0, sheet.getHeight() % sheet.getWidth());
            assertNotNull(getClass().getResource(path + "textures/item/" + id + ".png.mcmeta"));
            assertNull(getClass().getResource("/data/bigminecraftaddons/recipe/" + id + ".json"));
        }
    }

    @Test
    void aPendingRequestIsNotPaymentAndNeitherTransfersToAnotherDen() {
        var den = UUID.randomUUID();
        var other = UUID.randomUUID();
        var pending = new RaidAccess.Visit(den, false);
        var admitted = new RaidAccess.Visit(den, true);
        assertTrue(pending.requested(den));
        assertFalse(pending.requested(other));
        assertFalse(pending.admitted(den));
        assertFalse(admitted.requested(den));
        assertTrue(admitted.admitted(den));
        assertFalse(admitted.admitted(other));
    }

    @Test
    void ignoresEmptyStacksOtherItemsAndRenames() {
        var impostor = new ItemStack(Items.STICK);
        impostor.set(DataComponents.CUSTOM_NAME, Items.TRIPWIRE_HOOK.getDescription());
        var spent = new ItemStack(Items.TRIPWIRE_HOOK, 0);
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, spent, spent, Items.TRIPWIRE_HOOK));
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, impostor, impostor, Items.TRIPWIRE_HOOK));
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, ItemStack.EMPTY, ItemStack.EMPTY, Items.TRIPWIRE_HOOK));
    }

    @Test
    void onlyTheExactMainHandStackCanStartAnEntryAndCheckingDoesNotSpendIt() {
        var held = new ItemStack(Items.TRIPWIRE_HOOK, 2);
        var spare = held.copy();
        assertFalse(RaidAccess.matches(InteractionHand.OFF_HAND, held, held, Items.TRIPWIRE_HOOK));
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, spare, held, Items.TRIPWIRE_HOOK));
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, held, ItemStack.EMPTY, Items.TRIPWIRE_HOOK));
        assertFalse(RaidAccess.matches(InteractionHand.MAIN_HAND, held, held, Items.TRIAL_KEY));
        assertTrue(RaidAccess.matches(InteractionHand.MAIN_HAND, held, held, Items.TRIPWIRE_HOOK));
        assertEquals(2, held.getCount());
    }

    @Test
    void directBossClickIsShortLivedAndTiedToOneRaid() {
        var raid = UUID.randomUUID();
        var click = new RaidAccess.BossClick(raid, 100);
        assertTrue(click.valid(raid, 100));
        assertTrue(click.valid(raid, 399));
        assertFalse(click.valid(raid, 400));
        assertFalse(click.valid(UUID.randomUUID(), 100));
    }
}
