package com.pedrodalben.bigminecraftaddons.phone;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Verifies compatibility in configuration, which Velocity forwards during server switches. */
public final class PackHandshake {
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID);
    private static final ConfigurationTask.Type TASK = new ConfigurationTask.Type("bigminecraftaddons:modpack_check");
    private static final Map<ServerConfigurationPacketListenerImpl, PackRules> PENDING = new ConcurrentHashMap<>();
    private static volatile PackRules rules;
    private static volatile boolean invalid;

    private PackHandshake() {}

    public static void register() {
        PayloadTypeRegistry.configurationS2C().register(PackCheckPackets.Query.TYPE, PackCheckPackets.Query.CODEC);
        PayloadTypeRegistry.configurationC2S().register(PackCheckPackets.Reply.TYPE, PackCheckPackets.Reply.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            rules = null;
            invalid = false;
            var file = server.getServerDirectory().resolve("config/bigminecraftaddons/required-modpack.json");
            if (Files.notExists(file)) return;
            try {
                if (Files.size(file) > 64_000) throw new IOException("arquivo grande demais");
                rules = PackRules.parse(Files.readString(file));
            } catch (IOException | IllegalArgumentException error) {
                invalid = true;
                LOGGER.error("Manifesto do modpack inválido. Conexões serão recusadas até a correção.", error);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            rules = null;
            invalid = false;
            PENDING.clear();
        });
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (invalid) {
                handler.disconnect(Component.literal("A verificação do modpack está indisponível. Avise a equipe."));
                return;
            }
            PackRules current = rules;
            if (current == null) return;
            if (!ServerConfigurationNetworking.canSend(handler, PackCheckPackets.Query.TYPE)) {
                handler.disconnect(Component.literal("Atualize o BigMinecraftAddons para "
                        + current.required_mods().getOrDefault(BigMinecraftAddons.MOD_ID, "a versão do servidor")
                        + " e abra o perfil " + current.version() + "."));
                return;
            }
            handler.addTask(new ConfigurationTask() {
                @Override public Type type() { return TASK; }

                @Override public void start(java.util.function.Consumer<net.minecraft.network.protocol.Packet<?>> sender) {
                    PENDING.put(handler, current);
                    sender.accept(ServerConfigurationNetworking.createS2CPacket(
                            new PackCheckPackets.Query(List.copyOf(current.required_mods().keySet()))));
                    CompletableFuture.delayedExecutor(20, TimeUnit.SECONDS).execute(() -> server.execute(() -> {
                        if (PENDING.remove(handler, current)) {
                            handler.disconnect(Component.literal("A verificação do modpack expirou. Tente entrar novamente."));
                        }
                    }));
                }
            });
        });
        ServerConfigurationConnectionEvents.DISCONNECT.register((handler, server) -> PENDING.remove(handler));
        ServerConfigurationNetworking.registerGlobalReceiver(PackCheckPackets.Reply.TYPE, (reply, context) -> {
            var handler = context.networkHandler();
            PackRules current = PENDING.remove(handler);
            if (current == null) return;
            if (!current.required_mods().keySet().containsAll(reply.mods().keySet())) {
                handler.disconnect(Component.literal("Resposta inválida na verificação do modpack."));
                return;
            }
            String mismatch = current.mismatch(reply.version(), reply.mods());
            if (mismatch != null) {
                handler.disconnect(Component.literal(mismatch));
                return;
            }
            handler.completeTask(TASK);
        });
    }
}
