package com.pedrodalben.bigminecraftaddons.phone;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Optional pre-world login check enabled by a server-owned manifest. */
public final class PackHandshake {
    public static final ResourceLocation CHANNEL = BigMinecraftAddons.id("modpack_check_v1");
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID);
    private static volatile PackRules rules;
    private static volatile boolean invalid;

    private PackHandshake() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            rules = null;
            invalid = false;
            Path file = server.getServerDirectory().resolve("config/bigminecraftaddons/required-modpack.json");
            if (Files.notExists(file)) return;
            try {
                if (Files.size(file) > 64_000) throw new IOException("arquivo grande demais");
                rules = PackRules.parse(Files.readString(file));
            } catch (IOException | IllegalArgumentException error) {
                invalid = true;
                LOGGER.error("Manifesto do modpack inválido. Conexões serão recusadas até a correção.", error);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { rules = null; invalid = false; });
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> {
            PackRules current = rules;
            if (invalid) {
                handler.disconnect(Component.literal("A verificação do modpack está indisponível. Avise a equipe."));
            } else if (current != null) {
                var query = new FriendlyByteBuf(Unpooled.buffer());
                query.writeVarInt(current.required_mods().size());
                current.required_mods().keySet().forEach(id -> query.writeUtf(id, 64));
                sender.sendPacket(CHANNEL, query);
            }
        });
        ServerLoginNetworking.registerGlobalReceiver(CHANNEL, (server, handler, understood, buf, synchronizer, responseSender) -> {
            PackRules current = rules;
            if (current == null || invalid || !understood || buf == null) {
                handler.disconnect(Component.literal("Atualize seu modpack para entrar no servidor."));
                return;
            }
            try {
                String version = buf.readUtf(64);
                int count = buf.readVarInt();
                if (count < 0 || count > PackRules.MAX_MODS) throw new IllegalArgumentException("quantidade de mods inválida");
                var installed = new HashMap<String, String>();
                for (int i = 0; i < count; i++) {
                    String id = buf.readUtf(64);
                    String modVersion = buf.readUtf(64);
                    if (!current.required_mods().containsKey(id) || installed.putIfAbsent(id, modVersion) != null) {
                        throw new IllegalArgumentException("identificador inesperado");
                    }
                }
                String mismatch = current.mismatch(version, installed);
                if (mismatch != null) handler.disconnect(Component.literal(mismatch));
            } catch (RuntimeException error) {
                handler.disconnect(Component.literal("Não foi possível conferir o modpack. Atualize pelo launcher."));
            }
        });
    }
}
