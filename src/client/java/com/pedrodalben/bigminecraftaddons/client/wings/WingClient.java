package com.pedrodalben.bigminecraftaddons.client.wings;

import com.pedrodalben.bigminecraftaddons.wings.WingFrame;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

public final class WingClient implements ClientModInitializer {
    static final Map<UUID, Integer> DISPLAY = new HashMap<>();
    private static boolean predict;

    public static boolean equipped(int index) {
        var player = Minecraft.getInstance().player;
        return player != null && DISPLAY.getOrDefault(player.getUUID(), -1) == index;
    }

    public static boolean hasModel(int index) {
        return index > 0 && index < WingMesh.MODELS.length && WingMesh.MODELS[index] != null;
    }

    @Override public void onInitializeClient() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new WingMesh());
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(new WingLayer(player));
        });
        ClientPlayNetworking.registerGlobalReceiver(WingFrame.TYPE, (frame, ctx) -> {
            int index = frame.selection();
            if (index >= Wings.ALL.size() || index < -1) return;
            if (index < 0) DISPLAY.remove(frame.player());
            else DISPLAY.put(frame.player(), index);
            if (!ctx.player().getUUID().equals(frame.player())) return;
            predict = index >= 0 && frame.flight();
            if (frame.opensCollection() &&
                    !com.pedrodalben.bigminecraftaddons.client.screen.GemGalleryScreen.returnFromWing())
                ctx.client().setScreen(new WingScreen(frame));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            DISPLAY.clear();
            predict = false;
        });
        EntityElytraEvents.CUSTOM.register((entity, tick) -> entity.level().isClientSide
                && entity == Minecraft.getInstance().player && predict
                && !entity.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA));
    }
}
