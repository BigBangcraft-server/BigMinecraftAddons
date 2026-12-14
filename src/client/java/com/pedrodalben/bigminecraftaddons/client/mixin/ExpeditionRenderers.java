package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionSkins;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DrownedRenderer.class)
abstract class ExpeditionDrowned {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void expedition$texture(Zombie mob, CallbackInfoReturnable<ResourceLocation> ci) {
        var texture = ExpeditionSkins.texture(mob);
        if (texture != null) ci.setReturnValue(texture);
    }
}

@Mixin(SkeletonRenderer.class)
abstract class ExpeditionSkeleton {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/monster/AbstractSkeleton;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void expedition$texture(AbstractSkeleton mob, CallbackInfoReturnable<ResourceLocation> ci) {
        var texture = ExpeditionSkins.texture(mob);
        if (texture != null) ci.setReturnValue(texture);
    }
}

@Mixin(DrownedOuterLayer.class)
abstract class ExpeditionDrownedLayer {
    // The default second skin would paint vanilla seaweed over the custom masks and uniforms.
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/monster/Drowned;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void expedition$layer(PoseStack pose, MultiBufferSource buffers, int light, Drowned mob,
                                  float a, float b, float c, float d, float e, float f, CallbackInfo ci) {
        if (ExpeditionSkins.texture(mob) != null) ci.cancel();
    }
}
