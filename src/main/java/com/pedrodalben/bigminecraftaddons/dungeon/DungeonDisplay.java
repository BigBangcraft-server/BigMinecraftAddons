package com.pedrodalben.bigminecraftaddons.dungeon;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.Modules;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/** Fabric entrypoint shared with BigBangDungeon. The addon never needs its classes. */
public final class DungeonDisplay implements BiPredicate<ServerPlayer, CompoundTag> {
    private static final String PREFIX = "bbd.skin.";
    private static final Pattern SKIN = Pattern.compile("(normal|sentinel|healer|guard|summoner|elite|cursed|vigia)[.][123]");

    public record Status(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(BigMinecraftAddons.id("dungeon_status_v1"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Status::new, Status::data).cast();

        @Override public Type<Status> type() { return TYPE; }
    }

    // Advertises support for the chest renderer independently of the optional HUD setting.
    public record ChestCapability(CompoundTag data) implements CustomPacketPayload {
        public static final Type<ChestCapability> TYPE = new Type<>(BigMinecraftAddons.id("dungeon_chest_v1"));
        private static final StreamCodec<RegistryFriendlyByteBuf, ChestCapability> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(ChestCapability::new, ChestCapability::data).cast();
        @Override public Type<ChestCapability> type() { return TYPE; }
    }

    public record Appearance(UUID entity, String skin) implements CustomPacketPayload {
        public static final Type<Appearance> TYPE = new Type<>(BigMinecraftAddons.id("dungeon_skin_v1"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Appearance> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Appearance::entity, ByteBufCodecs.stringUtf8(32), Appearance::skin, Appearance::new);

        @Override public Type<Appearance> type() { return TYPE; }
    }

    public static boolean valid(String key) {
        return SKIN.matcher(key).matches();
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Status.TYPE, Status.CODEC);
        PayloadTypeRegistry.playS2C().register(ChestCapability.TYPE, ChestCapability.CODEC);
        PayloadTypeRegistry.playS2C().register(Appearance.TYPE, Appearance.CODEC);
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity.getType() != EntityType.DROWNED && entity.getType() != EntityType.SKELETON) return;
            var tags = entity.getTags();
            if (tags.isEmpty() || tags.stream().noneMatch(t -> t.startsWith("run."))) return;
            for (String tag : tags) {
                if (!tag.startsWith(PREFIX)) continue;
                String key = tag.substring(PREFIX.length());
                if (valid(key) && ServerPlayNetworking.canSend(player, Appearance.TYPE)) {
                    ServerPlayNetworking.send(player, new Appearance(entity.getUUID(), key));
                    return;
                }
            }
        });
    }

    @Override
    public boolean test(ServerPlayer player, CompoundTag data) {
        if (!Modules.HUD.enabled() || !ServerPlayNetworking.canSend(player, Status.TYPE)) return false;
        ServerPlayNetworking.send(player, new Status(data));
        return true;
    }
}
