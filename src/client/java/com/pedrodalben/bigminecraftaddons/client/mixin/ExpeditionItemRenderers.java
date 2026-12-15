package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionItems;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionOutfit;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The same material may serve different roles, including materials from other mods.
@Mixin(ItemRenderer.class)
abstract class ExpeditionItemRenderer {
    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void expedition$model(ItemStack stack, Level level, LivingEntity holder, int seed,
                                  CallbackInfoReturnable<BakedModel> ci) {
        var model = ExpeditionItems.model(stack, holder);
        if (model != null) ci.setReturnValue(model);
    }
}

// A global ArmorRenderer registration would also take over ordinary equipment.
// Reuse the posed vanilla armor mesh, with only the current slot visible.
@Mixin(HumanoidArmorLayer.class)
abstract class ExpeditionArmorLayer {
    @Inject(method = "renderArmorPiece", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;setPartVisibility(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/world/entity/EquipmentSlot;)V"),
            cancellable = true)
    private void expedition$armor(PoseStack pose, MultiBufferSource buffers, LivingEntity wearer,
                                  EquipmentSlot slot, int light, HumanoidModel<?> mesh, CallbackInfo ci) {
        var stack = wearer.getItemBySlot(slot);
        var texture = ExpeditionItems.worn(stack, slot);
        if (texture != null) {
            ArmorRenderer.renderPart(pose, buffers, light, stack, mesh, texture);
            if (ExpeditionItems.isTrainerLayer(texture)) {
                ExpeditionOutfit.render(pose, buffers, light, stack, mesh, slot);
            }
            ci.cancel();
        }
    }
}
