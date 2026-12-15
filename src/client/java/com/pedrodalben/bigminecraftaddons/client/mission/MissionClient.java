package com.pedrodalben.bigminecraftaddons.client.mission;

import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

public final class MissionClient {
    private static final SystemToast.SystemToastId CLAIM_TOAST = new SystemToast.SystemToastId(3000);
    private static MissionPackets.Board board;
    private static boolean watching;
    private static boolean hudWatching;
    private static boolean claiming;
    private static long receivedAt;
    private static long lastRequest;
    private static long claimSentAt;

    private MissionClient() {}

    private static MissionPackets.Trail trail;
    public static MissionPackets.Trail trail() { return trail; }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.Trail.TYPE, (packet, context) -> trail = packet);
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            if (level.isClientSide && trail != null && !trail.cardUnlocked()
                    && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("rctmod:trainer_card")) {
                player.displayClientMessage(Component.literal("Capture um selvagem para liberar seu Card • /jornada"), false);
                return net.minecraft.world.InteractionResultHolder.fail(stack);
            }
            return net.minecraft.world.InteractionResultHolder.pass(stack);
        });
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.Board.TYPE, (packet, context) -> {
            if (!watching && !hudWatching) {
                return;
            }
            board = packet;
            receivedAt = System.nanoTime();
            if (packet.notice() != MissionPackets.Notice.NONE) {
                claiming = false;
                String key = packet.notice().name().toLowerCase(Locale.ROOT);
                SystemToast.addOrUpdate(context.client().getToasts(), CLAIM_TOAST,
                        text("title"), text("claim." + key));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            trail = null;
            watching = false;
            hudWatching = false;
            lastRequest = 0;
            claiming = false;
            board = null;
        });
    }

    public static boolean supported() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(MissionPackets.Watch.TYPE);
    }

    public static void watch(boolean enabled) {
        if (watching == enabled) {
            return;
        }
        watching = enabled;
        claiming = false;
        if (!watching && !hudWatching) board = null;
        if (supported()) {
            sendWatch(enabled);
        }
    }

    public static void tick() {
        long now = System.nanoTime();
        if (claiming && now - claimSentAt >= TimeUnit.SECONDS.toNanos(5)) {
            claiming = false;
        }
        if ((watching || hudWatching) && supported() && now - lastRequest >= TimeUnit.SECONDS.toNanos(2)
                && (board == null || (board.revision() > 0 && secondsUntilReset() == 0))) {
            if (watching) sendWatch(true);
            else sendHudWatch(true);
        }
    }

    public static void watchHud(boolean enabled) {
        enabled &= ClientPlayNetworking.canSend(MissionPackets.HudWatch.TYPE);
        if (enabled == hudWatching) return;
        hudWatching = enabled;
        if (!watching && !hudWatching) board = null;
        if (ClientPlayNetworking.canSend(MissionPackets.HudWatch.TYPE)) sendHudWatch(enabled);
    }

    private static void sendHudWatch(boolean enabled) {
        ClientPlayNetworking.send(new MissionPackets.HudWatch(enabled));
        lastRequest = System.nanoTime();
    }

    private static void sendWatch(boolean enabled) {
        ClientPlayNetworking.send(new MissionPackets.Watch(enabled));
        lastRequest = System.nanoTime();
    }

    public static MissionPackets.Board board() {
        return board;
    }

    public static long secondsUntilReset() {
        if (board == null) {
            return 0;
        }
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - receivedAt);
        return (Math.max(0, board.millisUntilReset() - elapsed) + 999) / 1000;
    }

    public static boolean claiming() {
        return claiming;
    }

    public static void claim(MissionPackets.Entry mission) {
        if (watching && !claiming && board != null && mission.canClaim()
                && (!mission.daily() || secondsUntilReset() > 0) && ClientPlayNetworking.canSend(MissionPackets.Claim.TYPE)) {
            claiming = true;
            claimSentAt = System.nanoTime();
            ClientPlayNetworking.send(new MissionPackets.Claim(mission.id(), mission.daily(), board.day(), board.revision()));
        }
    }

    public static Component text(String key, Object... arguments) {
        return Component.translatable("screen.bigminecraftaddons.missions." + key, arguments);
    }
}
