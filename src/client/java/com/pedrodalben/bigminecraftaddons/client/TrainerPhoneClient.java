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

public final class TrainerPhoneClient {
    private static final long TAP_MS = 210;
    private static final long OPEN_MS = 410;
    private static final long CLOSE_MS = 300;
    private static final long CLOSE_GRACE_MS = 150;
    private static Opening opening;
    private static Active active;
    private static Closing closing;
    private static long closedSince;

    private record Opening(LocalPlayer player, InteractionHand hand, ItemStack stack, long startedAt) {}
    private record Active(LocalPlayer player, InteractionHand hand, ItemStack stack) {}
    private record Closing(Active active, long startedAt) {}

    private TrainerPhoneClient() {}

    /** Current local opening progress for the item renderer. */
    public static float openingProgress(LocalPlayer player, InteractionHand hand, ItemStack stack) {
        if (PhoneMotion.reduced()) return 0;
        var current = opening;
        if (current != null && current.player == player && current.hand == hand && current.stack == stack) {
            return Math.clamp((Util.getMillis() - current.startedAt) / (float) OPEN_MS, 0.0F, 1.0F);
        }
        var held = active;
        if (held != null && held.player == player && held.hand == hand && held.stack == stack) return 1;
        var last = closing;
        if (last == null || last.active.player != player || last.active.hand != hand || last.active.stack != stack) return 0;
        return 1 - Math.clamp((Util.getMillis() - last.startedAt) / (float) CLOSE_MS, 0.0F, 1.0F);
    }

    static void init() {
        ItemProperties.register(TrainerPhone.ITEM, BigMinecraftAddons.id("phone_opening"),
                (stack, level, holder, seed) -> {
                    if (PhoneMotion.reduced()) return 0;
                    var current = opening;
                    if (current != null && current.player == holder && current.stack == stack) {
                        return Util.getMillis() - current.startedAt >= TAP_MS ? 2 : 1;
                    }
                    var held = active;
                    if (held != null && held.player == holder && held.stack == stack) return 2;
                    var last = closing;
                    if (last == null || last.active.player != holder || last.active.stack != stack) return 0;
                    float remaining = 1 - Math.clamp((Util.getMillis() - last.startedAt) / (float) CLOSE_MS, 0.0F, 1.0F);
                    return remaining > .5F ? 2 : remaining > 0 ? 1 : 0;
                });
        ClientPlayNetworking.registerGlobalReceiver(TrainerPhone.Open.TYPE, (packet, context) ->
                start(context.client(), packet.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(TrainerPhoneClient::tick);
    }

    private static void start(Minecraft client, InteractionHand hand) {
        var player = client.player;
        if (player == null || client.screen != null || opening != null) return;
        var stack = player.getItemInHand(hand);
        if (stack.is(TrainerPhone.ITEM)) {
            if (PhoneMotion.reduced()) {
                reset();
                MenuFiles.openDefault(client);
                return;
            }
            active = null;
            closing = null;
            closedSince = 0;
            opening = new Opening(player, hand, stack, Util.getMillis());
        }
    }

    private static void tick(Minecraft client) {
        tickClosing(client);
        var current = opening;
        if (current == null) return;
        var player = current.player;
        if (client.player != player || client.screen != null || !player.isAlive()
                || player.isSpectator() || player.getItemInHand(current.hand) != current.stack) {
            opening = null;
            return;
        }
        if (!PhoneMotion.reduced() && Util.getMillis() - current.startedAt < OPEN_MS) return;
        opening = null;
        active = PhoneMotion.reduced() ? null : new Active(player, current.hand, current.stack);
        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.58F, 1.35F);
        MenuFiles.openDefault(client);
    }

    private static void tickClosing(Minecraft client) {
        if (PhoneMotion.reduced()) {
            active = null;
            closing = null;
            closedSince = 0;
            return;
        }
        long now = Util.getMillis();
        if (closing != null) {
            var last = closing.active;
            if (!stillHeld(client, last)) closing = null;
            else if (MenuFiles.isPhoneScreen(client.screen)) {
                active = last;
                closing = null;
            } else if (client.screen != null || now - closing.startedAt >= CLOSE_MS) closing = null;
        }
        if (active == null) return;
        if (!stillHeld(client, active) || (client.screen != null && !MenuFiles.isPhoneScreen(client.screen))) {
            active = null;
            closedSince = 0;
        } else if (client.screen != null) closedSince = 0;
        else if (closedSince == 0) closedSince = now;
        else if (now - closedSince >= CLOSE_GRACE_MS) {
            closing = new Closing(active, now);
            active = null;
            closedSince = 0;
        }
    }

    private static boolean stillHeld(Minecraft client, Active phone) {
        return client.player == phone.player && phone.player.isAlive() && !phone.player.isSpectator()
                && phone.player.getItemInHand(phone.hand) == phone.stack;
    }

    private static void reset() {
        opening = null;
        active = null;
        closing = null;
        closedSince = 0;
    }
}
