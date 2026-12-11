package com.pedrodalben.bigminecraftaddons.mixin;

import com.pedrodalben.bigminecraftaddons.effect.AppetiteControlEffect;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
abstract class PlayerExhaustionMixin {
    @ModifyArg(method = "causeFoodExhaustion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float bigminecraftaddons$scaleActionExhaustion(float exhaustion) {
        return AppetiteControlEffect.scaleExhaustion((Player) (Object) this, exhaustion);
    }
}
