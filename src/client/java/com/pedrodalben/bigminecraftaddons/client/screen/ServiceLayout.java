package com.pedrodalben.bigminecraftaddons.client.screen;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.slf4j.LoggerFactory;

/** Presentation only. Layouts can arrange existing slots, never authorize a click. */
record ServiceLayout(MenuDefinition.Caption title, ResourceLocation icon, MenuTheme theme, int accent,
                     Map<String, Page> pages) {
    private static final Map<String, Cached> CACHE = new HashMap<>();
    static final ServiceLayout GENERIC = new ServiceLayout(new MenuDefinition.Caption("", false),
            ResourceLocation.withDefaultNamespace("compass"), MenuTheme.CHRISTMAS, 0xFFEBC57B, Map.of());
    private static final Codec<ServiceLayout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MenuDefinition.Caption.CODEC.fieldOf("title").forGetter(ServiceLayout::title),
            MenuDefinition.ITEM_ID.fieldOf("icon").forGetter(ServiceLayout::icon),
            StringRepresentable.fromEnum(MenuTheme::values).optionalFieldOf("theme", MenuTheme.CHRISTMAS)
                    .forGetter(ServiceLayout::theme),
            MenuDefinition.COLOR.optionalFieldOf("accent", 0xFFEBC57B).forGetter(ServiceLayout::accent),
            Codec.unboundedMap(MenuDefinition.ID, Page.CODEC).fieldOf("pages").forGetter(ServiceLayout::pages)
    ).apply(instance, ServiceLayout::new));

    record Group(Optional<MenuDefinition.Caption> heading, List<Integer> slots, int columns, int lines,
                 boolean highlight) {
        static final Codec<Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MenuDefinition.Caption.CODEC.optionalFieldOf("heading").forGetter(Group::heading),
                Codec.intRange(0, 53).listOf(1, 54).fieldOf("slots").forGetter(Group::slots),
                Codec.intRange(1, 4).optionalFieldOf("columns", 2).forGetter(Group::columns),
                Codec.intRange(0, 6).optionalFieldOf("lines", 2).forGetter(Group::lines),
                Codec.BOOL.optionalFieldOf("highlight", false).forGetter(Group::highlight)
        ).apply(instance, Group::new));
    }

    record Buttons(MenuDefinition.Caption primary, MenuDefinition.Caption secondary) {
        static final Codec<Buttons> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MenuDefinition.Caption.CODEC.fieldOf("primary").forGetter(Buttons::primary),
                MenuDefinition.Caption.CODEC.fieldOf("secondary").forGetter(Buttons::secondary)
        ).apply(instance, Buttons::new));
    }

    record Page(List<Group> groups, Optional<MenuDefinition.Caption> empty, int columns, int lines,
                Optional<Buttons> buttons, Optional<Integer> playerPreviewSlot) {
        static final Page DEFAULT = new Page(List.of(), Optional.empty(), 2, 2, Optional.empty(), Optional.empty());
        static final Codec<Page> CODEC = RecordCodecBuilder.<Page>create(instance -> instance.group(
                Group.CODEC.listOf(0, 54).optionalFieldOf("groups", List.of()).forGetter(Page::groups),
                MenuDefinition.Caption.CODEC.optionalFieldOf("empty").forGetter(Page::empty),
                Codec.intRange(1, 4).optionalFieldOf("columns", 2).forGetter(Page::columns),
                Codec.intRange(0, 6).optionalFieldOf("lines", 2).forGetter(Page::lines),
                Buttons.CODEC.optionalFieldOf("buttons").forGetter(Page::buttons),
                Codec.intRange(0, 53).optionalFieldOf("player_preview_slot").forGetter(Page::playerPreviewSlot)
        ).apply(instance, Page::new)).validate(page -> {
            var slots = new HashSet<Integer>();
            for (Group group : page.groups) {
                for (int slot : group.slots) {
                    if (!slots.add(slot)) return DataResult.error(() -> "Duplicate service slot " + slot);
                }
            }
            return DataResult.success(page);
        });
    }

    private record Cached(FileTime modified, ServiceLayout layout) {}

    static ServiceLayout remote(String page, VipPresentation data) {
        ResourceLocation icon = ResourceLocation.parse(data.icon());
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(icon))
            throw new IllegalArgumentException("Unknown item");
        var groups = data.groups().stream().map(g -> new Group(
                Optional.ofNullable(g.heading()).map(s -> new MenuDefinition.Caption(s, false)),
                g.slots(), g.columns(), g.lines(), g.highlight())).toList();
        var grid = new Page(groups, Optional.empty(), data.columns(), data.lines(), Optional.empty(), Optional.empty());
        return new ServiceLayout(new MenuDefinition.Caption(data.title(), false), icon,
                MenuTheme.valueOf(data.theme().toUpperCase(java.util.Locale.ROOT)), data.accent(), Map.of(page, grid));
    }

    static ServiceLayout load(String namespace) {
        if ("easyvip".equals(namespace)) return GENERIC;
        // The namespace comes from the network. Only local bundled templates can create files.
        if (!MenuDefinition.validId(namespace)) return GENERIC;
        var file = MenuFiles.DIRECTORY.resolve("services").resolve(namespace + ".json");
        String resource = "/assets/" + BigMinecraftAddons.MOD_ID + "/menus/services/" + namespace + ".json";
        var template = ServiceLayout.class.getResource(resource);
        try {
            if (Files.notExists(file)) {
                if (template == null) return GENERIC;
                Files.createDirectories(file.getParent());
                try (var original = template.openStream()) {
                    Files.copy(original, file);
                }
            }
            var modified = Files.getLastModifiedTime(file);
            var cached = CACHE.get(namespace);
            if (cached != null && cached.modified.equals(modified)) return cached.layout;
            try (var reader = Files.newBufferedReader(file)) {
                var layout = read(reader);
                // Supply new pages for existing installations without replacing local styling.
                if (template != null) {
                    try (var bundled = new InputStreamReader(template.openStream(), StandardCharsets.UTF_8)) {
                        var defaults = read(bundled);
                        var pages = new HashMap<>(defaults.pages());
                        pages.putAll(layout.pages());
                        layout = new ServiceLayout(layout.title(), layout.icon(), layout.theme(), layout.accent(), Map.copyOf(pages));
                    }
                }
                CACHE.put(namespace, new Cached(modified, layout));
                return layout;
            }
        } catch (IOException | RuntimeException error) {
            LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID).warn("Invalid service layout {}: {}", file, error.getMessage());
            if (template != null) {
                try (var reader = new InputStreamReader(template.openStream(), StandardCharsets.UTF_8)) {
                    return read(reader);
                } catch (IOException | RuntimeException fallback) {
                    LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID).error("Invalid bundled layout {}", resource, fallback);
                }
            }
            return GENERIC;
        }
    }

    private static ServiceLayout read(Reader source) {
        return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(source)).getOrThrow(IllegalArgumentException::new);
    }
}
