package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.item.MounjaroItem;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.item.ItemProperties;

public final class BigMinecraftAddonsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemProperties.register(BigMinecraftAddons.MOUNJARO, BigMinecraftAddons.id("doses"),
                (stack, level, entity, seed) -> MounjaroItem.doses(stack) / (float) MounjaroItem.MAX_DOSES);
    }
}
