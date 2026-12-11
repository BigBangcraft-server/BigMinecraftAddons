package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.item.MounjaroItem;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

public final class MounjaroAnimation {
    private MounjaroAnimation() {
    }

    public static float progress(LivingEntity entity, float partialTick) {
        return Mth.clamp((entity.getTicksUsingItem() + partialTick) / MounjaroItem.APPLICATION_TICKS, 0.0F, 1.0F);
    }

    public static float reach(float progress) {
        return ease(progress, 0.0F, 0.36F) * (1.0F - ease(progress, 0.87F, 1.0F));
    }

    public static float press(float progress) {
        return ease(progress, 0.50F, 0.65F) * (1.0F - ease(progress, 0.85F, 0.96F));
    }

    public static HumanoidArm armFor(LivingEntity entity, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
    }

    private static float ease(float progress, float start, float end) {
        float fraction = Mth.clamp((progress - start) / (end - start), 0.0F, 1.0F);
        return fraction * fraction * (3.0F - 2.0F * fraction);
    }
}
