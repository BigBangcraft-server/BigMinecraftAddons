package com.pedrodalben.bigminecraftaddons.mission;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Server-owned overrides for the existing Portuguese dialogue. */
public final class DialogueTexts {
    private static volatile Map<String, String> overrides = Map.of();

    private DialogueTexts() {}

    public static String text(String key, String fallback) {
        return overrides.getOrDefault(key, fallback);
    }

    static void reset() {
        overrides = Map.of();
    }

    public static void reload() throws IOException {
        var path = FabricLoader.getInstance().getConfigDir()
                .resolve("bigminecraftaddons/dialogos.json");
        if (!Files.exists(path)) {
            overrides = Map.of();
            return;
        }
        if (Files.size(path) > 2_000_000) throw new IOException("dialogos.json excede 2 MB");
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            var json = JsonParser.parseReader(reader);
            if (!json.isJsonObject()) throw new IOException("dialogos.json deve ser um objeto");
            overrides = parse(json.getAsJsonObject());
        } catch (IllegalStateException | com.google.gson.JsonParseException error) {
            throw new IOException("dialogos.json inválido", error);
        }
    }

    static Map<String, String> parse(JsonObject json) throws IOException {
        var values = new HashMap<String, String>();
        for (var entry : json.entrySet()) {
            var key = entry.getKey();
            var value = entry.getValue();
            if (!key.matches("[a-z0-9_.-]{1,100}") || !value.isJsonPrimitive()
                    || !value.getAsJsonPrimitive().isString()) {
                throw new IOException("Chave ou texto inválido em dialogos.json: " + key);
            }
            var message = value.getAsString();
            if (message.isBlank() || message.length() > 2000
                    || ((key.startsWith("opcao.") || key.startsWith("tutorial.") && key.endsWith(".titulo"))
                            && (message.length() > 80 || message.contains("\n")))) {
                throw new IOException("Texto vazio ou longo em dialogos.json: " + key);
            }
            switch (key) {
                case "visita.p07", "tutorial.contratos.licao1.texto", "tutorial.contratos.licao2.texto",
                        "tutorial.safari.licao3.texto" -> message = MissionGuidance.directions(message);
            }
            values.put(key, message);
        }
        return Map.copyOf(values);
    }
}
