package com.pedrodalben.bigminecraftaddons.notice;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

/** Announces only a player's first entry into this world. */
public final class FirstJoinAnnouncements implements ModInitializer {
    static boolean allowAnnouncement(String key) {
        return !key.equals("multiplayer.player.joined") && !key.equals("multiplayer.player.joined.renamed")
                && !key.equals("multiplayer.player.left");
    }

    static boolean firstEntry(Path world, String uuid) {
        return !Files.exists(world.resolve("playerdata").resolve(uuid + ".dat"))
                && !Files.exists(world.resolve("playerdata").resolve(uuid + ".dat_old"))
                && !Files.exists(world.resolve("stats").resolve(uuid + ".json"))
                && !Files.exists(world.resolve("advancements").resolve(uuid + ".json"));
    }

    @Override
    public void onInitialize() {
        ServerMessageEvents.ALLOW_GAME_MESSAGE.register((server, message, overlay) -> {
            if (message.getContents() instanceof TranslatableContents translated) {
                String key = translated.getKey();
                return allowAnnouncement(key);
            }
            return true;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            Path world = server.getWorldPath(LevelResource.ROOT);
            String uuid = player.getUUID().toString();
            if (!firstEntry(world, uuid)) return;
            server.getPlayerList().broadcastSystemMessage(Component.literal("§6✦ §e" + player.getGameProfile().getName()
                    + " §fentrou no servidor pela primeira vez! §aSeja bem-vindo(a)!"), false);
        });
    }
}
