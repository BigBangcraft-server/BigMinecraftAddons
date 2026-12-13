package com.pedrodalben.bigminecraftaddons.item;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Server notification after a mystery-box prize is in the player's inventory. */
public record BoxReveal(ItemStack reward) implements CustomPacketPayload {
    public static final Type<BoxReveal> TYPE = new Type<>(BigMinecraftAddons.id("box_reveal"));
    private static final StreamCodec<RegistryFriendlyByteBuf, BoxReveal> CODEC =
            ItemStack.STREAM_CODEC.map(BoxReveal::new, BoxReveal::reward);

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
    }

    @Override public Type<BoxReveal> type() {
        return TYPE;
    }
}
