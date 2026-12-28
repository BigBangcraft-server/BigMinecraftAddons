package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionHud;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionItems;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionKey;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionSkins;
import com.pedrodalben.bigminecraftaddons.client.mission.MissionClient;
import com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud;
import com.pedrodalben.bigminecraftaddons.client.screen.MenuFiles;
import com.pedrodalben.bigminecraftaddons.item.MounjaroItem;
import com.pedrodalben.bigminecraftaddons.item.FieldItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import org.lwjgl.glfw.GLFW;

public final class BigMinecraftAddonsClient implements ClientModInitializer {
    private static KeyMapping openPanel;
    private static KeyMapping terminal;

    public static String phoneKeyName() {
        return openPanel == null ? "" : openPanel.getTranslatedKeyMessage().getString();
    }

    @Override
    public void onInitializeClient() {
        SafariBallModel.init();
        com.pedrodalben.bigminecraftaddons.client.screen.TutorialClient.init();
        ItemProperties.register(BigMinecraftAddons.MOUNJARO, BigMinecraftAddons.id("doses"),
                (stack, level, entity, seed) -> MounjaroItem.doses(stack) / (float) MounjaroItem.MAX_DOSES);

        for (var item : FieldItems.animated()) {
            ItemProperties.register(item, BigMinecraftAddons.id("using"), (stack, level, holder, seed) -> {
                if (holder == null || holder.getUseItem() != stack) return 0f;
                return (float) holder.getTicksUsingItem() / Math.max(1, stack.getUseDuration(holder));
            });
        }

        MissionClient.init();
        com.pedrodalben.bigminecraftaddons.client.dialogue.DialogueClient.init();
        ExpeditionKey.init();
        ExpeditionItems.init();
        ExpeditionSkins.init();
        ExpeditionHud.init();
        ObjectiveHud.init();
        BoxRevealHud.init();
        PhoneMotion.init();
        TrainerPhoneClient.init();
        com.pedrodalben.bigminecraftaddons.client.screen.PhoneClient.register();
        PackHandshakeClient.register();
        MenuFiles.register();
        openPanel = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.bigminecraftaddons.trainer_panel", GLFW.GLFW_KEY_B, "key.categories.bigminecraftaddons"));
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            for (KeyMapping key : client.options.keyMappings) {
                if ("key.toms_storage.open_terminal".equals(key.getName())) {
                    terminal = key;
                    break;
                }
            }
        });

        // Tom's Storage 2.4.2 consumes clicks in the default phase. With duplicate
        // bindings Minecraft may deliver B to either mapping.
        var priority = BigMinecraftAddons.id("phone_priority");
        ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(priority, Event.DEFAULT_PHASE);
        ClientTickEvents.END_CLIENT_TICK.register(priority, client -> {
            if (client.player != null && client.screen == null && client.getOverlay() == null
                    && client.isWindowActive() && consumeSharedB(openPanel, terminal)) {
                openPhone(client);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ObjectiveHud.tick(client);
            while (openPanel.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    openPhone(client);
                }
            }
        });
    }

    static boolean consumeSharedB(KeyMapping phone, KeyMapping storage) {
        if (storage == null || !phone.isDefault() || !storage.same(phone)) return false;
        boolean clicked = false;
        while (storage.consumeClick()) clicked = true;
        while (phone.consumeClick()) clicked = true;
        return clicked;
    }

    private static void openPhone(Minecraft client) {
        MenuFiles.openDefault(client);
        if (client.screen != null) MissionClient.orientation("central");
    }
}
