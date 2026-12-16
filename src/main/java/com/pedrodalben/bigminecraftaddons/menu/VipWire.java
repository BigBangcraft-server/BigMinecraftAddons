package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Optional EasyVip bridge. No contact, checkout URL or QR in cleartext on the game channel. */
public record VipWire(String value) implements CustomPacketPayload {
    public static final Type<VipWire> TYPE = new Type<>(BigMinecraftAddons.id("vip_action_v2"));
    private static BiConsumer<ServerPlayer,String> receiver;

    public static void register() {
        PayloadTypeRegistry.playC2S().register(TYPE, ByteBufCodecs.stringUtf8(2048).map(VipWire::new,VipWire::value).cast());
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (packet,context) -> {
            if (receiver != null) receiver.accept(context.player(),packet.value());
        });
    }

    public static void listenV2(BiConsumer<ServerPlayer,String> consumer) { receiver = consumer; }
    @Override public String toString() { return "VipWire[redacted]"; }
    @Override public Type<VipWire> type() { return TYPE; }
}
