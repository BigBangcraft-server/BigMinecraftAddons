package com.pedrodalben.bigminecraftaddons.phone;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** A bounded, server-authored description of one phone page. */
public record PhonePage(String title, Orientation orientation, List<Element> elements, Theme theme, int gridColumns, Layout layout) {
    public static final int MAX_ELEMENTS = 64;
    public static final int MAX_JSON_LENGTH = 24_000;
    private static final Gson GSON = gson();

    static Gson gson() {
        return new GsonBuilder().registerTypeAdapter(Layout.class, (JsonDeserializer<Layout>) (value, type, context) -> {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw new JsonParseException("invalid layout");
            return switch (value.getAsString().toLowerCase(java.util.Locale.ROOT)) {
                case "list" -> Layout.LIST;
                case "dashboard" -> Layout.DASHBOARD;
                default -> throw new JsonParseException("invalid layout");
            };
        }).create();
    }

    public enum Orientation {
        @SerializedName(value = "portrait", alternate = {"PORTRAIT"}) PORTRAIT,
        @SerializedName(value = "landscape", alternate = {"LANDSCAPE"}) LANDSCAPE
    }
    public enum Layout {
        @SerializedName(value = "list", alternate = {"LIST"}) LIST,
        @SerializedName(value = "dashboard", alternate = {"DASHBOARD"}) DASHBOARD
    }
    public enum Kind {
        @SerializedName(value = "text", alternate = {"TEXT"}) TEXT,
        @SerializedName(value = "value", alternate = {"VALUE"}) VALUE,
        @SerializedName(value = "button", alternate = {"BUTTON"}) BUTTON,
        @SerializedName(value = "input", alternate = {"INPUT"}) INPUT,
        @SerializedName(value = "progress", alternate = {"PROGRESS"}) PROGRESS,
        @SerializedName(value = "pokemon", alternate = {"POKEMON"}) POKEMON,
        @SerializedName(value = "grid_cell", alternate = {"GRID_CELL"}) GRID_CELL
    }

    /** Colors and an optional resource-pack wallpaper are supplied by the server. */
    public record Theme(String shell, String screen, String header, String accent, String card,
                        String text, String muted, String wallpaper) {
        public Theme {
            shell = color(shell, "#D43A32");
            screen = color(screen, "#E8F0F5");
            header = color(header, "#133047");
            accent = color(accent, "#28DDF4");
            card = color(card, "#D2E2EC");
            text = color(text, "#172C3E");
            muted = color(muted, "#254D66");
            wallpaper = wallpaper == null ? "" : wallpaper;
            if (!wallpaper.isEmpty() && (wallpaper.length() > 128 || wallpaper.contains("..")
                    || !wallpaper.matches("[a-z0-9_.-]+:textures/[a-z0-9_./-]+\\.png"))) {
                throw new IllegalArgumentException("invalid wallpaper");
            }
        }

        private static String color(String value, String fallback) {
            if (value == null) return fallback;
            if (!value.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("invalid theme color");
            return value;
        }

        public static Theme defaults() { return new Theme(null, null, null, null, null, null, null, null); }
    }

    public record Element(String id, Kind kind, String label, String value, String icon, boolean actionable) {
        public Element {
            requireId(id);
            Objects.requireNonNull(kind, "kind");
            label = bounded(label, 96, "label");
            value = bounded(value == null ? "" : value, 240, "value");
            icon = bounded(icon == null ? "" : icon, 128, "icon");
            if (actionable && kind != Kind.POKEMON) throw new IllegalArgumentException("only a Pokémon portrait may be actionable");
        }

        public Element(String id, Kind kind, String label, String value, String icon) {
            this(id, kind, label, value, icon, false);
        }

        public boolean hasAction() { return kind == Kind.BUTTON || kind == Kind.POKEMON && actionable; }

        public static Element text(String id, String label, String value) {
            return new Element(id, Kind.TEXT, label, value, "");
        }

        public static Element value(String id, String label, String value, String icon) {
            return new Element(id, Kind.VALUE, label, value, icon);
        }

        public static Element button(String id, String label, String icon) {
            return new Element(id, Kind.BUTTON, label, "", icon);
        }

        public static Element input(String id, String label, String initialValue) {
            return new Element(id, Kind.INPUT, label, initialValue, "");
        }

        public static Element progress(String id, String label, String fraction) {
            return new Element(id, Kind.PROGRESS, label, fraction, "");
        }

        /** Value is a species identifier optionally followed by | and comma-separated aspects. */
        public static Element pokemon(String id, String label, String speciesAndAspects) {
            return new Element(id, Kind.POKEMON, label, speciesAndAspects, "");
        }

        public static Element pokemonButton(String id, String label, String speciesAndAspects) {
            return new Element(id, Kind.POKEMON, label, speciesAndAspects, "", true);
        }

        public static Element gridCell(String id, String label, String value, String icon) {
            return new Element(id, Kind.GRID_CELL, label, value, icon);
        }
    }

    public PhonePage {
        title = bounded(title, 96, "title");
        Objects.requireNonNull(orientation, "orientation");
        theme = theme == null ? Theme.defaults() : theme;
        layout = layout == null ? Layout.LIST : layout;
        elements = List.copyOf(elements);
        if (elements.size() > MAX_ELEMENTS) throw new IllegalArgumentException("too many elements");
        var ids = new HashSet<String>();
        for (var element : elements) {
            if (!ids.add(element.id())) throw new IllegalArgumentException("duplicate element id: " + element.id());
        }
        if (gridColumns < 0 || gridColumns > 5
                || (gridColumns == 0 && elements.stream().anyMatch(element -> element.kind() == Kind.GRID_CELL))) {
            throw new IllegalArgumentException("invalid grid columns");
        }
    }

    public PhonePage(String title, Orientation orientation, List<Element> elements) {
        this(title, orientation, elements, Theme.defaults(), 0, Layout.LIST);
    }

    public PhonePage(String title, Orientation orientation, List<Element> elements, Theme theme) {
        this(title, orientation, elements, theme, 0, Layout.LIST);
    }

    public PhonePage(String title, Orientation orientation, List<Element> elements, Theme theme, int gridColumns) {
        this(title, orientation, elements, theme, gridColumns, Layout.LIST);
    }

    public String toJson() {
        String result = GSON.toJson(this);
        if (result.length() > MAX_JSON_LENGTH) throw new IllegalArgumentException("page is too large");
        return result;
    }

    public static PhonePage fromJson(String json) {
        if (json == null || json.length() > MAX_JSON_LENGTH) throw new IllegalArgumentException("page is too large");
        try {
            var page = GSON.fromJson(json, PhonePage.class);
            if (page == null) throw new IllegalArgumentException("missing page");
            return page;
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("invalid phone page", error);
        }
    }

    private static String bounded(String value, int max, String name) {
        Objects.requireNonNull(value, name);
        if (value.length() > max || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("invalid " + name);
        }
        return value;
    }

    private static void requireId(String value) {
        if (value == null || !value.matches("[a-z0-9_.-]{1,64}")) throw new IllegalArgumentException("invalid element id");
    }
}
