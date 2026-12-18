package com.pedrodalben.bigminecraftaddons;

import com.mojang.serialization.Codec;
import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import com.pedrodalben.bigminecraftaddons.dungeon.DungeonDisplay;
import com.pedrodalben.bigminecraftaddons.effect.AppetiteControlEffect;
import com.pedrodalben.bigminecraftaddons.hunt.WeeklyHunts;
import com.pedrodalben.bigminecraftaddons.group.TrainerGroups;
import com.pedrodalben.bigminecraftaddons.season.SeasonProgression;
import com.pedrodalben.bigminecraftaddons.event.EventCalendar;
import com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles;
import com.pedrodalben.bigminecraftaddons.item.MounjaroItem;
import com.pedrodalben.bigminecraftaddons.item.FieldItems;
import com.pedrodalben.bigminecraftaddons.item.FieldTools;
import com.pedrodalben.bigminecraftaddons.item.TrainerPhone;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.raid.RaidAccess;
import com.pedrodalben.bigminecraftaddons.raid.RaidKeyItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.loader.api.FabricLoader;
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
        Modules.init();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(MOUNJARO));
        RaidKeyItem.registerAll();
        FieldItems.register();
        FieldTools.init();
        TrainerPhone.register();
        if (FabricLoader.getInstance().isModLoaded("cobblemonraiddens")) {
            RaidAccess.init();
        }
        ServiceMenu.register();
        com.pedrodalben.bigminecraftaddons.phone.PhoneMenus.register();
        com.pedrodalben.bigminecraftaddons.phone.PhoneConfig.register();
        com.pedrodalben.bigminecraftaddons.phone.PackHandshake.register();
        com.pedrodalben.bigminecraftaddons.tutorial.Tutorials.init();
        DungeonDisplay.register();
        Missions.init();
        com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.init();
        TrainerProfiles.init();
        WeeklyHunts.init();
        TrainerInbox.init();
        EventCalendar.init();
        TrainerGroups.init();
        SeasonProgression.init();
        LOGGER.info("Big Minecraft Addons initialized");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
