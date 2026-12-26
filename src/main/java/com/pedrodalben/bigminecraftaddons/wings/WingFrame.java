package com.pedrodalben.bigminecraftaddons.wings;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Only the owner receives collection replies. No custom serverbound payload. */
public record WingFrame(UUID player, int selection, boolean flight, int mask, boolean shop, int status)
        implements CustomPacketPayload {
    public static final int COLLECTION = 0x40;

    public boolean opensCollection() { return mask != 0 || (status & COLLECTION) != 0; }

    public int flightStatus() { return status & ~COLLECTION; }

    public static final Type<WingFrame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
        "bigminecraftaddons", "wings/state_v1"));
    static final StreamCodec<FriendlyByteBuf, WingFrame> CODEC = StreamCodec.of((buf, frame) -> {
        buf.writeUUID(frame.player).writeByte(frame.selection).writeBoolean(frame.flight)
            .writeShort(frame.mask).writeBoolean(frame.shop).writeByte(frame.status);
    }, buf -> new WingFrame(buf.readUUID(), buf.readByte(), buf.readBoolean(), buf.readUnsignedShort(),
            buf.readBoolean(), buf.readByte()));

    @Override public Type<WingFrame> type() { return TYPE; }
}
