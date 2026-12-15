package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.screen.MenuFiles;
import com.pedrodalben.bigminecraftaddons.item.TrainerPhone;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

final class TrainerPhoneClient {
    private static final long TAP_MS = 210;
    private static final long OPEN_MS = 410;
    private static Opening opening;

    private record Opening(LocalPlayer player, InteractionHand hand, ItemStack stack, long startedAt) {}

    private TrainerPhoneClient() {}

    static void init() {
        ItemProperties.register(TrainerPhone.ITEM, BigMinecraftAddons.id("phone_opening"),
                (stack, level, holder, seed) -> {
                    var current = opening;
                    if (current == null || current.player != holder || current.stack != stack) return 0;
                    return Util.getMillis() - current.startedAt >= TAP_MS ? 2 : 1;
                });
        ClientPlayNetworking.registerGlobalReceiver(TrainerPhone.Open.TYPE, (packet, context) ->
                start(context.client(), packet.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> opening = null);
        ClientTickEvents.END_CLIENT_TICK.register(TrainerPhoneClient::tick);
    }

    private static void start(Minecraft client, InteractionHand hand) {
        var player = client.player;
        if (player == null || client.screen != null || opening != null) return;
        var stack = player.getItemInHand(hand);
        if (stack.is(TrainerPhone.ITEM)) opening = new Opening(player, hand, stack, Util.getMillis());
    }

    private static void tick(Minecraft client) {
        var current = opening;
        if (current == null) return;
        var player = current.player;
        if (client.player != player || client.screen != null || !player.isAlive()
                || player.isSpectator() || player.getItemInHand(current.hand) != current.stack) {
            opening = null;
            return;
        }
        if (Util.getMillis() - current.startedAt < OPEN_MS) return;
        opening = null;
        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.58F, 1.35F);
        MenuFiles.openDefault(client);
    }
}
