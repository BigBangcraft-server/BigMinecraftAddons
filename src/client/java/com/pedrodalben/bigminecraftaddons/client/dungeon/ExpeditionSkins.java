package com.pedrodalben.bigminecraftaddons.client.dungeon;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.dungeon.DungeonDisplay;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class ExpeditionSkins {
    private record Skin(ResourceLocation drowned, ResourceLocation skeleton) {
        private Skin(String key) {
            this(path("drowned", key), path("skeleton", key));
        }

        private static ResourceLocation path(String type, String key) {
            return BigMinecraftAddons.id("textures/entity/expedition/" + type + "/" + key.replace('.', '_') + ".png");
        }
    }

    // Pair by UUID, never by name or reusable numeric entity id. Packets may precede spawn.
    private static final Map<UUID, Skin> tracked = new HashMap<>();
    private static final Map<String, Skin> skins = new HashMap<>();

    private ExpeditionSkins() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(DungeonDisplay.Appearance.TYPE, (packet, context) -> {
            if (DungeonDisplay.valid(packet.skin())) {
                tracked.put(packet.entity(), skins.computeIfAbsent(packet.skin(), Skin::new));
            }
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> tracked.remove(entity.getUUID()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tracked.clear());
    }

    public static ResourceLocation texture(Entity entity) {
        Skin skin = tracked.get(entity.getUUID());
        if (skin == null) return null;
        if (entity.getType() == EntityType.DROWNED) return skin.drowned();
        if (entity.getType() == EntityType.SKELETON) return skin.skeleton();
        return null;
    }
}
