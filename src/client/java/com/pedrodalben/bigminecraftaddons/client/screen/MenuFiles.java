package com.pedrodalben.bigminecraftaddons.client.screen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.JsonOps;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MenuFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID);
    private static final String DEFAULT = "treinador";
    private static final JsonPrimitive SERVICE = new JsonPrimitive("service");
    private static final JsonPrimitive JOBS = new JsonPrimitive("jobs");
    private static final JsonPrimitive RANKUP = new JsonPrimitive("rankup");
    private static final List<JsonPrimitive> LEGACY_RANK_LABELS = Stream.of("Confirmar promoção", "Promoção de treinador",
            "Ver ranks da Jornada", "Ranks de treinador").map(JsonPrimitive::new).toList();
    static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve(BigMinecraftAddons.MOD_ID).resolve("menus");
    private static final String TEMPLATE = "/assets/" + BigMinecraftAddons.MOD_ID + "/menus/%s.json";

    private MenuFiles() {}

    public static void register() {
        ServiceScreen.register();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("jornada").executes(context -> {
                var client = context.getSource().getClient();
                client.tell(() -> {
                    if (!com.pedrodalben.bigminecraftaddons.client.mission.MissionClient.openJourney())
                        open(client, DEFAULT, "jornada");
                });
                return 1;
            }));
            dispatcher.register(ClientCommandManager.literal("bmamenu")
                        .executes(context -> queueOpen(context.getSource().getClient(), DEFAULT))
                        .then(ClientCommandManager.argument("menu", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                                .executes(context -> queueOpen(context.getSource().getClient(),
                                        StringArgumentType.getString(context, "menu")))));
        });
    }

    public static void openDefault(Minecraft client) {
        if (PhoneClient.requestHome(client)) return;
        open(client, DEFAULT);
    }

    /** Includes the loading and legacy screens while an item-opened phone is navigating. */
    public static boolean isPhoneScreen(Screen screen) {
        return screen instanceof PhoneScreen || screen instanceof PhoneLoadingScreen || screen instanceof TrainerScreen;
    }

    static void openLegacyDefault(Minecraft client) {
        open(client, DEFAULT);
    }

    private static int queueOpen(Minecraft client, String name) {
        // Chat closes after dispatching its command. Open the screen on the next queued task.
        client.tell(() -> open(client, name));
        return 1;
    }

    private static void open(Minecraft client, String name) {
        open(client, name, null);
    }

    static void openTutorialTab(Minecraft client,String tab){open(client,DEFAULT,tab);}

    static void openServices(Minecraft client) {
        open(client, DEFAULT, "servicos");
    }

    static void openPhoneCentral(Minecraft client) {
        open(client, DEFAULT, null, true);
    }

    static void openPhoneJourney(Minecraft client) {
        open(client, DEFAULT, "jornada", true);
    }

    private static void open(Minecraft client, String name, String initialTab) {
        open(client, name, initialTab, false);
    }

    private static void open(Minecraft client, String name, String initialTab, boolean fromPhone) {
        if (client.player == null) {
            return;
        }
        if (!MenuDefinition.validId(name)) {
            client.player.displayClientMessage(text("unknown_menu", name), false);
            return;
        }

        Path file = DIRECTORY.resolve(name + ".json");
        try {
            if (DEFAULT.equals(name) && Files.notExists(file)) {
                createDefault(file);
            }
            if (Files.notExists(file)) {
                client.player.displayClientMessage(text("unknown_menu", name), false);
                return;
            }
            try (Reader source = Files.newBufferedReader(file)) {
                JsonElement document = JsonParser.parseReader(source);
                MenuDefinition menu = DEFAULT.equals(name) ? decodeDefault(document) : decode(document);
                if (initialTab != null) {
                    if (menu.tabs().stream().noneMatch(tab -> tab.id().equals(initialTab))) menu = bundled(DEFAULT);
                }
                show(client, menu, initialTab, fromPhone);
            }
        } catch (IOException | IllegalArgumentException | JsonParseException error) {
            LOGGER.warn("Error loading menu {}: {}", file, error.getMessage());
            client.player.displayClientMessage(text("invalid_menu", file.getFileName()), false);
            if (DEFAULT.equals(name)) {
                openBundled(client, initialTab, fromPhone);
            }
        }
    }

    private static void createDefault(Path file) throws IOException {
        Files.createDirectories(DIRECTORY);
        try (InputStream template = template(DEFAULT)) {
            Files.copy(template, file);
        } catch (FileAlreadyExistsException ignored) {
            // Keep the existing file if it was created after the presence check.
        }
    }

    private static void openBundled(Minecraft client, String initialTab, boolean fromPhone) {
        try {
            show(client, bundled(DEFAULT), initialTab, fromPhone);
        } catch (IOException | IllegalArgumentException | JsonParseException error) {
            LOGGER.error("Could not load bundled trainer menu", error);
        }
    }

    private static void show(Minecraft client, MenuDefinition menu, String initialTab, boolean fromPhone) {
        var tab = initialTab == null ? menu.tabs().getFirst() : menu.tab(initialTab);
        client.setScreen(new MenuScreen(menu, tab, fromPhone));
    }

    private static InputStream template(String name) throws IOException {
        String path = TEMPLATE.formatted(name);
        InputStream source = MenuFiles.class.getResourceAsStream(path);
        if (source == null) {
            throw new IOException("Missing bundled menu " + path);
        }
        return source;
    }

    private static MenuDefinition bundled(String name) throws IOException {
        try (Reader source = new InputStreamReader(template(name), StandardCharsets.UTF_8)) {
            var document = JsonParser.parseReader(source).getAsJsonObject();
            return decode(normalizeLegacyServices(document));
        }
    }

    private static MenuDefinition decodeDefault(JsonElement document) throws IOException {
        if (!(document instanceof JsonObject root)) return decode(document);
        var menu = decode(normalizeLegacyServices(root));
        JsonElement schema = root.get("schema_version");
        String version = schema == null ? "1" : schema.isJsonPrimitive() ? schema.getAsString() : "";
        String template = switch (version) {
            case "1", "2", "3" -> "treinador_v3";
            case "4", "5", "6" -> "treinador_v" + version;
            default -> null;
        };
        if (template == null) return menu;

        var original = bundled(template);
        var legacyTabs = original.tabs().stream()
                .filter(tab -> !List.of("1", "2").contains(version) || !tab.id().equals("chaves"))
                .filter(tab -> !version.equals("1") || !tab.id().equals("missoes"))
                .toList();
        if (!legacyTabs.equals(menu.tabs())) {
            // Preserve personal shortcuts. Add missing discovery and history tabs only to the Porto layout.
            var names=menu.tabs().stream().map(MenuDefinition.Tab::id).toList();
            if (!names.containsAll(List.of("inicio","jornada","diarias","desafios"))) return menu;
            var upgraded=new java.util.ArrayList<>(menu.tabs());
            for (var tab:bundled(DEFAULT).tabs()) {
                if (!names.contains(tab.id()) && List.of("porto","premios").contains(tab.id())) upgraded.add(tab);
            }
            if (upgraded.size()==names.size() || upgraded.size()>32) return menu;
            return new MenuDefinition(menu.title(),menu.icon(),menu.accent(),menu.theme(),List.copyOf(upgraded));
        }

        // Update the stock tabs in memory and keep the player's file and visual preferences.
        var season = bundled(DEFAULT);
        boolean earlyLayout = template.equals("treinador_v3");
        return new MenuDefinition(earlyLayout && original.title().equals(menu.title()) ? season.title() : menu.title(),
                earlyLayout && original.icon().equals(menu.icon()) ? season.icon() : menu.icon(),
                menu.accent(), menu.theme(), season.tabs());
    }

    private static JsonObject normalizeLegacyServices(JsonObject document) {
        var normalized = document.deepCopy();
        if (normalized.get("tabs") instanceof JsonArray tabs) {
            for (var element : tabs) {
                if (!(element instanceof JsonObject tab)) continue;
                normalizeLegacyServicesIn(tab.get("widgets"));
                normalizeLegacyServicesIn(tab.get("sidebar"));
            }
        }
        return normalized;
    }

    private static void normalizeLegacyServicesIn(JsonElement widgets) {
        if (!(widgets instanceof JsonArray list)) return;
        for (var element : list) {
            if (!(element instanceof JsonObject widget) || !SERVICE.equals(widget.get("type"))) continue;
            var command = widget.get("command");
            if (JOBS.equals(command)) {
                widget.addProperty("command", "easyvip");
                widget.addProperty("label", "VIPs da temporada");
                widget.addProperty("icon", "minecraft:amethyst_shard");
            } else if (RANKUP.equals(command) && LEGACY_RANK_LABELS.contains(widget.get("label"))) {
                // Stock v5 shipped with both promotion labels and rank labels.
                widget.addProperty("label", "Graduações da Jornada");
            }
        }
    }

    private static MenuDefinition decode(JsonElement document) {
        return MenuDefinition.CODEC.parse(JsonOps.INSTANCE, document)
                .getOrThrow(IllegalArgumentException::new);
    }

    private static List<String> names() {
        if (!Files.isDirectory(DIRECTORY)) {
            return List.of(DEFAULT);
        }
        try (Stream<Path> files = Files.list(DIRECTORY)) {
            var names = files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - 5))
                    .filter(MenuDefinition::validId);
            return Stream.concat(Stream.of(DEFAULT), names).distinct().sorted().toList();
        } catch (IOException error) {
            LOGGER.warn("Could not list menus in {}", DIRECTORY, error);
            return List.of(DEFAULT);
        }
    }

    static Component text(String key, Object... arguments) {
        return Component.translatable("screen.bigminecraftaddons.trainer_panel." + key, arguments);
    }
}
