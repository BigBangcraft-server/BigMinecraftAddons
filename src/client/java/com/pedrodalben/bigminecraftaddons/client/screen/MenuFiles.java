package com.pedrodalben.bigminecraftaddons.client.screen;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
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
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MenuFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID);
    private static final String DEFAULT = "treinador";
    static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve(BigMinecraftAddons.MOD_ID).resolve("menus");
    private static final String TEMPLATE = "/assets/" + BigMinecraftAddons.MOD_ID + "/menus/" + DEFAULT + ".json";

    private MenuFiles() {}

    public static void register() {
        ServiceScreen.register();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("jornada").executes(context -> {
                var client = context.getSource().getClient();
                client.tell(() -> open(client, DEFAULT, "jornada"));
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

    static void openServices(Minecraft client) {
        open(client, DEFAULT, "servicos");
    }

    private static void open(Minecraft client, String name, String initialTab) {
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
                MenuDefinition menu = decode(document);
                if (DEFAULT.equals(name)) {
                    menu = upgradeLegacyDefault(menu, document.getAsJsonObject().get("schema_version"));
                }
                if (initialTab != null) {
                    if (menu.tabs().stream().noneMatch(tab -> tab.id().equals(initialTab))) menu = bundled();
                    client.setScreen(new MenuScreen(menu, menu.tab(initialTab)));
                } else {
                    client.setScreen(new MenuScreen(menu));
                }
            }
        } catch (IOException | IllegalArgumentException | JsonParseException error) {
            LOGGER.warn("Error loading menu {}: {}", file, error.getMessage());
            client.player.displayClientMessage(text("invalid_menu", file.getFileName()), false);
            if (DEFAULT.equals(name)) {
                openBundled(client);
            }
        }
    }

    private static void createDefault(Path file) throws IOException {
        Files.createDirectories(DIRECTORY);
        try (InputStream template = template()) {
            Files.copy(template, file);
        } catch (FileAlreadyExistsException ignored) {
            // Keep the existing file if it was created after the presence check.
        }
    }

    private static void openBundled(Minecraft client) {
        try (Reader source = new InputStreamReader(template(), StandardCharsets.UTF_8)) {
            client.setScreen(new MenuScreen(decode(JsonParser.parseReader(source))));
        } catch (IOException | IllegalArgumentException | JsonParseException error) {
            LOGGER.error("Could not load bundled trainer menu", error);
        }
    }

    private static InputStream template() throws IOException {
        InputStream source = MenuFiles.class.getResourceAsStream(TEMPLATE);
        if (source == null) {
            throw new IOException("Missing bundled menu " + TEMPLATE);
        }
        return source;
    }

    private static MenuDefinition bundled() throws IOException {
        try (Reader source = new InputStreamReader(template(), StandardCharsets.UTF_8)) {
            return decode(JsonParser.parseReader(source));
        }
    }

    private static MenuDefinition upgradeLegacyDefault(MenuDefinition menu, JsonElement version) throws IOException {
        if (version != null && version.isJsonPrimitive() && version.getAsString().equals("4")) {
            try (var source = MenuFiles.class.getResourceAsStream(
                    "/assets/bigminecraftaddons/menus/treinador_v4.json")) {
                var original = decode(JsonParser.parseReader(new InputStreamReader(source, StandardCharsets.UTF_8)));
                if (original.tabs().equals(menu.tabs())) {
                    var season = bundled();
                    return new MenuDefinition(menu.title(), menu.icon(), menu.accent(), menu.theme(), season.tabs());
                }
            }
            return menu;
        }
        if (version != null && (!version.isJsonPrimitive() || !List.of("2", "3").contains(version.getAsString()))) {
            return menu;
        }
        try (Reader source = new InputStreamReader(MenuFiles.class.getResourceAsStream(
                "/assets/bigminecraftaddons/menus/treinador_v3.json"), StandardCharsets.UTF_8)) {
            MenuDefinition bundled = decode(JsonParser.parseReader(source));
            // Only augment the original tab layout in memory. Keep the user's file and styling intact.
            var legacyTabs = bundled.tabs().stream()
                    .filter(tab -> version != null && version.getAsString().equals("3") || !tab.id().equals("chaves"))
                    .filter(tab -> version != null || !tab.id().equals("missoes"))
                    .toList();
            if (!legacyTabs.equals(menu.tabs())) return menu;
            MenuDefinition season = bundled();
            return new MenuDefinition(menu.title().equals(bundled.title()) ? season.title() : menu.title(),
                    menu.icon().equals(bundled.icon()) ? season.icon() : menu.icon(),
                    menu.accent(), menu.theme(), season.tabs());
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
