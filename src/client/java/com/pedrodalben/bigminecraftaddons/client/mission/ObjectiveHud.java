package com.pedrodalben.bigminecraftaddons.client.mission;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionHud;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

public final class ObjectiveHud {
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons").resolve("hud");
    private static Path file;
    private static String interest="";
    public static String interest(){return interest;}
    public static void interest(String key) {
        if (key.equals(interest) || !key.matches("base|mercado|equipe|hoje|lutas|colecao")) return;
        interest=key;
        if (file==null) return;
        try {
            Files.createDirectories(FOLDER);
            Files.writeString(file.resolveSibling(file.getFileName()+".interest"),key);
        } catch (IOException e) {
            LoggerFactory.getLogger("bigminecraftaddons/hud").warn("Não foi possível salvar o interesse",e);
        }
    }
    private static ObjectivePins settings = ObjectivePins.DEFAULT;
    private static List<MissionPackets.Entry> entries = List.of();
    private static ServerScoreboard.Progress progress;
    private static BooleanSupplier minimapVisible = () -> false;
    private static MissionPackets.Board displayed;
    private static boolean expired;
    private static MissionPackets.Trail lastTrail;
    private static int revision;
    private static CampaignGuide guide = new CampaignGuide();
    private static MissionPackets.Entry target;
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private static boolean restoring;
    private static boolean describeRoute;

    private static void resetRoute() {
        MissionTrail.reset();
        guide = new CampaignGuide();
        target = null;
        displayed = null;
        progress = null;
        entries = List.of();
        expired = false;
        restoring = true;
        revision++;
    }

    private ObjectiveHud() {}

