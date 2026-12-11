package com.pedrodalben.bigminecraftaddons;

import com.mojang.serialization.Codec;
import com.pedrodalben.bigminecraftaddons.effect.AppetiteControlEffect;
import com.pedrodalben.bigminecraftaddons.item.MounjaroItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BigMinecraftAddons implements ModInitializer {
    public static final String MOD_ID = "bigminecraftaddons";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Holder<MobEffect> APPETITE_CONTROL = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, id("appetite_control"), new AppetiteControlEffect());
    public static final DataComponentType<Integer> MOUNJARO_DOSES = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("doses"), DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, MounjaroItem.MAX_DOSES))
                    .build());
    public static final Item MOUNJARO = Registry.register(
            BuiltInRegistries.ITEM, id("mounjaro"), new MounjaroItem(new Item.Properties().stacksTo(1)
                    .component(MOUNJARO_DOSES, MounjaroItem.MAX_DOSES)));

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(MOUNJARO));
        LOGGER.info("Big Minecraft Addons initialized");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
