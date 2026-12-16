package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.pedrodalben.bigminecraftaddons.client.mission.MissionTrail;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MissionGlow {
    @Inject(method="shouldEntityAppearGlowing", at=@At("HEAD"), cancellable=true)
    private void bma$missionGlow(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (MissionTrail.highlight(entity)) result.setReturnValue(true);
    }
}
