package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.MounjaroAnimation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Z"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void bigminecraftaddons$animateApplication(AbstractClientPlayer player, float partialTick, float pitch,
                                                       InteractionHand hand, float swing, ItemStack stack, float equip,
                                                       PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (!stack.is(BigMinecraftAddons.MOUNJARO) || !player.isUsingItem() || player.getUsedItemHand() != hand) {
            return;
        }

        float direction = MounjaroAnimation.armFor(player, hand) == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float progress = MounjaroAnimation.progress(player, partialTick);
        float reach = MounjaroAnimation.reach(progress);
        float press = MounjaroAnimation.press(progress);

        // Keep the center of the generated item in frame while it turns toward the torso.
        float pivotX = direction * 1.13F / 16.0F;
        float pivotY = 3.2F / 16.0F;
        float pivotZ = 1.13F / 16.0F;
        pose.translate(pivotX - direction * reach * (0.38F + 0.07F * press),
                pivotY + 0.165F * reach - 0.055F * press, pivotZ - 0.050F * reach);
        pose.mulPose(new Quaternionf().rotationZYX(
                direction * (116.0F * reach + 29.0F * press) * Mth.DEG_TO_RAD,
                direction * (53.0F * reach + 11.0F * press) * Mth.DEG_TO_RAD,
                (12.0F * reach + 14.0F * press) * Mth.DEG_TO_RAD));
        pose.translate(-pivotX, -pivotY, -pivotZ);
    }
}
