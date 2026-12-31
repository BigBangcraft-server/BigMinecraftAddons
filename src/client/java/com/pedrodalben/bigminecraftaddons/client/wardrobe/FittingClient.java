package com.pedrodalben.bigminecraftaddons.client.wardrobe;

import com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics;
import com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas;
import com.pedrodalben.bigminecraftaddons.wardrobe.AppearanceFrame;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import com.pedrodalben.bigminecraftaddons.client.screen.GemGalleryScreen;
import com.pedrodalben.bigminecraftaddons.client.screen.BenefitsScreen;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FittingClient implements ClientModInitializer {
    private final Map<UUID, String> heads = new HashMap<>();
    private final Map<UUID, Mochilas.Selection> bags = new HashMap<>();
    private boolean multiplayer;

    private void display(UUID id, String head, String bag) {
        if (head.isEmpty()) heads.remove(id);
        else heads.put(id, head);
        if (bag.isEmpty()) bags.remove(id);
        else bags.put(id, new Mochilas.Selection(bag, false));
    }

    @Override public void onInitializeClient() {
        BenefitsScreen.register();
        // Older servers still emit this tutorial on every open. Keep all denial and error messages.
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ALLOW_GAME.register((message,overlay) ->
                overlay || !message.getString().equals("Clique para mover a pilha ou use o botão direito para mover 1."));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            var client = net.minecraft.client.Minecraft.getInstance();
            if (!overlay && client.gameMode != null
                    && client.gameMode.getPlayerMode() != net.minecraft.world.level.GameType.SURVIVAL
                    && message.getString().equals("Não é possível abrir a mochila agora.")) {
                return net.minecraft.network.chat.Component.literal("Para abrir a mochila, entre no modo Sobrevivência.");
            }
            return message;
        });
        HeadCosmetics.register(p -> heads.get(p.getUUID()), () -> !heads.isEmpty(), () -> 32);
        Mochilas.register(p -> bags.get(p.getUUID()), () -> bags.isEmpty() ? 0 : 32);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            FittingScreen.clearShopFocus();
            GemGalleryScreen.consumePrivateReply();
            heads.clear();
            bags.clear();
            multiplayer = false;
        });
        ClientPlayNetworking.registerGlobalReceiver(AppearanceFrame.TYPE, (frame, ctx) -> {
            if (ctx.player().getUUID().equals(frame.owner())) multiplayer = true;
            display(frame.owner(), frame.head(), frame.bag());
        });
        ClientPlayNetworking.registerGlobalReceiver(FittingFrame.TYPE, (frame, ctx) -> {
            var client = ctx.client();
            // Compatibility with the private-only preview server. Never apply a focused card.
            if (!multiplayer) {
                String head = "", bag = "";
                for (var item : frame.items()) {
                    if (!item.owned() || !item.worn()) continue;
                    if (item.id().startsWith("head_")) head = item.id();
                    if (item.id().startsWith("mochila_")) bag = item.id();
                }
                display(ctx.player().getUUID(), head, bag);
            }
            BenefitsScreen.wardrobe(frame);
            boolean requestedByGallery = GemGalleryScreen.consumePrivateReply();
            if (client.screen instanceof BenefitsScreen) return;
            if (client.screen instanceof GemGalleryScreen gallery) {
                gallery.receive(frame);
            } else if (client.screen instanceof FittingScreen screen) {
                if (frame.items().isEmpty()) screen.onClose();
                else screen.update(frame);
            } else if (!requestedByGallery && client.screen == null && !frame.items().isEmpty()) {
                client.setScreen(new FittingScreen(frame, multiplayer));
            }
        });
    }
}
