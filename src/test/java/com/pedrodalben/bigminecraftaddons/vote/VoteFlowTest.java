package com.pedrodalben.bigminecraftaddons.vote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VoteFlowTest {
    private static final Gson JSON = new Gson();
    private static final Instant START = Instant.parse("2026-12-27T14:00:00Z");
    private static final Clock CLOCK = Clock.fixed(START, ZoneOffset.UTC);
    private static final UUID PLAYER = UUID.fromString("b39480be-6c78-4b83-8a57-f2fb00d8cbee");
    private static final UUID DIFFERENT_PLAYER = UUID.fromString("1a6fe9a1-5ff4-415b-9f14-f2ea67402c27");
    private static final String NAME = "FixtureVoter";
    private static final byte[] KEY = "lab-fixture-1-not-an-external-secret".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] OTHER_KEY = "lab-fixture-2-not-an-external-secret".getBytes(StandardCharsets.US_ASCII);
    private static final URI URL = URI.create("https://example.invalid/vote");
    private static final VoteConfig.Site ROLLING = new VoteConfig.Site(
            "first", "Primeiro", "Fixture", URL, 8, null, Set.of("fixturetester"), Set.of("Fixture-Test"), false, KEY);
    private static final VoteConfig.Site DAILY = new VoteConfig.Site(
            "daily", "Diário", "FixtureDaily", URL, 0, ZoneId.of("Europe/Copenhagen"),
            Set.of("dailytester"), Set.of(), false, OTHER_KEY);

    @TempDir
    Path root;

    @Test
    void onlyAnAcceptedVoteNotifiesItsBoundAccount() throws Exception {
        var notified = new java.util.ArrayList<UUID>();
        try (var ledger = new VoteLedger(root.resolve("callbacks"), CLOCK)) {
            assertTrue(ledger.bind(PLAYER, NAME));
            var vote = new VoteLedger.Vote(ROLLING.service(), NAME, null, START.toEpochMilli(), "notice-test");
            var draw = (java.util.function.Supplier<VoteConfig.Prize>) () -> VoteConfig.Prize.DUNGEON_TICKET;
            assertEquals(VoteLedger.Outcome.ACCEPTED, ledger.accept(ROLLING, vote, draw, notified::add));
            assertEquals(VoteLedger.Outcome.DUPLICATE, ledger.accept(ROLLING, vote, draw, notified::add));
            var unknown = new VoteLedger.Vote(ROLLING.service(), "Unknown", null, START.toEpochMilli(), "unknown");
            assertEquals(VoteLedger.Outcome.UNLINKED, ledger.accept(ROLLING, unknown, draw, notified::add));
            assertEquals(List.of(PLAYER), notified);
        }
        try (var ledger = new VoteLedger(root.resolve("callbacks"), CLOCK)) {
            assertEquals(1, ledger.account(PLAYER).entries().size());
        }
    }

    @Test
    void publicLinksAndMinecraftMpHaveNoVotifierListenerOrTokenReuse() throws Exception {
        String settings = """
                {"enabled":false,"menuOnly":true,"publicLinks":true,"minecraftMpApi":%s,
                 "sites":[{"id":"minecraftmp","name":"Minecraft-MP","enabled":false,
                           "url":"https://minecraft-mp.com/server/369045/vote/"}],
                 "rewards":[{"prize":"DUNGEON_TICKET","weight":1}]}
                """;
        Path file = root.resolve("votes.json");
        Files.writeString(file, settings.formatted(false));
        var links = VoteConfig.load(root);
        assertTrue(links.menuOnly());
        assertTrue(links.sites().isEmpty());
        assertNull(links.listen());
        assertNull(links.minecraftMp());
        assertEquals("minecraft-mp.com", links.menuSites().getFirst().url().getHost());
        Files.writeString(file, settings.formatted(true));
        assertThrows(IOException.class, () -> VoteConfig.load(root));
        Path tokens = Files.createDirectory(root.resolve("tokens"));
        Path key = tokens.resolve("minecraftmp-api.secret");
        Files.writeString(key, "fixture-only-no-external-network-00000000");
        Files.setPosixFilePermissions(key, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        var api = VoteConfig.load(root);
        assertNotNull(api.minecraftMp());
        assertTrue(api.sites().isEmpty());
        assertNull(api.listen());
        assertEquals(VoteConfig.Prize.DUNGEON_TICKET, api.draw());
        Files.writeString(file, settings.formatted(false).replace("https://", "http://"));
        assertThrows(IOException.class, () -> VoteConfig.load(root));
    }

    @Test
    void minecraftMpAndVerifiedVotifierCanShareTheLedgerAndMenu() throws Exception {
        Path tokens = Files.createDirectory(root.resolve("tokens"));
        var mode = java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        Files.write(Files.createFile(tokens.resolve("minecraftmp-api.secret"), mode), OTHER_KEY);
        Files.write(Files.createFile(tokens.resolve("minevotes.secret"), mode), KEY);
        var file = root.resolve("votes.json");
        Files.writeString(file, """
                {"enabled":true,"menuOnly":false,"publicLinks":true,"minecraftMpApi":true,
                 "bind":"127.0.0.1","port":18192,
                 "sites":[
                   {"id":"minevotes","name":"MineVotes","service":"Fixture","url":"https://fixture.example/vote",
                    "enabled":true,"rollingHours":8,"testIdentityVerified":true,"signedTestFlag":true},
                   {"id":"minecraftmp","name":"Minecraft-MP","enabled":false,
                    "url":"https://minecraft-mp.com/server/369045/vote/"},
                   {"id":"ceugg","name":"ceu.gg","enabled":false,"url":"https://www.ceu.gg/c/bigmoncraft/vote"}],
                 "rewards":[{"prize":"DUNGEON_TICKET","weight":1}]}
                """);

        var config = VoteConfig.load(root);
        assertFalse(config.menuOnly());
        assertNotNull(config.minecraftMp());
        assertEquals(List.of("minecraftmp", "ceugg"), config.menuSites().stream().map(VoteConfig.MenuSite::id).toList());
        assertEquals(java.util.Set.of("minevotes"), config.sites().keySet());
        try (var ledger = new VoteLedger(root.resolve("mixed-ledger"), CLOCK)) {
            assertTrue(ledger.bind(PLAYER, NAME));
            assertTrue(ledger.recordMinecraftMp(PLAYER, NAME, "1234567890", config::draw));
            var site = config.sites().get("minevotes");
            var vote = new VoteLedger.Vote(site.service(), NAME, PLAYER, START.toEpochMilli(), "fixture-vote");
            assertEquals(VoteLedger.Outcome.ACCEPTED, ledger.accept(site, vote, config::draw));
            assertEquals(VoteLedger.Outcome.DUPLICATE, ledger.accept(site, vote, config::draw));
            assertEquals(2, ledger.account(PLAYER).entries().size());
        }
        Files.write(tokens.resolve("minevotes.secret"), OTHER_KEY);
        assertThrows(IOException.class, () -> VoteConfig.load(root));
    }

    @Test
    void minecraftMpMatchesOpaqueEventAndDoesNotPayAgainAcrossRestart() throws Exception {
        String body = """
                {"votes":[{"nickname":"FixtureVoter","claimed":"0","timestamp":"1798392346"},
                          {"nickname":"OtherVoter","claimed":"0","timestamp":"123"}]}
                """;
        String event = MinecraftMp.event(body, "fixturevoter");
        assertEquals("1798392346", event);
        assertNull(MinecraftMp.event(body, "Unknown"));
        assertNull(MinecraftMp.event(body.replace("FixtureVoter", "OtherVoter"), "OtherVoter"));
        assertNull(MinecraftMp.event(body.replace("\"claimed\":\"0\"", "\"claimed\":\"1\""), "FixtureVoter"));
        var path = root.resolve("mp");
        var reward = (java.util.function.Supplier<VoteConfig.Prize>) () -> VoteConfig.Prize.DUNGEON_TICKET;
        UUID receipt;
        try (var ledger = new VoteLedger(path, CLOCK)) {
            assertTrue(ledger.bind(PLAYER, NAME));
            assertFalse(ledger.recordMinecraftMp(DIFFERENT_PLAYER, NAME, event, reward));
            assertTrue(ledger.recordMinecraftMp(PLAYER, NAME, event, reward));
            assertFalse(ledger.recordMinecraftMp(PLAYER, NAME, "12345", reward));
            receipt = ledger.account(PLAYER).entries().getFirst().receipt();
        }
        try (var ledger = new VoteLedger(path, Clock.fixed(START.plus(Duration.ofHours(25)), ZoneOffset.UTC))) {
            assertFalse(ledger.recordMinecraftMp(PLAYER, NAME, event, reward));
            assertEquals(receipt, ledger.account(PLAYER).entries().getFirst().receipt());
            assertTrue(ledger.recordMinecraftMp(PLAYER, NAME, "12346", reward));
        }
    }

    @Test
    void signedOfflineVotesPersistWithOneRewardAndNoProviderMutations() throws Exception {
        var path = root.resolve("ledger");
        var config = new VoteConfig(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0),
                Map.of(ROLLING.id(), ROLLING, DAILY.id(), DAILY),
                List.of(new VoteConfig.Weighted(VoteConfig.Prize.DUNGEON_TICKET, 1)), List.of());
        UUID receipt;
        var notifiedSites = new java.util.concurrent.ConcurrentLinkedQueue<String>();
        try (var ledger = new VoteLedger(path, CLOCK);
             var listener = new VoteReceiver(config, ledger, (uuid, site) -> notifiedSites.add(site.id()))) {
            assertTrue(ledger.bind(PLAYER, NAME));
            assertTrue(ledger.bind(DIFFERENT_PLAYER, "FixtureTester"));
            assertEquals("error", send(listener, KEY, DAILY.service(), NAME, PLAYER, START, null, false));
            assertEquals("error", send(listener, KEY, ROLLING.service(), NAME, PLAYER, START, "wrong", false));
            assertEquals("ok", send(listener, KEY, ROLLING.service(), NAME, DIFFERENT_PLAYER, START, null, false));
            assertEquals("ok", send(listener, KEY, ROLLING.service(), "UnlinkedPlayer", null, START, null, false));
            assertEquals("ok", send(listener, KEY, ROLLING.service(), NAME, PLAYER, START, null, true));
            assertEquals("ok", send(listener, KEY, ROLLING.service(), "FixtureTester", null, START, null, false));
            assertEquals("ok", send(listener, KEY, "Fixture-Test", NAME, PLAYER, START, null, false));
            assertEquals("ok", send(listener, KEY, ROLLING.service(), NAME, PLAYER, START.plusSeconds(121), null, false));
            assertTrue(ledger.account(PLAYER).entries().isEmpty());
            assertTrue(ledger.account(DIFFERENT_PLAYER).entries().isEmpty());
            assertTrue(notifiedSites.isEmpty());

            try (var callbacks = Executors.newFixedThreadPool(3)) {
                var tasks = java.util.Collections.nCopies(3, (java.util.concurrent.Callable<String>) () ->
                        send(listener, KEY, ROLLING.service(), "fixturevoter", null, START, null, false));
                for (var result : callbacks.invokeAll(tasks)) assertEquals("ok", result.get());
            }
            var entries = ledger.account(PLAYER).entries();
            assertEquals(1, entries.size());
            receipt = entries.getFirst().receipt();
            assertEquals(VoteConfig.Prize.DUNGEON_TICKET, entries.getFirst().prize());
            assertEquals(START.plus(Duration.ofHours(8)).toEpochMilli(), entries.getFirst().next());
            assertEquals("ok", send(listener, OTHER_KEY, DAILY.service(), NAME, PLAYER, START, null, false));
            assertEquals(2, ledger.account(PLAYER).entries().size());
            assertEquals(List.of(ROLLING.id(), DAILY.id()), List.copyOf(notifiedSites));
        }
        try (var ledger = new VoteLedger(path, CLOCK);
             var listener = new VoteReceiver(config, ledger, (uuid, site) -> notifiedSites.add(site.id()))) {
            assertEquals("ok", send(listener, KEY, ROLLING.service(), NAME, PLAYER, START, null, false));
            assertEquals(2, ledger.account(PLAYER).entries().size());
            assertEquals(receipt, ledger.account(PLAYER).entries().getFirst().receipt());
            assertEquals(List.of(ROLLING.id(), DAILY.id()), List.copyOf(notifiedSites));
            assertFalse(ledger.account(PLAYER).entries().getFirst().settled());
            ledger.settle(PLAYER, receipt);
        }
        try (var ledger = new VoteLedger(path, CLOCK)) {
            assertTrue(ledger.account(PLAYER).entries().getFirst().settled());
            assertFalse(ledger.account(PLAYER).entries().getLast().settled());
        }
    }

    @Test
    void identityHistoryRefusesRenamedDisputedAndPredatingVotes() throws Exception {
        try (var ledger = new VoteLedger(root.resolve("ledger"), CLOCK)) {
            assertTrue(ledger.bind(PLAYER, NAME));
            assertEquals(VoteLedger.Outcome.UNLINKED, accept(ledger, ROLLING, NAME, START.minusMillis(1), null));
            assertTrue(ledger.bind(PLAYER, "NewVoter"));
            assertEquals(VoteLedger.Outcome.UNLINKED, accept(ledger, ROLLING, NAME, START, null));
            assertFalse(ledger.bind(DIFFERENT_PLAYER, NAME));
            assertFalse(ledger.bind(PLAYER, NAME));
            assertEquals(VoteLedger.Outcome.UNLINKED, accept(ledger, ROLLING, NAME, START, null));
        }
    }

    @Test
    void rollingBoundaryAndSiteEventIdSurviveClockForward() throws Exception {
        var path = root.resolve("ledger");
        try (var ledger = new VoteLedger(path, CLOCK)) {
            ledger.bind(PLAYER, NAME);
            assertEquals(VoteLedger.Outcome.ACCEPTED, accept(ledger, ROLLING, NAME, START, "provider-1"));
        }
        Instant next = START.plus(Duration.ofHours(8));
        try (var ledger = new VoteLedger(path, Clock.fixed(next, ZoneOffset.UTC))) {
            assertEquals(VoteLedger.Outcome.DUPLICATE, accept(ledger, ROLLING, NAME, next.minusMillis(1), "provider-2"));
            assertEquals(VoteLedger.Outcome.DUPLICATE, accept(ledger, ROLLING, NAME, next, "provider-1"));
            assertEquals(VoteLedger.Outcome.ACCEPTED, accept(ledger, ROLLING, NAME, next, "provider-2"));
        }
    }

    @Test
    void dailyWindowUsesLocalMidnightDuringDaylightChanges() {
        assertEquals(Instant.parse("2026-12-27T23:00:00Z").toEpochMilli(), DAILY.next(START.toEpochMilli()));
        assertEquals(Instant.parse("2026-06-27T22:00:00Z").toEpochMilli(),
                DAILY.next(Instant.parse("2026-06-27T13:00:00Z").toEpochMilli()));
        assertEquals(Instant.parse("2026-12-28T23:00:00Z").toEpochMilli(),
                DAILY.next(Instant.parse("2026-12-27T23:00:00Z").toEpochMilli()));
    }

    @Test
    void joinNoticesAreThrottledAcrossRestart() throws Exception {
        var path = root.resolve("ledger");
        try (var ledger = new VoteLedger(path, CLOCK)) {
            assertTrue(ledger.markJoinNotice(PLAYER, START.toEpochMilli()));
        }
        try (var ledger = new VoteLedger(path, CLOCK)) {
            assertFalse(ledger.markJoinNotice(PLAYER, START.plusSeconds(1199).toEpochMilli()));
            assertTrue(ledger.markJoinNotice(PLAYER, START.plusSeconds(1200).toEpochMilli()));
        }
    }

    @Test
    void partialWriteKeepsPreviousImage() throws Exception {
        Path image = root.resolve("image");
        Files.writeString(image, "old");
        assertThrows(java.io.IOException.class, () -> VoteFiles.replace(image, temp -> {
            Files.writeString(temp, "partial");
            throw new java.io.IOException("fixture");
        }));
        assertEquals("old", Files.readString(image));
        VoteFiles.replace(image, temp -> Files.writeString(temp, "new"));
        assertEquals("new", Files.readString(image));
        try (var children = Files.list(root)) {
            assertEquals(List.of(image), children.toList());
        }
    }

    @Test
    void disabledConfigAndPublicCommandRegistration() throws Exception {
        assertNull(VoteConfig.load(root));
        Files.writeString(root.resolve("votes.json"), "{\"enabled\":false}");
        assertNull(VoteConfig.load(root));
        var dispatcher = new CommandDispatcher<net.minecraft.commands.CommandSourceStack>();
        var back = dispatcher.register(net.minecraft.commands.Commands.literal("voltar").executes(ctx -> 1));
        Votes.registerCommands(dispatcher, new Votes());
        var vote = dispatcher.findNode(List.of("vote"));
        var claim = dispatcher.findNode(List.of("vote", "resgatar"));
        var alias = dispatcher.findNode(List.of("votar"));
        assertNotNull(vote.getCommand());
        assertNotNull(claim.getCommand());
        assertSame(vote, alias.getRedirect());
        assertSame(vote.getCommand(), dispatcher.parse("votar", null).getContext().getCommand());

        var claimAlias = dispatcher.parse("votar resgatar", null);
        assertFalse(claimAlias.getReader().canRead());
        assertSame(claim.getCommand(), claimAlias.getContext().getChild().getCommand());
        assertSame(back, dispatcher.findNode(List.of("voltar")));
    }

    @Test
    void menuOnlyLoadsDisabledProvidersWithoutAnyReceiverConfiguration() throws Exception {
        Path settings = root.resolve("votes.json");
        Files.writeString(settings, """
                {
                  "enabled": false,
                  "menuOnly": true,
                  "sites": [
                    {"id": "minecraftmp", "name": "Minecraft-MP", "enabled": false},
                    {"id": "minevotes", "name": "MineVotes", "enabled": false}
                  ]
                }
                """);
        var config = VoteConfig.load(root);
        assertTrue(config.menuOnly());
        assertNull(config.listen());
        assertTrue(config.sites().isEmpty());
        assertTrue(config.rewards().isEmpty());
        assertEquals(List.of("Minecraft-MP", "MineVotes"), config.menuSites().stream()
                .map(VoteConfig.MenuSite::name).toList());
        assertThrows(IllegalArgumentException.class, () -> new VoteReceiver(config, null));
        assertFalse(Files.exists(root.resolve("tokens")));

        var menu = com.google.gson.JsonParser.parseString(Files.readString(settings)).getAsJsonObject();
        menu.addProperty("enabled", true);
        Files.writeString(settings, menu.toString());
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));

        menu.addProperty("enabled", false);
        menu.getAsJsonArray("sites").get(1).getAsJsonObject().addProperty("enabled", true);
        Files.writeString(settings, menu.toString());
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));
    }

    @Test
    void menuOnlyReadsRealProgressWithoutCreatingOrChangingRecords() throws Exception {
        Path data = root.resolve("votes");
        assertEquals(VoteLedger.Account.EMPTY, VoteLedger.storedAccount(data, PLAYER));
        assertFalse(Files.exists(data));
        try (var ledger = new VoteLedger(data, CLOCK)) {
            ledger.bind(PLAYER, NAME);
            assertEquals(VoteLedger.Outcome.ACCEPTED, accept(ledger, ROLLING, NAME, START, "saved-event"));
        }
        Path playerFile = data.resolve("players").resolve(PLAYER + ".json");
        String previous = Files.readString(playerFile);
        var account = VoteLedger.storedAccount(data, PLAYER);
        var view = Votes.menuView(List.of(new VoteConfig.MenuSite(ROLLING.id(), ROLLING.name()),
                new VoteConfig.MenuSite("minecraftmp", "Minecraft-MP")), account, 1);
        assertEquals(1, view.total());
        assertEquals(1, view.pending());
        assertEquals(List.of(new Votes.MenuSiteView(ROLLING.name(), 1),
                new Votes.MenuSiteView("Minecraft-MP", 0)), view.sites());
        assertEquals(previous, Files.readString(playerFile));
        assertEquals(VoteLedger.Account.EMPTY, VoteLedger.storedAccount(data, DIFFERENT_PLAYER));
        assertFalse(Files.exists(data.resolve("players").resolve(DIFFERENT_PLAYER + ".json")));
    }

    @Test
    void menuOnlyRendersRealSlotsWithoutVotingOrClaimActions() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var inventory = new net.minecraft.world.entity.player.Inventory(null);
        var preview = new Votes.MenuView(2, List.of(new Votes.MenuSiteView("Minecraft-MP", 1)), 1);
        var menu = new VoteMenu(1, inventory, null, new Votes(), preview);
        var container = menu.getContainer();

        assertEquals("Seus votos confirmados", container.getItem(4).getHoverName().getString());
        assertEquals("Minecraft-MP", container.getItem(10).getHoverName().getString());
        var provider = container.getItem(10).get(net.minecraft.core.component.DataComponents.LORE);
        assertEquals(List.of("Confirmados: 1", "Provedor indisponível"), provider.lines().stream()
                .map(net.minecraft.network.chat.Component::getString).toList());
        assertEquals("Resgate indisponível", container.getItem(22).getHoverName().getString());
        assertEquals("Fechar", container.getItem(26).getHoverName().getString());
    }

    @Test
    void siteRequiresItsOwnPrivateTokenAndVerifiedTestSignal() throws Exception {
        Path secrets = Files.createDirectory(root.resolve("tokens"));
        Path first = secrets.resolve("first.secret");
        Path daily = secrets.resolve("daily.secret");
        var mode = java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        Files.write(Files.createFile(first, mode), KEY);
        Files.write(Files.createFile(daily, mode), KEY);
        var firstSite = new VoteConfig.SiteSettings("first", "Primeiro", "Fixture", URL.toString(), 8, null,
                true, true, true, null, null);
        var secondSite = new VoteConfig.SiteSettings("daily", "Outro", "FixtureDaily", URL.toString(), 0,
                "Europe/Copenhagen", true, true, false, List.of("DailyTester"), null);
        var rewards = List.of(new VoteConfig.Weighted(VoteConfig.Prize.DUNGEON_TICKET, 1));
        Path file = root.resolve("votes.json");
        Files.writeString(file, JSON.toJson(new VoteConfig.Settings(true, false, false, false, "127.0.0.1", 8192,
                List.of(firstSite, secondSite), rewards)));
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));

        Files.write(daily, OTHER_KEY);
        assertEquals(2, VoteConfig.load(root).sites().size());
        Files.setPosixFilePermissions(daily, java.nio.file.attribute.PosixFilePermissions.fromString("rw-r--r--"));
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));

        Files.delete(daily);
        Path linked = Files.write(Files.createFile(secrets.resolve("linked.secret"), mode), OTHER_KEY);
        Files.createSymbolicLink(daily, linked.getFileName());
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));

        var unverified = new VoteConfig.SiteSettings("first", "Primeiro", "Fixture", URL.toString(), 8, null,
                true, true, false, null, null);
        Files.writeString(file, JSON.toJson(new VoteConfig.Settings(true, false, false, false, "127.0.0.1", 8192,
                List.of(unverified), rewards)));
        assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));
    }

    @Test
    void onlySingleDungeonTicketsAndRaidKeysCanEnterTheActiveDraw() throws Exception {
        Path secrets = Files.createDirectory(root.resolve("tokens"));
        var privateFile = java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        Files.write(Files.createFile(secrets.resolve("first.secret"), privateFile), KEY);
        var site = new VoteConfig.SiteSettings("first", "Primeiro", "Fixture", URL.toString(), 8, null,
                true, true, true, null, null);
        Path file = root.resolve("votes.json");

        for (var prize : VoteConfig.Prize.values()) {
            var settings = new VoteConfig.Settings(true, false, false, false, "127.0.0.1", 8192, List.of(site),
                    List.of(new VoteConfig.Weighted(prize, 1)));
            Files.writeString(file, JSON.toJson(settings));
            switch (prize) {
                case POKE_BALL, EXP_CANDY_S -> {
                    var error = assertThrows(java.io.IOException.class, () -> VoteConfig.load(root));
                    assertTrue(error.getMessage().contains("Ingresso de Dungeon ou uma Chave de raid"));
                }
                case DUNGEON_TICKET, RAID_KEY_1, RAID_KEY_2, RAID_KEY_3, RAID_KEY_4, RAID_KEY_5 -> {
                    var drawn = VoteConfig.load(root).draw();
                    assertEquals(prize, drawn);
                    assertEquals(1, drawn.count);
                }
            }
        }
    }

    @Test
    void explicitTestFlagSeparatesSignedTestsFromRealVotes() throws Exception {
        var site = new VoteConfig.Site("flag", "Fixture", "FlagFixture", URL, 8, null,
                Set.of(), Set.of(), true, KEY);
        var config = new VoteConfig(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0),
                Map.of(site.id(), site), List.of(new VoteConfig.Weighted(VoteConfig.Prize.RAID_KEY_1, 1)), List.of());
        try (var ledger = new VoteLedger(root.resolve("ledger"), CLOCK);
             var listener = new VoteReceiver(config, ledger)) {
            assertTrue(ledger.bind(PLAYER, NAME));
            assertEquals("error", send(listener, KEY, site.service(), NAME, PLAYER, START, null, null));
            assertEquals("ok", send(listener, KEY, site.service(), NAME, PLAYER, START, null, true));
            assertTrue(ledger.account(PLAYER).entries().isEmpty());
            assertEquals("ok", send(listener, KEY, site.service(), NAME, PLAYER, START, null, false));
            assertEquals("ok", send(listener, KEY, site.service(), NAME, PLAYER, START, null, false));
            assertEquals(1, ledger.account(PLAYER).entries().size());
            assertEquals(VoteConfig.Prize.RAID_KEY_1, ledger.account(PLAYER).entries().getFirst().prize());
        }
    }

    @Test
    void limitsConnectionBurstsByTcpPeerAndAcrossAllPeers() throws Exception {
        var first = InetAddress.getByAddress(new byte[]{(byte) 192, 0, 2, 1});
        var gate = new VoteRateLimit(0);
        for (int i = 0; i < 24; i++) assertTrue(gate.allow(first, 0));
        for (int i = 0; i < 64; i++) assertFalse(gate.allow(first, 0));
        for (int i = 2; i <= 41; i++) {
            var peer = InetAddress.getByAddress(new byte[]{(byte) 192, 0, 2, (byte) i});
            assertTrue(gate.allow(peer, 0));
        }
        assertFalse(gate.allow(InetAddress.getLoopbackAddress(), 0));
        assertTrue(gate.allow(first, Duration.ofSeconds(1).toNanos()));
    }

    private static VoteLedger.Outcome accept(VoteLedger ledger, VoteConfig.Site site, String name, Instant timestamp,
                                             String eventId) throws Exception {
        return ledger.accept(site, new VoteLedger.Vote(site.service(), name, null, timestamp.toEpochMilli(), eventId),
                () -> VoteConfig.Prize.RAID_KEY_1);
    }

    private static String send(VoteReceiver listener, byte[] token, String service, String name, UUID uuid,
                               Instant time, String override, Boolean test) throws Exception {
        try (var socket = new Socket(InetAddress.getLoopbackAddress(), listener.port())) {
            socket.setSoTimeout(5000);
            var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String challenge = reader.readLine().split(" ")[2];
            var fields = new java.util.HashMap<String, Object>();
            fields.put("username", name);
            fields.put("serviceName", service);
            fields.put("address", "127.0.0.1");
            fields.put("timestamp", time.toEpochMilli());
            fields.put("challenge", override == null ? challenge : override);
            if (uuid != null) fields.put("uuid", uuid.toString());
            if (test != null) fields.put("test", test);
            String payload = JSON.toJson(fields);
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(token, "HmacSHA256"));
            var signature = Base64.getEncoder().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            byte[] envelope = JSON.toJson(Map.of("payload", payload, "signature", signature)).getBytes(StandardCharsets.UTF_8);
            var out = new DataOutputStream(socket.getOutputStream());
            out.writeShort(0x733a);
            out.writeShort(envelope.length);
            out.write(envelope);
            out.flush();
            return JSON.fromJson(reader.readLine(), com.google.gson.JsonObject.class).get("status").getAsString();
        }
    }
}
