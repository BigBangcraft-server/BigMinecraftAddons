package com.pedrodalben.bigminecraftaddons.client;

import com.google.gson.JsonParser;
import com.pedrodalben.bigminecraftaddons.phone.PackCheckPackets;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.loader.api.FabricLoader;

/** Replies with only the mod IDs requested by the server. */
final class PackHandshakeClient {
    private PackHandshakeClient() {}

    static void register() {
        ClientConfigurationNetworking.registerGlobalReceiver(PackCheckPackets.Query.TYPE, (query, context) -> {
            var installed = new HashMap<String, String>();
            var loader = FabricLoader.getInstance();
            for (String id : query.mods()) {
                loader.getModContainer(id).ifPresent(mod ->
                        installed.put(id, mod.getMetadata().getVersion().getFriendlyString()));
            }
            context.responseSender().sendPacket(new PackCheckPackets.Reply(localVersion(), installed));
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
