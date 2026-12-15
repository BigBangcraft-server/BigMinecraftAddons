package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ChestVisual;
import com.pedrodalben.bigminecraftaddons.client.dungeon.FarolChestModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisplayRenderer.ItemDisplayRenderer.class)
abstract class ExpeditionChestRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "bigminecraftaddons", "textures/entity/expedition/bau_farol.png");

    @Inject(method = "renderInner(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/world/entity/Display$ItemDisplay$ItemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V", at = @At("HEAD"), cancellable = true)
    private void expedition$chest(Display.ItemDisplay entity, Display.ItemDisplay.ItemRenderState state,
                                  PoseStack poses, MultiBufferSource buffers, int light, float tick, CallbackInfo ci) {
        if (!ChestVisual.marked(entity)) return;
        var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        var pose = poses.last();
        for (var v : FarolChestModel.VERTICES) {
            vertices.addVertex(pose, v.x(), v.y(), v.z()).setColor(255, 255, 255, 255)
                    .setUv(v.u(), v.v()).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(pose, v.nx(), v.ny(), v.nz());
        }
        ci.cancel();
    }
}
