package com.pedrodalben.bigminecraftaddons.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

record FieldOptions(Optional<FishingZone> fishing, String expeditionMap) {
    static final FieldOptions DEFAULT = new FieldOptions(Optional.empty(), "farol");
    static final Codec<FieldOptions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FishingZone.CODEC.optionalFieldOf("fishing_zone").forGetter(FieldOptions::fishing),
            Codec.STRING.validate(value -> value.matches("[a-z0-9_-]{1,48}")
                    ? DataResult.success(value) : DataResult.error(() -> "Invalid expedition map"))
                    .optionalFieldOf("expedition_map", "farol").forGetter(FieldOptions::expeditionMap)
    ).apply(instance, FieldOptions::new));

    record FishingZone(ResourceLocation dimension, BlockPos min, BlockPos max) {
        static final Codec<FishingZone> CODEC = RecordCodecBuilder.<FishingZone>create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(FishingZone::dimension),
                BlockPos.CODEC.fieldOf("from").forGetter(FishingZone::min),
                BlockPos.CODEC.fieldOf("to").forGetter(FishingZone::max)
        ).apply(instance, FishingZone::new)).validate(zone -> ordered(zone.min.getX(), zone.max.getX())
                && ordered(zone.min.getY(), zone.max.getY()) && ordered(zone.min.getZ(), zone.max.getZ())
                ? DataResult.success(zone) : DataResult.error(() -> "Fishing zone bounds must be ordered and within 512 blocks"));

        boolean contains(ResourceLocation world, BlockPos pos) {
            return world.equals(dimension) && pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                    && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }

        private static boolean ordered(int low, int high) {
            return high >= low && (long) high - low <= 512;
        }
    }
}
