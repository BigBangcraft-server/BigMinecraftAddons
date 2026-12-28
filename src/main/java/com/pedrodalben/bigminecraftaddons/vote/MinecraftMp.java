package com.pedrodalben.bigminecraftaddons.vote;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

final class MinecraftMp {
    private static final String SITE = "https://minecraft-mp.com/api/?";
    private static final int LIMIT = 128 * 1024;
    private final String key;

    MinecraftMp(String key) {
        this.key = key;
    }

    String pending(String name) throws IOException {
        String nick = URLEncoder.encode(name, StandardCharsets.UTF_8);
        String status = get("object=votes&element=claim&username=" + nick).strip();
        if (status.equals("0") || status.equals("2")) return null;
        if (!status.equals("1")) throw new IOException("Status Minecraft-MP inesperado");
        return event(get("object=servers&element=votes&format=json&limit=500"), name);
    }

    static String event(String body, String name) throws IOException {
        try {
            var votes = JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("votes");
            String found = null;
            for (var value : votes) {
                var row = value.getAsJsonObject();
                if (!row.get("nickname").getAsString().equalsIgnoreCase(name)) continue;
                if (!row.get("claimed").getAsString().equals("0")) continue;
                String raw = row.get("timestamp").getAsString();
                if (!raw.matches("[0-9]{1,19}") || found != null && !found.equals(raw)) return null;
                found = raw;
            }
            return found;
        } catch (RuntimeException badResponse) {
            throw new IOException("Resposta Minecraft-MP inválida");
        }
    }

    private String get(String query) throws IOException {
        var connection = (HttpsURLConnection) URI.create(SITE + query + "&key=" + key).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(3500);
        try {
            if (connection.getResponseCode() != 200) throw new IOException("API Minecraft-MP indisponível");
            try (var stream = connection.getInputStream()) {
                byte[] bytes = stream.readNBytes(LIMIT + 1);
                if (bytes.length > LIMIT) throw new IOException("Resposta Minecraft-MP excedeu o limite");
                return new String(bytes, StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}
