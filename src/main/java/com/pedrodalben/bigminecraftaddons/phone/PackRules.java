package com.pedrodalben.bigminecraftaddons.phone;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Compatibility only. Values supplied by clients are not proof of integrity. */
record PackRules(int schema, String version, Map<String, String> required_mods) {
    static final int MAX_MODS = 128;
    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_-]{0,63}");
    private static final Pattern VERSION = Pattern.compile("[A-Za-z0-9.+_-]{1,64}");

    PackRules {
        if (schema != 1 || version == null || !VERSION.matcher(version).matches()
                || required_mods == null || required_mods.isEmpty() || required_mods.size() > MAX_MODS) {
            throw new IllegalArgumentException("versão ou lista de mods obrigatórios inválida");
        }
        var copy = new LinkedHashMap<String, String>();
        for (var entry : required_mods.entrySet()) {
            if (entry.getKey() == null || !MOD_ID.matcher(entry.getKey()).matches() || entry.getValue() == null
                    || !VERSION.matcher(entry.getValue()).matches()) throw new IllegalArgumentException("mod obrigatório inválido");
            copy.put(entry.getKey(), entry.getValue());
        }
        required_mods = Map.copyOf(copy);
    }

    static PackRules parse(String json) {
        if (json == null || json.length() > 32_000) throw new IllegalArgumentException("arquivo de versão inválido");
        try {
            PackRules rules = new Gson().fromJson(json, PackRules.class);
            if (rules == null) throw new IllegalArgumentException("arquivo vazio");
            return rules;
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("arquivo de versão inválido", error);
        }
    }

    String mismatch(String clientVersion, Map<String, String> installed) {
        if (!version.equals(clientVersion)) return "Modpack necessário: " + version + ". Atualize pelo launcher.";
        for (var requirement : required_mods.entrySet()) {
            if (!requirement.getValue().equals(installed.get(requirement.getKey()))) {
                return "Atualize o modpack. Mod necessário: " + requirement.getKey() + " " + requirement.getValue() + ".";
            }
        }
        return null;
    }
}
