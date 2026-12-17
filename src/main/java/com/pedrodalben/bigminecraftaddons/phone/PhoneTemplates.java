package com.pedrodalben.bigminecraftaddons.phone;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Strict validation of administrator-owned server configuration. */
final class PhoneTemplates {
    private static final Gson GSON = PhonePage.gson();
    private PhoneTemplates() {}

    record File(int schema, List<Template> pages, PhonePage.Theme theme) {}
    record Source(String name, String json) {}
    record Snapshot(Map<String, Template> pages, PhonePage.Theme theme) {}
    record Template(String id, String title, PhonePage.Orientation orientation, List<Entry> elements,
                    PhonePage.Theme theme, int gridColumns, PhonePage.Layout layout, String accessWhen) {}
    record Entry(String id, PhonePage.Kind kind, String label, String value, String binding,
                 String icon, String action, String command, String page, String visibleWhen) {}

    static Map<String, Template> parse(String json) {
        return parseSnapshot(json).pages();
    }

    static Snapshot parseSnapshot(String json) {
        return parseSources(List.of(new Source("phone.json", json)));
    }

    /** Pages across all files form one snapshot and can refer to one another. */
    static Snapshot parseSources(List<Source> sources) {
        if (sources == null || sources.isEmpty() || sources.size() > 65) {
            throw new IllegalArgumentException("quantidade de arquivos de menu inválida");
        }
        var templates = new java.util.ArrayList<Template>();
        PhonePage.Theme defaultTheme = PhonePage.Theme.defaults();
        int total = 0;
        for (int index = 0; index < sources.size(); index++) {
            var source = Objects.requireNonNull(sources.get(index));
            String json = source.json;
            if (json == null || json.length() > 256_000 || (total += json.length()) > 1_000_000) {
                throw new IllegalArgumentException(source.name + ": arquivo grande demais");
            }
            final com.google.gson.JsonElement tree;
            try {
                tree = com.google.gson.JsonParser.parseString(json);
            } catch (RuntimeException error) {
                throw new IllegalArgumentException(source.name + ": JSON inválido", error);
            }
            PhoneJsonSchema.validate(source.name, tree);
            final File file;
            try {
                file = GSON.fromJson(tree, File.class);
            } catch (RuntimeException error) {
                throw new IllegalArgumentException(source.name + ": dados inválidos", error);
            }
            if (file == null || file.schema != 1 || file.pages == null || templates.size() + file.pages.size() > 64) {
                throw new IllegalArgumentException(source.name + ": schema deve ser 1 e o conjunto deve conter até 64 páginas");
            }
            if (index > 0 && file.theme != null) {
                throw new IllegalArgumentException(source.name + ": o tema global pertence ao phone.json");
            }
            if (index == 0 && file.theme != null) defaultTheme = file.theme;
            templates.addAll(file.pages);
        }
        var pages = new LinkedHashMap<String, Template>();
        for (var template : templates) {
            if (template == null || !validResource(template.id) || template.title == null
                    || template.orientation == null || template.elements == null) {
                throw new IllegalArgumentException("página ou identificador inválido");
            }
            if (pages.putIfAbsent(template.id, template) != null) {
                throw new IllegalArgumentException("página duplicada: " + template.id);
            }
            if (template.accessWhen != null && !validResource(template.accessWhen)) {
                throw new IllegalArgumentException("condição de acesso inválida em " + template.id);
            }
            var elements = new java.util.ArrayList<PhonePage.Element>();
            for (var entry : template.elements) {
                if (entry == null || entry.id == null || entry.kind == null || entry.label == null) {
                    throw new IllegalArgumentException("componente inválido em " + template.id);
                }
                int targets = (entry.action != null ? 1 : 0) + (entry.command != null ? 1 : 0) + (entry.page != null ? 1 : 0);
                boolean pokemonAction = entry.kind == PhonePage.Kind.POKEMON && targets > 0;
                elements.add(new PhonePage.Element(entry.id, entry.kind, entry.label, empty(entry.value), empty(entry.icon), pokemonAction));
                if (entry.icon != null && !entry.icon.isBlank() && !validResource(entry.icon)) {
                    throw new IllegalArgumentException("ícone inválido em " + entry.id);
                }
                if (entry.binding != null && !validResource(entry.binding)) {
                    throw new IllegalArgumentException("fonte de dados inválida em " + entry.id);
                }
                if (entry.visibleWhen != null && !validResource(entry.visibleWhen)) {
                    throw new IllegalArgumentException("condição inválida em " + entry.id);
                }
                if (entry.kind == PhonePage.Kind.BUTTON || pokemonAction) {
                    if (targets != 1 || (entry.kind == PhonePage.Kind.BUTTON && entry.binding != null)) {
                        throw new IllegalArgumentException("componente sem ação única: " + entry.id);
                    }
                    if (entry.action != null && !validResource(entry.action)) throw new IllegalArgumentException("ação inválida: " + entry.id);
                    if (entry.page != null && !validResource(entry.page)) throw new IllegalArgumentException("destino inválido: " + entry.id);
                    if (entry.command != null && (entry.command.isBlank() || entry.command.length() > 256
                            || entry.command.indexOf('\n') >= 0 || entry.command.indexOf('\r') >= 0
                            || entry.command.indexOf('\0') >= 0)) throw new IllegalArgumentException("comando inválido: " + entry.id);
                } else if (targets != 0) {
                    throw new IllegalArgumentException("ação em componente que não é botão: " + entry.id);
                }
            }
            new PhonePage(template.title, template.orientation, elements, template.theme, template.gridColumns, template.layout).toJson();
        }
        if (!pages.containsKey("bigminecraftaddons:home")) throw new IllegalArgumentException("página inicial ausente");
        for (var template : pages.values()) {
            for (var entry : template.elements) {
                if (entry.page != null && !pages.containsKey(entry.page)) throw new IllegalArgumentException("página inexistente: " + entry.page);
            }
        }
        return new Snapshot(Map.copyOf(pages), defaultTheme);
    }

    private static boolean validResource(String value) {
        return value != null && value.length() <= 128 && value.contains(":") && ResourceLocation.tryParse(value) != null;
    }

    private static String empty(String value) { return Objects.requireNonNullElse(value, ""); }
}
