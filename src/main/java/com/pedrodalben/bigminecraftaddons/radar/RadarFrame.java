package com.pedrodalben.bigminecraftaddons.radar;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Only entities already tracked by this player. No coordinates, species or event targets. */
public record RadarFrame(Set<UUID> known, Set<UUID> unknown) implements CustomPacketPayload {
    public static final Type<RadarFrame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "radar/visible_v1"));
    static final int LIMIT = 4096;
    static final StreamCodec<FriendlyByteBuf, RadarFrame> CODEC = StreamCodec.of((buf, frame) -> {
        buf.writeCollection(frame.known, (out, id) -> out.writeUUID(id));
        buf.writeCollection(frame.unknown, (out, id) -> out.writeUUID(id));
    }, buf -> new RadarFrame(readIds(buf), readIds(buf)));

    public RadarFrame {
        known = Set.copyOf(known);
        unknown = Set.copyOf(unknown);
    }

    private static Set<UUID> readIds(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > LIMIT) throw new IllegalArgumentException("Invalid radar frame size");
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < size; i++) ids.add(buf.readUUID());
        return ids;
    }

    public RadarPolicy.Signal signal(UUID uuid) {
        if (unknown.contains(uuid)) return RadarPolicy.Signal.UNKNOWN;
        return known.contains(uuid) ? RadarPolicy.Signal.SPECIES : RadarPolicy.Signal.HIDDEN;
    }

    @Override public Type<RadarFrame> type() { return TYPE; }
}
