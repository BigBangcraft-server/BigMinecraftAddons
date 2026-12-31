package com.pedrodalben.bigminecraftaddons.client.wardrobe;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

/** The same pack may also be served by the network. A server pack has higher priority. */
public final class AtelierPack implements ClientModInitializer {
    @Override public void onInitializeClient() {
        var container = FabricLoader.getInstance().getModContainer("bigminecraftaddons").orElseThrow();
        if (container.findPath("resourcepacks/trajes/pack.mcmeta").isPresent()) {
            ResourceManagerHelper.registerBuiltinResourcePack(NpcWardrobe.id("trajes"), container,
                    Component.literal("BigBangCraft • Trajes"), ResourcePackActivationType.DEFAULT_ENABLED);
        }
    }
}
