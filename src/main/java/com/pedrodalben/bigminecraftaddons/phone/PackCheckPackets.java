package com.pedrodalben.bigminecraftaddons.phone;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class PackCheckPackets {
    private PackCheckPackets() {}

    private static int count(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > PackRules.MAX_MODS) throw new IllegalArgumentException("quantidade de mods inválida");
        return count;
    }

    public record Query(List<String> mods) implements CustomPacketPayload {
        public static final Type<Query> TYPE = new Type<>(BigMinecraftAddons.id("modpack/query_v2"));
        public static final StreamCodec<FriendlyByteBuf, Query> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeVarInt(packet.mods.size());
            packet.mods.forEach(id -> buf.writeUtf(id, 64));
        }, buf -> {
            int size = count(buf);
            var mods = new ArrayList<String>(size);
            for (int i = 0; i < size; i++) mods.add(buf.readUtf(64));
            return new Query(List.copyOf(mods));
        });
        @Override public Type<Query> type() { return TYPE; }
    }

    public record Reply(String version, Map<String, String> mods) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(BigMinecraftAddons.id("modpack/reply_v2"));
        public static final StreamCodec<FriendlyByteBuf, Reply> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeUtf(packet.version, 64);
            buf.writeVarInt(packet.mods.size());
            packet.mods.forEach((id, version) -> {
                buf.writeUtf(id, 64);
                buf.writeUtf(version, 64);
            });
        }, buf -> {
            String version = buf.readUtf(64);
            int size = count(buf);
            var mods = new HashMap<String, String>();
            for (int i = 0; i < size; i++) {
                if (mods.putIfAbsent(buf.readUtf(64), buf.readUtf(64)) != null) {
                    throw new IllegalArgumentException("identificador de mod duplicado");
                }
            }
            return new Reply(version, Map.copyOf(mods));
        });
        @Override public Type<Reply> type() { return TYPE; }
    }
}
