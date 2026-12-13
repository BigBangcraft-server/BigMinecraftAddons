package com.pedrodalben.bigminecraftaddons;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public enum Modules {
    PROFILE, ACHIEVEMENTS, WEEKLY_HUNTS, EVENTS, GROUPS, HUD, COMMUNITY, FIELD_ITEMS, INBOX, SEASON_PASS;

    private static final Set<Modules> ALL = Set.copyOf(EnumSet.allOf(Modules.class));
    private static Set<Modules> enabled = ALL;

    static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var file = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons").resolve("modules.json");
            try {
                if (Files.notExists(file)) {
                    Files.createDirectories(file.getParent());
                    var defaults = new JsonObject();
                    for (var module : values()) defaults.addProperty(module.name().toLowerCase(Locale.ROOT), true);
                    Files.writeString(file, defaults + "\n", StandardOpenOption.CREATE_NEW);
                }
                if (Files.size(file) > 4096) throw new IOException("Modules configuration exceeds 4 KiB");
                enabled = parse(Files.readString(file));
            } catch (IOException | RuntimeException failure) {
                enabled = ALL;
                LoggerFactory.getLogger("bigminecraftaddons/modules").warn("Could not load modules.json", failure);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> enabled = ALL);
    }

    static Set<Modules> parse(String json) {
        var result = EnumSet.allOf(Modules.class);
        for (var entry : JsonParser.parseString(json).getAsJsonObject().entrySet()) {
            var key = valueOf(entry.getKey().toUpperCase(Locale.ROOT));
            var value = entry.getValue();
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                throw new IllegalArgumentException("Expected a boolean for " + entry.getKey());
            }
            if (value.getAsBoolean()) result.add(key);
            else result.remove(key);
        }
        return Set.copyOf(result);
    }

    public boolean enabled() {
        return enabled.contains(this);
    }

    public boolean available(CommandSourceStack source) {
        if (enabled()) return true;
        source.sendFailure(Component.translatable("screen.bigminecraftaddons.module_disabled"));
        return false;
    }
}
