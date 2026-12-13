package com.pedrodalben.bigminecraftaddons.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

record FieldPreferences(String incenseType, Optional<ResourceLocation> radarSpecies, Iv iv, long amuletUntil,
                        long fishingUntil) {
    static final Set<String> TYPES = Set.of("normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison",
            "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
    static final FieldPreferences EMPTY = new FieldPreferences("grass", Optional.empty(), Iv.HP, 0, 0);

    static final Codec<FieldPreferences> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("type", "grass").forGetter(FieldPreferences::incenseType),
            ResourceLocation.CODEC.optionalFieldOf("species").forGetter(FieldPreferences::radarSpecies),
            StringRepresentable.fromEnum(Iv::values).optionalFieldOf("iv", Iv.HP).forGetter(FieldPreferences::iv),
            Codec.LONG.optionalFieldOf("amulet_until", 0L).forGetter(FieldPreferences::amuletUntil),
            Codec.LONG.optionalFieldOf("fishing_until", 0L).forGetter(FieldPreferences::fishingUntil)
    ).apply(instance, FieldPreferences::new));

    enum Iv implements StringRepresentable {
        HP, ATTACK, DEFENCE, SPECIAL_ATTACK, SPECIAL_DEFENCE, SPEED;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    FieldPreferences incense(String type) {
        return new FieldPreferences(type, radarSpecies, iv, amuletUntil, fishingUntil);
    }

    FieldPreferences radar(ResourceLocation species) {
        return new FieldPreferences(incenseType, Optional.of(species), iv, amuletUntil, fishingUntil);
    }

    FieldPreferences chooseIv(Iv stat) {
        return new FieldPreferences(incenseType, radarSpecies, stat, amuletUntil, fishingUntil);
    }

    FieldPreferences amulet(long until) {
        return new FieldPreferences(incenseType, radarSpecies, iv, until, fishingUntil);
    }

    FieldPreferences fishing(long until) {
        return new FieldPreferences(incenseType, radarSpecies, iv, amuletUntil, until);
    }

    static int bonusCount(boolean active, int basicCount) {
        if (!active || basicCount < 4 || basicCount >= 64) return basicCount;
        return Math.min(64, basicCount + basicCount / 4);
    }
}
