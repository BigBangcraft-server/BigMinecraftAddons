package com.pedrodalben.bigminecraftaddons.wardrobe;

import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Only the two worn models. Never send the fitting room, balance or receipt mask to a viewer. */
public record AppearanceFrame(UUID owner, String head, String bag) implements CustomPacketPayload {
    public static final Type<AppearanceFrame> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "wardrobe/appearance_v1"));
    static final StreamCodec<FriendlyByteBuf, AppearanceFrame> CODEC = StreamCodec.of((b, f) -> {
        b.writeUUID(f.owner);
        b.writeUtf(f.head, 40);
        b.writeUtf(f.bag, 40);
    }, b -> new AppearanceFrame(b.readUUID(), b.readUtf(40), b.readUtf(40)));

    static AppearanceFrame from(UUID owner, Map<String, String> worn) {
        return new AppearanceFrame(owner, worn.getOrDefault("head", ""), worn.getOrDefault("mochila", ""));
    }

    @Override public Type<AppearanceFrame> type() { return TYPE; }
}
