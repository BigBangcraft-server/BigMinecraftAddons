package com.pedrodalben.bigminecraftaddons.client.mission;

import com.cobblemon.mod.common.client.CobblemonClient;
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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

public final class ObjectiveHud {
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons").resolve("hud");
    private static Path file;
    private static ObjectivePins settings = ObjectivePins.DEFAULT;
    private static List<MissionPackets.Entry> entries = List.of();
    private static MissionPackets.Board displayed;
    private static boolean expired;
    private static int revision;

    private ObjectiveHud() {}

    public static void init() {
        HudRenderCallback.EVENT.register((graphics, counter) -> render(Minecraft.getInstance(), graphics));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            settings = ObjectivePins.DEFAULT;
            file = null;
            displayed = null;
            entries = List.of();
            revision++;
        });
    }

    public static void tick(Minecraft client) {
        if (client.player == null) return;
        if (file == null) load(client);
        MissionClient.watchHud(settings.visible() && !settings.pins().isEmpty());
        MissionClient.tick();

        var board = MissionClient.board();
        boolean dailyExpired = MissionClient.secondsUntilReset() <= 0;
        if (board != null && board.revision() > 0 && (displayed != board || expired != dailyExpired)) {
            displayed = board;
            expired = dailyExpired;
            var retained = settings.retain(board, dailyExpired);
            if (retained != settings) apply(retained);
            refreshEntries();
        }
    }

    private static void refreshEntries() {
        entries = displayed == null ? List.of() : settings.pins().stream()
                .flatMap(pin -> displayed.missions().stream()
                        .filter(entry -> pin.equals(ObjectivePins.Pin.of(entry, displayed.day()))).limit(1))
                .toList();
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
        return board != null && settings.pins().contains(ObjectivePins.Pin.of(entry, board.day()));
    }

    public static boolean canToggle(MissionPackets.Entry entry) {
        return MissionClient.board() != null && (pinned(entry) || !entry.reading() && !entry.claimed()
                && entry.lock().isEmpty() && (!entry.daily() || MissionClient.secondsUntilReset() > 0)
                && settings.pins().size() < ObjectivePins.MAX_PINS);
    }

    public static void toggle(MissionPackets.Entry entry) {
        var board = MissionClient.board();
        if (board == null || !canToggle(entry)) return;
        displayed = board;
        apply(settings.toggle(ObjectivePins.Pin.of(entry, board.day())));
    }

    public static int revision() {
        return revision;
    }

    @SuppressWarnings("deprecation")
    private static void render(Minecraft client, GuiGraphics graphics) {
        if (ExpeditionHud.active() || entries.isEmpty() || !settings.visible() || client.options.hideGui || client.screen != null
                || client.getDebugOverlay().showDebugScreen()
                || settings.hideInBattle() && CobblemonClient.INSTANCE.getBattle() != null) return;
        int width = Math.min(settings.width(), graphics.guiWidth() - 24);
        if (width < 80) return;
        int height = 16 + entries.size() * 18;
        int x = settings.corner().endsWith("right") ? graphics.guiWidth() - width - 12 : 12;
        int y = settings.corner().startsWith("bottom") ? Math.max(12, graphics.guiHeight() - height - 56) : 12;
        int background = (settings.opacity() * 255 / 100 << 24) | 0x162A24;
        graphics.fill(x, y, x + width, y + height, background);
        graphics.drawString(client.font, MissionClient.text("hud_title"), x + 6, y + 4, 0xFFEBC57B, false);
        y += 15;
        for (var entry : entries) {
            var counter = entry.progress() + "/" + entry.goal();
            int available = width - client.font.width(counter) - 22;
            var title = client.font.plainSubstrByWidth(entry.title(), available);
            graphics.drawString(client.font, title, x + 6, y, 0xFFF2F6EA, false);
            graphics.drawString(client.font, counter, x + width - 6 - client.font.width(counter), y, 0xFFC5D6C8, false);
            int track = width - 12;
            int fill = Math.clamp((int) ((long) track * entry.progress() / Math.max(1, entry.goal())), 0, track);
            graphics.fill(x + 6, y + 11, x + 6 + track, y + 14, 0xFF3A554D);
            graphics.fill(x + 6, y + 11, x + 6 + fill, y + 14, 0xFFEBC57B);
            y += 18;
        }
    }
}
