package com.pedrodalben.bigminecraftaddons.phone;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Set;

/** Reject misspelled properties and coerced types before Gson builds a template. */
final class PhoneJsonSchema {
    private static final Set<String> FILE = Set.of("schema", "pages", "theme");
    private static final Set<String> PAGE = Set.of("id", "title", "orientation", "elements", "theme",
            "gridColumns", "layout", "accessWhen");
    private static final Set<String> ENTRY = Set.of("id", "kind", "label", "value", "binding", "icon",
            "action", "command", "page", "visibleWhen");
    private static final Set<String> THEME = Set.of("shell", "screen", "header", "accent", "card", "text", "muted", "wallpaper");
    private PhoneJsonSchema() {}

    static void validate(String name, JsonElement root) {
        var file = object(root, name, FILE);
        integer(file, "schema", name);
        theme(file.get("theme"), name + "/theme");
        var pages = file.get("pages");
        if (pages == null || !pages.isJsonArray()) throw new IllegalArgumentException(name + ": pages deve ser uma lista");
        int pageIndex = 0;
        for (var pageElement : pages.getAsJsonArray()) {
            String pagePath = name + "/pages[" + pageIndex++ + "]";
            var page = object(pageElement, pagePath, PAGE);
            strings(page, pagePath, Set.of("id", "title", "orientation", "layout", "accessWhen"));
            integer(page, "gridColumns", pagePath);
            theme(page.get("theme"), pagePath + "/theme");
            var entries = page.get("elements");
            if (entries == null || !entries.isJsonArray()) throw new IllegalArgumentException(pagePath + ": elements deve ser uma lista");
            int entryIndex = 0;
            for (var element : entries.getAsJsonArray()) {
                String entryPath = pagePath + "/elements[" + entryIndex++ + "]";
                var entry = object(element, entryPath, ENTRY);
                strings(entry, entryPath, ENTRY);
            }
        }
    }

    private static JsonObject object(JsonElement value, String path, Set<String> allowed) {
        if (value == null || !value.isJsonObject()) throw new IllegalArgumentException(path + ": deve ser um objeto");
        var object = value.getAsJsonObject();
        for (String name : object.keySet()) {
            if (!allowed.contains(name)) throw new IllegalArgumentException(path + ": campo desconhecido: " + name);
        }
        return object;
    }

    private static void theme(JsonElement value, String path) {
        if (value == null || value.isJsonNull()) return;
        strings(object(value, path, THEME), path, THEME);
    }

    private static void strings(JsonObject object, String path, Set<String> names) {
        for (String name : names) {
            var value = object.get(name);
            if (value != null && !value.isJsonNull()
                    && (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())) {
                throw new IllegalArgumentException(path + ": " + name + " deve ser texto");
            }
        }
    }

    private static void integer(JsonObject object, String name, String path) {
        var value = object.get(name);
        if (value == null || value.isJsonNull()) return;
        try {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw new ArithmeticException();
            value.getAsBigDecimal().intValueExact();
        } catch (ArithmeticException | NumberFormatException error) {
            throw new IllegalArgumentException(path + ": " + name + " deve ser um número inteiro", error);
        }
    }
}
