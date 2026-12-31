package com.pedrodalben.bigminecraftaddons.vote;

import com.mojang.brigadier.CommandDispatcher;
import com.pedrodalben.bigminecraftaddons.mission.JourneyRewards;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Votes implements DedicatedServerModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("bigminecraftaddons/vote");
    private static final Component UNAVAILABLE = Component.literal("Votação indisponível nesta sessão.")
            .withStyle(ChatFormatting.YELLOW);
    private static Votes live;
    private final Clock clock = Clock.systemUTC();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private VoteConfig config;
    private VoteLedger ledger;
    private VoteReceiver receiver;
    private ProxyAuth auth;
    private boolean failed;
    private MinecraftMp minecraftMp;
    private boolean checkingMinecraftMp;
    private long nextMinecraftMpCheck;

    private record ProxyAuth(Object manager, Method verify) {
        static ProxyAuth load() throws ReflectiveOperationException {
            var loader = FabricLoader.getInstance();
            if (!loader.isModLoaded("bigmoncraft_bungeeguard") || !loader.isModLoaded("easylogin")) {
                throw new IllegalStateException("Votação requer o EasyLogin passivo e o BungeeGuard do BigMonCraft");
            }
            var type = Class.forName("com.easylogin.auth.AuthManager");
            return new ProxyAuth(type.getField("INSTANCE").get(null), type.getMethod("isAuthenticated", ServerPlayer.class));
        }

        boolean verified(ServerPlayer player) {
            if (player.connection == null || player.getServer() == null || player.isRemoved()) return false;
            try {
                return Boolean.TRUE.equals(verify.invoke(manager, player));
            } catch (ReflectiveOperationException | LinkageError error) {
                return false;
            }
        }
    }

    private static final class Session {
        final ServerPlayer player;
        long lastCheck;
        boolean greet;

        Session(ServerPlayer player, long now) {
            this.player = player;
            this.lastCheck = now;
            this.greet = true;
        }
    }

    record SiteView(VoteConfig.Site site, long count, long next, long now) {
        boolean ready() {
            return next <= now;
        }

        String remaining() {
            if (ready()) return "Pode votar agora";
            long seconds = Math.ceilDiv(next - now, 1000);
            return "Libera em %02dh %02dm %02ds".formatted(seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
    }

    record PublicSiteView(VoteConfig.MenuSite site, long count, boolean rewarded) {}

    record View(int total, List<SiteView> sites, List<PublicSiteView> publicSites, List<VoteLedger.Entry> pending) {
        long available() {
            return sites.stream().filter(SiteView::ready).count();
        }
    }

    record MenuSiteView(String name, long count) {}
    record MenuView(int total, List<MenuSiteView> sites, int pending) {}

    @Override
    public void onInitializeServer() {
        VoteRewards.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> registerCommands(dispatcher, this));
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> stop());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> session(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var session = sessions.get(handler.player.getUUID());
            if (session != null && session.player == handler.player) sessions.remove(handler.player.getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, Votes votes) {
        var vote = dispatcher.register(Commands.literal("vote").executes(ctx -> {
            votes.open(ctx.getSource().getPlayerOrException());
            return 1;
        }).then(Commands.literal("resgatar").executes(ctx -> {
            votes.claim(ctx.getSource().getPlayerOrException());
            return 1;
        })));
        dispatcher.register(Commands.literal("votar").executes(vote.getCommand()).redirect(vote));
    }

    private void start(MinecraftServer server) {
        try {
            config = VoteConfig.load(FabricLoader.getInstance().getConfigDir().resolve("bigbangvotes"));
            if (config == null) return;
            auth = ProxyAuth.load();
            if (config.menuOnly()) {
                if (config.minecraftMp() != null) {
                    ledger = new VoteLedger(voteDirectory(server), clock);
                    for (var reward : config.rewards()) {
                        if (VoteRewards.item(reward.prize()) == Items.AIR)
                            throw new IOException("Item de votação ausente");
                    }
                    minecraftMp = config.minecraftMp();
                }
                live = this;
                if (minecraftMp == null) LOG.info("Menu de votação aberto para consulta. Recepção e resgate desativados.");
                else LOG.info("Resgate Minecraft-MP por HTTPS habilitado. Receptor Votifier desativado.");
                return;
            }
            for (var reward : config.rewards()) {
                if (VoteRewards.item(reward.prize()) == Items.AIR) {
                    throw new IOException("Item de votação ausente: " + reward.prize().item);
                }
            }
            ledger = new VoteLedger(voteDirectory(server), clock);
            minecraftMp = config.minecraftMp();
            receiver = new VoteReceiver(config, ledger, (uuid, site) ->
                    server.execute(() -> notifyConfirmedVote(server, uuid, site.name())));
            live = this;
            LOG.info("Votação iniciada com {} site(s) NuVotifier v2.", config.sites().size());
        } catch (IOException | RuntimeException | ReflectiveOperationException | LinkageError error) {
            LOG.error("Não foi possível iniciar a votação. Confira votes.json, arquivos privados, proxy e armazenamento.",
                    error instanceof IOException || error instanceof ReflectiveOperationException ? error : null);
            stop();
        }
    }

    private void stop() {
        live = null;
        minecraftMp = null;
        checkingMinecraftMp = false;
        sessions.clear();
        try {
            if (receiver != null) receiver.close();
        } catch (IOException error) {
            LOG.error("Falha ao fechar o receptor de votação.", error);
        } finally {
            receiver = null;
        }
        try {
            if (ledger != null) ledger.close();
        } catch (IOException error) {
            LOG.error("Falha ao fechar o registro de votação.", error);
        } finally {
            ledger = null;
            failed = false;
        }
    }

    private boolean authenticated(ServerPlayer player) {
        return auth.verified(player) && player.getGameProfile().getName().matches("[A-Za-z0-9_]{3,16}");
    }

    private Session session(ServerPlayer player) {
        if (ledger == null || failed || !authenticated(player)) {
            return null;
        }
        Session current = sessions.get(player.getUUID());
        if (current != null && current.player == player) return current;
        try {
            if (!ledger.bind(player.getUUID(), player.getGameProfile().getName())) return null;
            var account = ledger.account(player.getUUID());
            VoteRewards.reconcile(player, ledger, account);
            var joined = new Session(player, clock.millis());
            sessions.put(player.getUUID(), joined);
            return joined;
        } catch (IOException error) {
            fail(error);
            return null;
        }
    }

    private boolean canOpen(ServerPlayer player) {
        if (live != this || failed) return false;
        return config.menuOnly() ? authenticated(player) : session(player) != null;
    }

    public static boolean available(ServerPlayer player) {
        return live != null && live.canOpen(player);
    }

    public static void openFromJourney(ServerPlayer player) {
        if (live != null) live.open(player);
    }

    private void open(ServerPlayer player) {
        if (!canOpen(player)) {
            player.sendSystemMessage(UNAVAILABLE);
            return;
        }
        try {
            MenuConstructor menu;
            if (config.menuOnly()) {
                var account = VoteLedger.storedAccount(voteDirectory(player.getServer()), player.getUUID());
                var preview = menuView(config.menuSites(), account, pendingRewards(player, account).size());
                menu = (id, inventory, owner) -> new VoteMenu(id, inventory, player, this, preview, config.menuSites(), minecraftMp != null);
            } else {
                var view = view(player, clock.millis());
                menu = (id, inventory, owner) -> new VoteMenu(id, inventory, player, this, view);
            }
            PhoneMenus.dismiss(player);
            player.openMenu(new SimpleMenuProvider(menu,
                    Component.literal("✦ BigMonCraft • Votação").withStyle(ChatFormatting.DARK_AQUA)));
        } catch (IOException error) {
            fail(error);
            player.sendSystemMessage(UNAVAILABLE);
        }
    }

    void sendLink(ServerPlayer player, VoteConfig.Site site) {
        if (session(player) == null) return;
        sendPublicLink(player, site.name(), site.url(), true);
    }

    void sendConsultationLink(ServerPlayer player, VoteConfig.MenuSite site) {
        if (canOpen(player) && config.menuSites().contains(site) && site.url() != null) {
            sendPublicLink(player, site.name(), site.url(), rewardsByApi(site));
        }
    }

    private boolean rewardsByApi(VoteConfig.MenuSite site) {
        return minecraftMp != null && site.id().equals("minecraftmp");
    }

    private void sendPublicLink(ServerPlayer player, String siteName, java.net.URI url, boolean rewarded) {
        player.closeContainer();
        var link = Component.literal("Votar em " + siteName).withStyle(style -> style
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url.toASCIIString())));
        player.sendSystemMessage(Component.empty().append(link).append(Component.literal(" • Use no site o nome "
                + player.getGameProfile().getName() + ".").withStyle(ChatFormatting.GRAY)));
        if (rewarded) {
            player.sendSystemMessage(Component.literal("Voto confirmado dá recompensa no servidor. ")
                    .withStyle(ChatFormatting.GREEN).append(claimShortcut()));
        } else {
            tell(player, "Este site está disponível para votar, sem recompensa no servidor.", ChatFormatting.YELLOW);
        }
    }

    void claim(ServerPlayer player) {
        claim(player, true);
    }

    private void claim(ServerPlayer player, boolean checkApi) {
        if (session(player) == null) {
            player.sendSystemMessage(UNAVAILABLE);
            return;
        }
        if (!VoteRewards.canClaim(player)) {
            tell(player, "Resgate fora de atividades com inventário temporário e com o cursor livre.", ChatFormatting.YELLOW);
            return;
        }
        try {
            var account = ledger.account(player.getUUID());
            VoteRewards.reconcile(player, ledger, account);
            List<VoteLedger.Entry> pending = pendingRewards(player, account);
            if (pending.isEmpty()) {
                if (checkApi && minecraftMp != null) {
                    verifyMinecraftMp(player, account);
                    return;
                }
                tell(player, "Você não tem prêmios pendentes.", ChatFormatting.GRAY);
                return;
            }
            int tier = JourneyRewards.availableRaidRewardTier(player);
            var candidate = pending.stream().filter(entry -> VoteRewards.eligible(entry.prize(), tier)).findFirst();
            if (candidate.isEmpty()) {
                tell(player, "Prêmio guardado. Confira o limite de treino e o acesso à atividade do prêmio.", ChatFormatting.YELLOW);
                return;
            }
            var entry = candidate.orElseThrow();
            if (!VoteRewards.deliver(player, entry)) {
                tell(player, "Inventário sem espaço. Seu prêmio continua guardado.", ChatFormatting.YELLOW);
                return;
            }
            ledger.settle(player.getUUID(), entry.receipt());
            tell(player, "Resgatado: " + entry.prize().count + " × " + entry.prize().label + ".", ChatFormatting.GREEN);
            var announcement = Component.literal("O jogador " + player.getGameProfile().getName()
                            + " acabou de votar no servidor e ganhou uma recompensa! Use ")
                    .withStyle(ChatFormatting.WHITE)
                    .append(command("/votar"))
                    .append(".");
            player.getServer().getPlayerList().broadcastSystemMessage(announcement, false);
            if (!config.menuOnly() && player.containerMenu instanceof VoteMenu menu) menu.render(view(player, clock.millis()));
        } catch (IOException error) {
            fail(error);
            player.sendSystemMessage(UNAVAILABLE);
        }
    }

    private void verifyMinecraftMp(ServerPlayer player, VoteLedger.Account account) {
        long now = clock.millis();
        if (account.entries().stream().anyMatch(entry -> entry.site().equals("minecraftmp") && entry.next() > now)) {
            tell(player, "Seu resgate do Minecraft-MP já foi registrado. Nova consulta após 24 horas.", ChatFormatting.YELLOW);
            return;
        }
        if (checkingMinecraftMp || now < nextMinecraftMpCheck) {
            tell(player, "Aguarde alguns segundos e tente resgatar novamente.", ChatFormatting.YELLOW);
            return;
        }
        checkingMinecraftMp = true;
        nextMinecraftMpCheck = now + 5_000;
        var api = minecraftMp;
        var server = player.getServer();
        var uuid = player.getUUID();
        String name = player.getGameProfile().getName();
        tell(player, "Consultando o Minecraft-MP…", ChatFormatting.AQUA);
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return api.pending(name);
            } catch (IOException | RuntimeException error) {
                throw new java.util.concurrent.CompletionException(error);
            }
        }).whenComplete((event, error) -> server.execute(() -> {
            if (live != this || minecraftMp != api) return;
            checkingMinecraftMp = false;
            if (server.getPlayerList().getPlayer(uuid) != player || session(player) == null) return;
            if (error != null) {
                tell(player, "Minecraft-MP indisponível. Tente novamente mais tarde.", ChatFormatting.YELLOW);
                return;
            }
            if (event == null) {
                tell(player, "Nenhum voto pendente confirmado. O site pode levar até 3 minutos para aparecer.", ChatFormatting.YELLOW);
                return;
            }
            try {
                if (ledger.recordMinecraftMp(uuid, name, event, config::draw)) {
                    tell(player, "Seu voto no Minecraft-MP foi contabilizado.", ChatFormatting.GREEN);
                    claim(player, false);
                } else {
                    tell(player, "Esse voto já foi registrado ou o vínculo da conta mudou.", ChatFormatting.YELLOW);
                }
            } catch (IOException failure) {
                fail(failure);
                player.sendSystemMessage(UNAVAILABLE);
            }
        }));
    }

    static MenuView menuView(List<VoteConfig.MenuSite> sites, VoteLedger.Account account, int pending) {
        var counts = account.entries().stream().collect(java.util.stream.Collectors.groupingBy(
                VoteLedger.Entry::site, java.util.stream.Collectors.counting()));
        var rows = sites.stream().map(site -> new MenuSiteView(site.name(), counts.getOrDefault(site.id(), 0L))).toList();
        return new MenuView(account.entries().size(), rows, pending);
    }

    private static Path voteDirectory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("bigbangvotes");
    }

    private View view(ServerPlayer player, long now) throws IOException {
        var account = ledger.account(player.getUUID());
        var bySite = account.entries().stream().collect(java.util.stream.Collectors.groupingBy(VoteLedger.Entry::site));
        var sites = new ArrayList<SiteView>();
        for (var site : config.sites().values()) {
            var entries = bySite.getOrDefault(site.id(), List.of());
            long next = entries.isEmpty() ? 0 : entries.getLast().next();
            sites.add(new SiteView(site, entries.size(), next, now));
        }
        var links = config.menuSites().stream()
                .map(site -> new PublicSiteView(site, bySite.getOrDefault(site.id(), List.of()).size(), rewardsByApi(site)))
                .toList();
        return new View(account.entries().size(), sites, links, pendingRewards(player, account));
    }

    private List<VoteLedger.Entry> pendingRewards(ServerPlayer player, VoteLedger.Account account) {
        var pending = VoteRewards.pending(player, account);
        if (!config.menuOnly() || minecraftMp == null) return pending;
        return pending.stream().filter(entry -> entry.site().equals("minecraftmp")).toList();
    }

    private void tick(MinecraftServer server) {
        if (ledger == null || failed || server.getTickCount() % 20 != 0) return;
        long now = clock.millis();
        for (var player : server.getPlayerList().getPlayers()) {
            var session = session(player);
            if (session == null || config.menuOnly() && !session.greet) continue;
            try {
                var view = view(player, now);
                List<String> released = view.sites().stream()
                        .filter(site -> site.next() > session.lastCheck && site.ready())
                        .map(site -> site.site().name()).toList();
                if (session.greet && !view.pending().isEmpty() && ledger.markJoinNotice(player.getUUID(), now)) {
                    pendingNotice(player, "Você tem " + view.pending().size() + " recompensa(s) de votação para resgatar.");
                } else if (!released.isEmpty()) {
                    notice(player, "Pode votar novamente em " + String.join(", ", released) + ".");
                } else if (session.greet && view.available() > 0 && ledger.markJoinNotice(player.getUUID(), now)) {
                    notice(player, view.available() + " site(s) com recompensa disponíveis para votar.");
                }
                session.greet = false;
                session.lastCheck = Math.max(session.lastCheck, now);
                if (!config.menuOnly() && player.containerMenu instanceof VoteMenu menu) menu.render(view);
            } catch (IOException error) {
                fail(error);
                return;
            }
        }
    }

    private void fail(IOException error) {
        if (!failed) LOG.error("Fluxo de votação suspenso por falha de armazenamento.", error);
        failed = true;
    }

    private void notifyConfirmedVote(MinecraftServer server, UUID uuid, String site) {
        if (live != this || failed) return;
        var player = server.getPlayerList().getPlayer(uuid);
        var current = player == null ? null : session(player);
        if (current != null) {
            current.greet = false;
            pendingNotice(player, "Seu voto em " + site + " foi contabilizado. Você já pode resgatar a recompensa.");
        }
    }

    private static void pendingNotice(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text + " ").withStyle(ChatFormatting.GREEN).append(claimShortcut()));
    }

    private static Component claimShortcut() {
        return Component.literal("[/votar resgatar]").withStyle(style -> style.withColor(ChatFormatting.AQUA)
                .withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/votar resgatar")));
    }

    private static void notice(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal("Votação • ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text + " ").withStyle(ChatFormatting.WHITE))
                .append(command("[/votar]")));
    }

    private static Component command(String title) {
        return Component.literal(title).withStyle(style -> style.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/votar")));
    }

    private static void tell(ServerPlayer player, String text, ChatFormatting format) {
        player.sendSystemMessage(Component.literal(text).withStyle(format));
    }
}
