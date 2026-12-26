package com.pedrodalben.bigminecraftaddons.effects;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Reuse the authorized visual tick. Only tracked players within render range receive this. */
public record ObservedEffect(UUID owner, EffectFrame visual) implements CustomPacketPayload {
    public static final Type<ObservedEffect> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "effects/observed_v1"));
    static final StreamCodec<FriendlyByteBuf, ObservedEffect> CODEC = StreamCodec.of((buf, frame) -> {
        buf.writeUUID(frame.owner);
        EffectFrame.CODEC.encode(buf, frame.visual);
    }, buf -> new ObservedEffect(buf.readUUID(), EffectFrame.CODEC.decode(buf)));

    @Override public Type<ObservedEffect> type() { return TYPE; }
}
