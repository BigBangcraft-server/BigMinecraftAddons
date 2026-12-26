package com.pedrodalben.bigminecraftaddons.wardrobe;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Private fitting room. The client never submits a receipt, slot or price. */
public record FittingFrame(List<Item> items) implements CustomPacketPayload {
    public record Item(String id, boolean owned, boolean worn) {}
    public FittingFrame { items = List.copyOf(items); }

    public static final Type<FittingFrame> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "wardrobe/private_v1"));
    static final StreamCodec<FriendlyByteBuf, FittingFrame> CODEC = StreamCodec.of((b, f) ->
        b.writeCollection(f.items, (buf, item) -> {
            buf.writeUtf(item.id, 40);
            buf.writeBoolean(item.owned);
            buf.writeBoolean(item.worn);
        }), b -> new FittingFrame(b.readCollection(FriendlyByteBuf.limitValue(java.util.ArrayList::new, 36),
            buf -> new Item(buf.readUtf(40), buf.readBoolean(), buf.readBoolean()))));
    @Override public Type<FittingFrame> type() { return TYPE; }
}
