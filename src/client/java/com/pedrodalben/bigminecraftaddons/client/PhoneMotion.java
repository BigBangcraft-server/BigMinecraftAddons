package com.pedrodalben.bigminecraftaddons.client;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** A local accessibility preference; it never changes the server-owned menu contents. */
public final class PhoneMotion {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("bigminecraftaddons/phone-client.json");
    private static boolean reduced;

    private PhoneMotion() {}

    public static boolean reduced() { return reduced; }

    static void init() {
        if (Files.isRegularFile(FILE)) {
            try {
                var value = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8))
                        .getAsJsonObject().get("reducedMotion");
                reduced = value != null && value.isJsonPrimitive()
                        && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
            } catch (IOException | RuntimeException error) {
                LOGGER.warn("Não foi possível ler a preferência de movimento do celular", error);
            }
        }
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(literal("bmphone-movimento")
                        .then(literal("reduzido").executes(context -> set(context.getSource(), true)))
                        .then(literal("normal").executes(context -> set(context.getSource(), false)))));
    }

    private static int set(FabricClientCommandSource source, boolean value) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, "{\"reducedMotion\":" + value + "}\n", StandardCharsets.UTF_8);
        } catch (IOException error) {
            LOGGER.warn("Não foi possível salvar a preferência de movimento do celular", error);
            source.sendError(Component.literal("Não foi possível salvar a preferência de movimento."));
            return 0;
        }
        reduced = value;
        source.sendFeedback(Component.literal(value ? "Movimento do celular reduzido." : "Movimento do celular normal."));
        return 1;
    }
}