    public static void init() {
        NativeSidebar.register();
        HudRenderCallback.EVENT.register((graphics, counter) ->
                ServerScoreboard.render(Minecraft.getInstance(), graphics, settings, displayed, progress, entries,
                        minimapVisible));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("placar").executes(context -> {
                    var client = context.getSource().getClient();
                    if (!MissionClient.hudSupported()) {
                        context.getSource().sendFeedback(MissionClient.text("unavailable"));
                        return 0;
                    }
                    if (file == null) load(client);
                    apply(settings.withVisibility(!settings.visible()));
                    MissionClient.watchHud(settings.visible());
                    context.getSource().sendFeedback(MissionClient.text(settings.visible() ? "hud_shown" : "hud_hidden"));
                    return 1;
                })));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("rota").executes(context -> {
                    if (!MissionClient.hudSupported()) {
                        context.getSource().sendFeedback(MissionClient.text("unavailable"));
                        return 0;
                    }
                    var client=context.getSource().getClient();
                    var currentBoard=MissionClient.board();
                    var connection=client.getConnection();
                    if (currentBoard!=null && CampaignGuide.licensed(currentBoard) && connection!=null
                            && connection.getCommands().getRoot().getChild("trilha")!=null) {
                        connection.sendCommand("trilha");
                        return 1;
                    }
                    if (file==null) load(client);
                    resetRoute();
                    restoring=false; // Explicitly return to the main campaign.
                    describeRoute=true;
                    if (!settings.visible()) apply(settings.withVisibility(true));
                    MissionClient.refreshWorld();
                    MissionClient.watchHud(true);
                    return 1;
                })));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            describeRoute=false;
            resetRoute();
            world = null;
            settings = ObjectivePins.DEFAULT;
            file = null;
            interest = "";
        });
    }

    public static boolean reservePortoMap() { return minimapVisible.getAsBoolean(); }

    public static void setMinimapVisibility(BooleanSupplier visible) {
        minimapVisible = visible;
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;
        if (client.level != world) {
            world = client.level;
            NativeSidebar.reset();
            resetRoute();
            MissionClient.refreshWorld();
        }
        if (file == null) load(client);
        MissionClient.watchHud(settings.visible());
        MissionClient.tick();
        NativeSidebar.update(client, settings);

        var board = MissionClient.board();
        if (board != null && board.revision() == 0) board = null;
        boolean dailyExpired = MissionClient.secondsUntilReset() <= 0;
        if (displayed != board || expired != dailyExpired || lastTrail != MissionClient.trail()) {
            lastTrail = MissionClient.trail();
            displayed = board;
            expired = dailyExpired;
            if (displayed == null) {
                progress = null;
                entries = List.of();
                NativeSidebar.pins(null, entries, null);
                target = null;
                MissionClient.selectTrail(null);
                MissionTrail.reset();
                return;
            }
            progress = ServerScoreboard.Progress.from(displayed);
            var retained = CampaignGuide.clean(settings, displayed, dailyExpired);
            if (retained != settings) apply(retained);
            else refreshEntries();
        }
        var selection = settings.visible() && !ExpeditionHud.active() ? target : null;
        NativeSidebar.pins(displayed, entries, target);
        MissionClient.selectTrail(selection);
        MissionTrail.tick(client, selection);
        if (describeRoute && displayed!=null && (!MissionClient.serverTrail() || selection == null
                || !CampaignGuide.pending(selection) || MissionClient.trailFocus() != null)) {
            describeRoute=false;
            var focus=MissionTrail.focus();
            String hint=focus!=null ? focus.title()+" • "+focus.pos().toShortString()
                    : target!=null ? MissionClient.missionHint(target) : MissionClient.pendingRewardRoute();
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal("§bJornada §f• "+hint),false);
        }
    }

    private static void refreshEntries() {
        if (displayed == null) {
            entries = List.of();
            target = null;
            return;
        }
        var manualPins = settings.pins().stream()
                .flatMap(pin -> displayed.missions().stream()
                        .filter(entry -> pin.equals(ObjectivePins.Pin.of(entry, displayed.day()))).limit(1))
                .toList();
        var previous = entries;
        entries = guide.visible(displayed, manualPins);
        if (!entries.equals(previous)) revision++;
        if (CampaignGuide.supported(displayed)) {
            if (restoring) {
                restoring = false;
                for (var pin : manualPins) if (CampaignGuide.pending(pin)) guide.prefer(pin.id());
            }
            target = guide.target(entries);
        } else {
            target = entries.stream().filter(CampaignGuide::pending).reduce((a,b) -> b).orElse(null);
        }
    }

    private static void load(Minecraft client) {
        var server = client.getCurrentServer();
        var integrated = client.getSingleplayerServer();
        String scope;
        if (integrated != null) {
            scope = "world:" + integrated.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        } else if (server != null) {
            scope = "server:" + server.ip.toLowerCase(java.util.Locale.ROOT);
        } else {
            return;
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(
                    (scope + "/" + client.player.getUUID()).getBytes(StandardCharsets.UTF_8));
            file = FOLDER.resolve(HexFormat.of().formatHex(hash) + ".json");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }

        var preference=file.resolveSibling(file.getFileName()+".interest");
        try {
            if (Files.isRegularFile(preference) && Files.size(preference)<=20) interest=Files.readString(preference);
        } catch (IOException ignored) { interest=""; }
        if (Files.notExists(file)) return;
        try {
            if (Files.size(file) > 4096) throw new IOException("HUD settings exceed 4096 bytes");
            var json = JsonParser.parseString(Files.readString(file));
            settings = ObjectivePins.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(IllegalArgumentException::new);
        } catch (IOException | RuntimeException failure) {
            LoggerFactory.getLogger("bigminecraftaddons/hud").warn("Could not load objective display settings", failure);
        }
        revision++;
    }

    private static void apply(ObjectivePins next) {
        settings = next;
        revision++;
        refreshEntries();
        if (file == null) return;
        try {
            Files.createDirectories(FOLDER);
            Path temp = Files.createTempFile(FOLDER, "hud-", ".tmp");
            try {
                Files.writeString(temp, ObjectivePins.CODEC.encodeStart(JsonOps.INSTANCE, next)
                        .getOrThrow(IllegalArgumentException::new).toString());
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | RuntimeException failure) {
            LoggerFactory.getLogger("bigminecraftaddons/hud").warn("Could not save objective display settings", failure);
        }
    }

    public static boolean pinned(MissionPackets.Entry entry) {
        var board = MissionClient.board();
        return board != null && entries.stream().anyMatch(e -> e.id().equals(entry.id()) && e.daily() == entry.daily());
    }

    public static boolean canToggle(MissionPackets.Entry entry) {
        var board = MissionClient.board();
        if (board != null && CampaignGuide.supported(board) && !CampaignGuide.licensed(board) && CampaignGuide.story(entry)) {
            return MissionClient.hudSupported() && (CampaignGuide.fieldVisit(entry) || entry.equals(CampaignGuide.objective(board)));
        }
        return MissionClient.hudSupported() && board != null && !CampaignGuide.managedByCard(board,entry)
                && (pinned(entry) || CampaignGuide.pending(entry)
                && entry.lock().isEmpty() && (!entry.daily() || MissionClient.secondsUntilReset() > 0)
                && settings.pins().size() < ObjectivePins.MAX_PINS);
    }

    public static void toggle(MissionPackets.Entry entry) {
        var board = MissionClient.board();
        if (board == null || !canToggle(entry)) return;
        boolean adding = !pinned(entry);
        displayed = board;
        progress = ServerScoreboard.Progress.from(board);
        if (adding) MissionClient.orientation("fixar " + entry.id());
        if (CampaignGuide.supported(board) && !CampaignGuide.licensed(board) && CampaignGuide.story(entry)) {
            if (adding && CampaignGuide.fieldVisit(entry)) guide.chooseField(entry.id());
            else guide.toggleStory();
            revision++;
            if (adding && !settings.visible()) apply(settings.withVisibility(true));
            else refreshEntries();
            MissionClient.watchHud(settings.visible());
            return;
        }
        if (adding) guide.prefer(entry.id());
        var next = settings.toggle(ObjectivePins.Pin.of(entry, board.day()));
        apply(adding && !next.visible() ? next.withVisibility(true) : next);
        MissionClient.watchHud(settings.visible());
    }

    public static int revision() {
        return revision;
    }

}
