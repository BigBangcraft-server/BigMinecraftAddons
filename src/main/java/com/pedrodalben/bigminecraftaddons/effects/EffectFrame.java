package com.pedrodalben.bigminecraftaddons.effects;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record EffectFrame(ResourceLocation world, String aura, String trail, String pulse)
        implements CustomPacketPayload {
    public static final Type<EffectFrame> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "effects/self_v1"));
    static final StreamCodec<FriendlyByteBuf, EffectFrame> CODEC = StreamCodec.of((b, f) -> {
        b.writeResourceLocation(f.world);
        b.writeUtf(f.aura, 40);
        b.writeUtf(f.trail, 40);
        b.writeUtf(f.pulse, 40);
    }, b -> new EffectFrame(b.readResourceLocation(), b.readUtf(40), b.readUtf(40), b.readUtf(40)));
    @Override public Type<EffectFrame> type() { return TYPE; }
}
