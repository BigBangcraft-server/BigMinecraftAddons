package com.pedrodalben.bigminecraftaddons.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.pedrodalben.bigminecraftaddons.effect.AppetiteControlEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FoodData.class)
abstract class FoodDataExhaustionMixin {
    // Natural regeneration adds exhaustion directly, bypassing Player.causeFoodExhaustion.
    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float bigminecraftaddons$scaleRegenerationExhaustion(float exhaustion, @Local(argsOnly = true) Player player) {
        return AppetiteControlEffect.scaleExhaustion(player, exhaustion);
    }
}
