package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.MounjaroAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Z"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void bigminecraftaddons$aimAtAbdomen(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                                 HumanoidArm arm, PoseStack pose, MultiBufferSource buffers,
                                                 int light, CallbackInfo callback) {
        if (!(entity instanceof Player player) || !stack.is(BigMinecraftAddons.MOUNJARO) || !player.isUsingItem()
                || arm != MounjaroAnimation.armFor(player, player.getUsedItemHand())) {
            return;
        }

        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float progress = MounjaroAnimation.progress(player, partialTick);
        float reach = MounjaroAnimation.reach(progress);
        float press = MounjaroAnimation.press(progress);
        boolean right = arm == HumanoidArm.RIGHT;

        // Vanilla holds the generated sprite flat. Turn its turquoise tip toward the lower torso.
        pose.translate((right ? 0.116F : -0.129F) * reach, (0.187F + 0.075F * (1.0F - press)) * reach, 0.026F * reach);
        pose.mulPose(new Quaternionf().rotationZYX(
                (right ? -170.0F : -120.0F) * reach * Mth.DEG_TO_RAD,
                (right ? -45.0F : 30.0F) * reach * Mth.DEG_TO_RAD,
                (right ? -30.0F : 15.0F) * reach * Mth.DEG_TO_RAD));
    }
}
