package com.pedrodalben.bigminecraftaddons.client.wardrobe;

import com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics;
import com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class FittingClient implements ClientModInitializer {
    private String head;
    private Mochilas.Selection bag;

    @Override public void onInitializeClient() {
        HeadCosmetics.register(p -> p == Minecraft.getInstance().player ? head : null, () -> head != null, () -> 32);
        Mochilas.register(p -> p == Minecraft.getInstance().player ? bag : null, () -> bag == null ? 0 : 32);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientPlayNetworking.registerGlobalReceiver(FittingFrame.TYPE, (frame, ctx) -> {
            var client = ctx.client();
            clear();
            for (var item : frame.items()) {
                if (!item.owned() || !item.worn()) continue;
                if (item.id().startsWith("head_")) head = item.id();
                if (item.id().startsWith("mochila_")) bag = new Mochilas.Selection(item.id(), false);
            }
            if (client.screen instanceof FittingScreen screen) {
                if (frame.items().isEmpty()) screen.onClose();
                else screen.update(frame);
            } else if (client.screen == null && !frame.items().isEmpty()) {
                client.setScreen(new FittingScreen(frame));
            }
        });
    }

    private void clear() { head = null; bag = null; }
}
