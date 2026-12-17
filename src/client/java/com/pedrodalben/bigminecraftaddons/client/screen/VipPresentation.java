package com.pedrodalben.bigminecraftaddons.client.screen;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Decode only literal UI primitives. No local templates, component JSON, actions, URLs or paths. */
record VipPresentation(String title, String icon, String theme, int accent, int columns, int lines,
                       List<Group> groups, Map<String, String> labels) {
    record Group(String heading, List<Integer> slots, int columns, int lines, boolean highlight) {}
    record Tab(String label, String icon, int index) {}

    static Tab tab(String data) {
        var root = object(data, 384);
        only(root, "label", "icon", "index");
        return new Tab(text(root, "label", 16), icon(root), number(root.get("index"), 0, 31));
    }

    static VipPresentation parse(String data) {
        var root = object(data, 8192);
        only(root, "schema", "title", "icon", "theme", "accent", "columns", "lines", "groups", "labels");
        number(root.get("schema"), 1, 1);
        String theme = text(root, "theme", 9);
        String color = text(root, "accent", 7);
        require(Set.of("classic", "christmas", "trainer").contains(theme) && color.matches("#[a-fA-F0-9]{6}"));
        var ui = root.getAsJsonObject("labels");
        only(ui, "back", "central", "close", "email", "zoom");
        Map<String, String> labels = new HashMap<>();
        for (String key : List.of("back", "central", "close")) require(ui.has(key));
        for (String key : ui.keySet()) labels.put(key, text(ui, key, key.equals("email") ? 64 : 16));

        var groups = new ArrayList<Group>();
        var seen = new HashSet<Integer>();
        if (root.has("groups")) for (var row : root.getAsJsonArray("groups")) {
            var group = row.getAsJsonObject();
            only(group, "heading", "slots", "columns", "lines", "highlight");
            var slots = new ArrayList<Integer>();
            for (var entry : group.getAsJsonArray("slots")) {
                int slot = number(entry, 0, 53);
                require(seen.add(slot));
                slots.add(slot);
            }
            require(!slots.isEmpty());
            if (group.has("highlight")) require(group.getAsJsonPrimitive("highlight").isBoolean());
            groups.add(new Group(group.has("heading") ? text(group, "heading", 64) : null, List.copyOf(slots),
                    columns(group), lines(group), group.has("highlight") && group.get("highlight").getAsBoolean()));
        }
        return new VipPresentation(text(root, "title", 72), icon(root), theme,
                0xFF000000 | Integer.parseInt(color.substring(1), 16), columns(root), lines(root),
                List.copyOf(groups), Map.copyOf(labels));
    }

    static void verifyNavigation(JsonObject view, int back, boolean pagination) {
        require(view.has("back") && view.has("pagination") && view.getAsJsonPrimitive("back").isNumber()
                && view.getAsJsonPrimitive("pagination").isBoolean()
                && view.get("back").getAsInt() == back && view.get("pagination").getAsBoolean() == pagination);
    }

    static void verify(String page, String caption, String layout, String digest) {
        String source = page + "\n" + caption + "\n" + layout;
        require(com.google.common.hash.Hashing.sha256().hashString(source, StandardCharsets.UTF_8).toString().equals(digest));
    }

    private static JsonObject object(String json, int limit) {
        require(json != null && json.length() <= limit && json.getBytes(StandardCharsets.UTF_8).length <= limit);
        return JsonParser.parseString(json).getAsJsonObject();
    }
    private static void only(JsonObject object, String... allowed) {
        require(object != null && Set.of(allowed).containsAll(object.keySet()));
    }
    private static String icon(JsonObject object) {
        String id = text(object, "icon", 96);
        require(id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") && !id.contains("..") && !id.contains(":/") && !id.equals("minecraft:air"));
        return id;
    }
    private static int columns(JsonObject object) {
        return object.has("columns") ? number(object.get("columns"), 1, 4) : 2;
    }
    private static int lines(JsonObject object) {
        return object.has("lines") ? number(object.get("lines"), 0, 6) : 2;
    }
    private static int number(JsonElement value, int min, int max) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                && value.getAsString().matches("0|[1-9][0-9]?") && value.getAsInt() >= min && value.getAsInt() <= max);
        return value.getAsInt();
    }
    private static String text(JsonObject object, String key, int max) {
        require(object.has(key) && object.getAsJsonPrimitive(key).isString());
        String value = object.get(key).getAsString();
        require(!value.isBlank() && value.length() <= max && !value.contains("§")
                && value.codePoints().noneMatch(c -> Character.isISOControl(c)
                || Character.getType(c) == Character.FORMAT || Character.getType(c) == Character.SURROGATE));
        return value;
    }
    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid VIP presentation");
    }
}
