package com.pedrodalben.bigminecraftaddons.effect;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;

public final class AppetiteControlEffect extends MobEffect {
    public static final int DURATION_MINUTES = 30;
    public static final int DURATION_TICKS = DURATION_MINUTES * 60 * 20;
    public static final int EXHAUSTION_REDUCTION_PERCENT = 70;
    private static final float EXHAUSTION_MULTIPLIER = (100 - EXHAUSTION_REDUCTION_PERCENT) / 100.0F;

    public AppetiteControlEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x48DCC1);
    }

    public static float scaleExhaustion(Player player, float exhaustion) {
        return player.hasEffect(BigMinecraftAddons.APPETITE_CONTROL) ? exhaustion * EXHAUSTION_MULTIPLIER : exhaustion;
    }
}
