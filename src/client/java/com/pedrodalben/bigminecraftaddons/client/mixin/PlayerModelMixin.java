package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.MounjaroAnimation;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void bigminecraftaddons$poseApplicationArm(LivingEntity entity, float limbSwing, float limbAmount,
                                                       float ageInTicks, float headYaw, float headPitch, CallbackInfo callback) {
        if (!(entity instanceof Player player) || !player.isUsingItem() || !player.getUseItem().is(BigMinecraftAddons.MOUNJARO)) {
            return;
        }

        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        boolean rightHand = MounjaroAnimation.armFor(player, player.getUsedItemHand()) == HumanoidArm.RIGHT;
        ModelPart arm = rightHand ? model.rightArm : model.leftArm;
        ModelPart sleeve = rightHand ? model.rightSleeve : model.leftSleeve;
        float direction = rightHand ? 1.0F : -1.0F;
        float progress = MounjaroAnimation.progress(player, Mth.clamp(ageInTicks - player.tickCount, 0.0F, 1.0F));
        float reach = MounjaroAnimation.reach(progress);
        float press = MounjaroAnimation.press(progress);

        arm.xRot = Mth.lerp(reach, arm.xRot, -0.60F + 0.15F * press);
        arm.yRot = Mth.lerp(reach, arm.yRot, -direction * 0.10F);
        arm.zRot = Mth.lerp(reach, arm.zRot, -direction * 0.47F);
        sleeve.copyFrom(arm);
    }
}
