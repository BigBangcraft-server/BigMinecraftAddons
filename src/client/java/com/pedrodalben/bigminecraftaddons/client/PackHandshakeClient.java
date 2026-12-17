package com.pedrodalben.bigminecraftaddons.client;

import com.google.gson.JsonParser;
import com.pedrodalben.bigminecraftaddons.phone.PackHandshake;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;

/** Replies with only the mod IDs requested by the server. */
final class PackHandshakeClient {
    private PackHandshakeClient() {}

    static void register() {
        ClientLoginNetworking.registerGlobalReceiver(PackHandshake.CHANNEL, (client, handler, query, callbacks) -> {
            try {
                int count = query.readVarInt();
                if (count < 0 || count > 128) return CompletableFuture.completedFuture(null);
                var installed = new ArrayList<String[]>();
                var loader = FabricLoader.getInstance();
                for (int i = 0; i < count; i++) {
                    String id = query.readUtf(64);
                    loader.getModContainer(id).ifPresent(mod -> installed.add(new String[] {id, mod.getMetadata().getVersion().getFriendlyString()}));
                }
                var response = new FriendlyByteBuf(Unpooled.buffer());
                response.writeUtf(localVersion(), 64);
                response.writeVarInt(installed.size());
                for (var mod : installed) {
                    response.writeUtf(mod[0], 64);
                    response.writeUtf(mod[1], 64);
                }
                return CompletableFuture.completedFuture(response);
            } catch (RuntimeException error) {
                return CompletableFuture.completedFuture(null);
            }
        });
    }

    private static String localVersion() {
        try {
            var path = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons/modpack.json");
            if (Files.size(path) > 4096) return "";
            var value = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject().get("version").getAsString();
            return value.length() <= 64 ? value : "";
        } catch (Exception error) {
            return "";
        }
    }
}
