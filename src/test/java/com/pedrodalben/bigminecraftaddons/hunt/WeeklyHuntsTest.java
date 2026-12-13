package com.pedrodalben.bigminecraftaddons.hunt;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WeeklyHuntsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void mondayInSaoPauloStartsNewRotation() {
        var midnight = Instant.parse("2026-12-14T03:00:00Z");
        long prior = HuntBoard.weekOf(midnight.minusSeconds(1));
        assertEquals(prior + 7, HuntBoard.weekOf(midnight));
        assertEquals(midnight, HuntBoard.resetsAt(prior));
    }

    @Test
    void selectionIsDeterministicAndOnlyUsesInstalledActivities() {
        var options = List.of(ice("ice"), ice("other"), raid());
        long week = HuntBoard.weekOf(Instant.parse("2026-12-14T03:00:00Z"));
        var today = HuntCatalog.rotate(options, week, hunt -> hunt.objective().kind() != WeeklyHunt.Kind.RAID_WIN);
        var repeat = HuntCatalog.rotate(options, week, hunt -> hunt.objective().kind() != WeeklyHunt.Kind.RAID_WIN);
        var next = HuntCatalog.rotate(options, week + 7, hunt -> hunt.objective().kind() != WeeklyHunt.Kind.RAID_WIN);
        assertEquals(today, repeat);
        assertEquals(1, today.entries().size());
        assertNotEquals(today.entries().getFirst().hunt().id(), next.entries().getFirst().hunt().id());
    }

    @Test
    void uniqueSpeciesAndRaidStarsMustMatchVerifiedResults() {
        var board = HuntCatalog.rotate(List.of(ice("ice"), raid()), 20436, ignored -> true);
        var wrongType = caught("pikachu", "electric");
        var first = caught("swinub", "ice");
        var second = caught("snover", "ice");
        assertSame(board, board.observe(wrongType));
        var one = board.observe(first);
        assertSame(one, one.observe(first));
        assertSame(one, one.observe(WeeklyHunt.Event.activity(WeeklyHunt.Kind.RAID_WIN, 4)));
        var ready = one.observe(second).observe(WeeklyHunt.Event.activity(WeeklyHunt.Kind.RAID_WIN, 5));
        assertTrue(ready.entries().stream().allMatch(HuntBoard.Entry::ready));
    }

    @Test
    void claimRejectsIncompleteExpiredRepeatedAndFailedDelivery() {
        var deliveries = new AtomicInteger();
        java.util.function.Predicate<WeeklyHunt.Reward> deliver = reward -> {
            deliveries.incrementAndGet();
            return true;
        };
        long week = 20436;
        var board = HuntCatalog.rotate(List.of(raid()), week, ignored -> true);
        assertSame(board, board.claim(week, week, "raid", deliver));
        var done = board.observe(WeeklyHunt.Event.activity(WeeklyHunt.Kind.RAID_WIN, 5));
        assertSame(done, done.claim(week - 7, week, "raid", deliver));
        assertSame(done, done.claim(week, week + 7, "raid", deliver));
        assertSame(done, done.claim(week, week, "unknown", deliver));
        assertSame(done, done.claim(week, week, "raid", ignored -> false));
        assertEquals(0, deliveries.get());
        var claimed = done.claim(week, week, "raid", deliver);
        var restored = HuntBoard.CODEC.parse(JsonOps.INSTANCE,
                HuntBoard.CODEC.encodeStart(JsonOps.INSTANCE, claimed).getOrThrow()).getOrThrow();
        assertSame(restored, restored.claim(week, week, "raid", deliver));
        assertEquals(1, deliveries.get());
    }

    @Test
    void configTradeoffsDoNotAllowInvalidFiltersOrUnregisteredRewards() {
        String json = """
                {"hunts":[{"id":"raid","name":"Vença a raid","difficulty":"epic","goal":1,
                "objective":{"kind":"raid_win","minimum_stars":5},
                "reward":{"item":"minecraft:diamond","count":1}}]}
                """;
        assertEquals(1, HuntCatalog.decode(json).size());
        for (String invalid : List.of(json.replace("minecraft:diamond", "missing:item"),
                json.replace("raid_win", "capture"), json.replace("\"count\":1", "\"count\":65"),
                json.replace("\"raid\"", "\"../raid\""))) {
            assertThrows(IllegalArgumentException.class, () -> HuntCatalog.decode(invalid));
        }
    }

    @Test
    void cashAttemptChangesOnlyAfterConfirmedRejectionAndCannotBeClaimedAgain() {
        var reward = new WeeklyHunt.Reward(Optional.empty(), 1, Optional.empty(), 2500);
        var hunt = new WeeklyHunt("coins", "Coins", WeeklyHunt.Difficulty.LEGENDARY, 1, raid().objective(), reward);
        long week = 20436;
        var board = HuntCatalog.rotate(List.of(hunt), week, ignored -> true)
                .observe(WeeklyHunt.Event.activity(WeeklyHunt.Kind.RAID_WIN, 5));
        assertNull(board.pending(week, week + 7, "coins"));
        assertSame(board, board.confirmCoins(week, "coins", 0, HuntEconomy.Result.UNKNOWN));
        assertSame(board, board.confirmCoins(week, "other", 0, HuntEconomy.Result.CREDITED));
        var retry = board.confirmCoins(week, "coins", 0, HuntEconomy.Result.REJECTED);
        assertEquals(1, retry.entries().getFirst().coinAttempt());
        assertSame(retry, retry.confirmCoins(week, "coins", 0, HuntEconomy.Result.CREDITED));
        var claimed = retry.confirmCoins(week, "coins", 1, HuntEconomy.Result.CREDITED);
        assertTrue(claimed.entries().getFirst().claimed());
        assertSame(claimed, claimed.confirmCoins(week, "coins", 1, HuntEconomy.Result.CREDITED));
    }

    @Test
    void receiptRequiresTheCorrectPlayerReferenceAndActualCredit() {
        var player = UUID.randomUUID();
        var key = HuntEconomy.key(20436, "magikarp", player, 0);
        var amount = BigDecimal.valueOf(2500);
        var balance = BigDecimal.valueOf(50);
        var receipt = new HuntEconomy.Receipt(UUID.randomUUID(), player, amount, "COMPLETED", balance, balance.add(amount),
                key, "money", "bigminecraftaddons", key);
        assertEquals(HuntEconomy.Result.CREDITED, receipt.verify(player, amount, key));
        assertEquals(HuntEconomy.Result.UNKNOWN, receipt.verify(UUID.randomUUID(), amount, key));
        assertEquals(HuntEconomy.Result.UNKNOWN, receipt.verify(player, amount, key + "/replay"));
        assertEquals(HuntEconomy.Result.UNKNOWN, receipt.verify(player, BigDecimal.ONE, key));
        var inconsistent = new HuntEconomy.Receipt(UUID.randomUUID(), player, amount, "COMPLETED", balance, balance,
                key, "money", "bigminecraftaddons", key);
        assertEquals(HuntEconomy.Result.UNKNOWN, inconsistent.verify(player, amount, key));
    }

    @Test
    void huntPrizesAcceptOnlyOneKindAtATime() {
        var base = """
                {"hunts":[{"id":"p","name":"Pesquisa","difficulty":"rare","goal":1,
                "objective":{"kind":"capture"},"reward":
                """;
        assertEquals("Moldura", HuntCatalog.decode(base + "{\"cosmetic\":\"Moldura\"}}]}").getFirst().reward().cosmetic().orElseThrow());
        assertEquals(2500, HuntCatalog.decode(base + "{\"coins\":2500}}]}").getFirst().reward().coins());
        assertThrows(IllegalArgumentException.class, () -> HuntCatalog.decode(base + "{\"coins\":0}}]}"));
        assertThrows(IllegalArgumentException.class, () ->
                HuntCatalog.decode(base + "{\"coins\":2500,\"item\":\"minecraft:diamond\"}}]}"));
    }

    private static WeeklyHunt.Event caught(String path, String type) {
        return new WeeklyHunt.Event(WeeklyHunt.Kind.CAPTURE, ResourceLocation.fromNamespaceAndPath("cobblemon", path),
                Set.of(type), false, 1f, 2, 0);
    }

    private static WeeklyHunt ice(String id) {
        return new WeeklyHunt(id, id, WeeklyHunt.Difficulty.RARE, 2,
                new WeeklyHunt.Objective(WeeklyHunt.Kind.CAPTURE, Optional.empty(), Optional.of("ice"),
                        false, 0, 0, 0, true), reward());
    }

    private static WeeklyHunt raid() {
        return new WeeklyHunt("raid", "Raid", WeeklyHunt.Difficulty.LEGENDARY, 1,
                new WeeklyHunt.Objective(WeeklyHunt.Kind.RAID_WIN, Optional.empty(), Optional.empty(),
                        false, 0, 0, 5, false), reward());
    }

    private static WeeklyHunt.Reward reward() {
        return new WeeklyHunt.Reward(ResourceLocation.withDefaultNamespace("diamond"), 1);
    }
}
