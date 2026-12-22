package com.pedrodalben.bigminecraftaddons.mission;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Presentation only. Load both files before publishing new texts or menus. */
public record JourneyTexts(Map<String, String> notices, Map<String, String> rewards) {
    private static final String NOTICES = "notificacoes.json";
    private static final String REWARDS = "premios.json";
    private static final Pattern VARIABLE = Pattern.compile("\\{([a-z_]+)}");
    public static final JourneyTexts DEFAULT = new JourneyTexts(bundled(NOTICES), bundled(REWARDS));

    public JourneyTexts {
        notices = Map.copyOf(notices);
        rewards = Map.copyOf(rewards);
    }

    public static JourneyTexts load(Path config) throws IOException {
        var folder = config.resolve("textos/pt_br/jornada");
        return new JourneyTexts(read(folder.resolve(NOTICES), DEFAULT.notices, 240, true),
                read(folder.resolve(REWARDS), DEFAULT.rewards, 64, false));
    }

    private static Map<String, String> bundled(String name) {
        try (var resource = JourneyTexts.class.getResourceAsStream("/assets/bigminecraftaddons/journey/" + name)) {
            if (resource == null) throw new IllegalStateException("Modelo ausente: " + name);
            return parse(new InputStreamReader(resource, StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new IllegalStateException("Modelo inválido: " + name, error);
        }
    }

    private static Map<String, String> read(Path file, Map<String, String> defaults, int limit, boolean multiline)
            throws IOException {
        if (Files.notExists(file)) return defaults;
        try {
            if (Files.size(file) > 24_000) throw new IOException("arquivo muito grande");
            var overrides = parse(new StringReader(Files.readString(file)));
            var result = new HashMap<>(defaults);
            for (var entry : overrides.entrySet()) {
                var key = entry.getKey();
                var value = entry.getValue();
                var standard = defaults.get(key);
                if (standard == null) throw new IOException(key + ": chave desconhecida");
                int maxLength = switch (key) {
                    case "phone_help" -> 144;
                    case "claim", "stored" -> multiline ? limit : 32;
                    case "daily", "fixed", "received" -> multiline ? limit : 40;
                    default -> limit;
                };
                if (value.isBlank() || value.length() > maxLength || value.chars().anyMatch(
                        ch -> ch == '§' || Character.isISOControl(ch) && !(multiline && ch == '\n'))) {
                    throw new IOException(key + ": texto vazio, longo ou com caracteres de controle");
                }
                if (!variables(standard).equals(variables(value)) || VARIABLE.matcher(value).replaceAll("").matches(
                        "(?s).*[{}].*")) {
                    throw new IOException(key + ": variáveis esperadas " + variables(standard));
                }
                if (variables(standard).contains("missao") && value.lines().count() != 2) {
                    throw new IOException(key + ": use duas linhas para o título e a orientação");
                }
                result.put(key, value);
            }
            return Map.copyOf(result);
        } catch (IOException | IllegalStateException error) {
            throw new IOException(file + ": " + error.getMessage(), error);
        }
    }

    private static Map<String, String> parse(Reader source) throws IOException {
        var values = new HashMap<String, String>();
        try (var reader = new JsonReader(source)) {
            reader.setLenient(false);
            reader.beginObject();
            while (reader.hasNext()) {
                var key = reader.nextName();
                if (reader.peek() != JsonToken.STRING) throw new IOException(key + ": texto esperado");
                if (values.putIfAbsent(key, reader.nextString()) != null) throw new IOException(key + ": chave repetida");
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("conteúdo após o objeto");
        }
        return Map.copyOf(values);
    }

    private static Set<String> variables(String text) {
        var names = new HashSet<String>();
        VARIABLE.matcher(text).results().forEach(match -> names.add(match.group(1)));
        return names;
    }

    static String fill(String template, Map<String, String> values) {
        return VARIABLE.matcher(template).replaceAll(match ->
                java.util.regex.Matcher.quoteReplacement(values.get(match.group(1))));
    }

    public String notice(String key, Map<String, String> values) {
        return fill(notices.get(key), values);
    }

    public String reward(String key, Map<String, String> values) {
        return fill(rewards.get(key), values);
    }

    public String reward(String key) {
        return reward(key, Map.of());
    }
}
