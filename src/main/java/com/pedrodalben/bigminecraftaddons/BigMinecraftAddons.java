package com.pedrodalben.bigminecraftaddons;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BigMinecraftAddons implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons");

    @Override
    public void onInitialize() {
        LOGGER.info("Big Minecraft Addons initialized");
    }
}
