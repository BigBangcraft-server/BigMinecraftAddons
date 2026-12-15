package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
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
        var data = entity.getItemStack().get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().getString("bbd_visual").equals("bau_farol")) return;
        var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        var pose = poses.last();
        // Coordinates address the original artwork directly, without placing it in the block atlas.
        face(vertices, pose, light, new float[][]{{-.57f,-.57f,-.57f},{.57f,-.57f,-.57f},{.57f,.57f,-.57f},{-.57f,.57f,-.57f}}, 3.94f,5.18f,8.02f,9.30f, 0,0,-1);
        face(vertices, pose, light, new float[][]{{.57f,-.57f,.57f},{-.57f,-.57f,.57f},{-.57f,.57f,.57f},{.57f,.57f,.57f}}, 10.08f,5.18f,14.11f,9.30f, 0,0,1);
        face(vertices, pose, light, new float[][]{{-.57f,-.57f,.57f},{-.57f,-.57f,-.57f},{-.57f,.57f,-.57f},{-.57f,.57f,.57f}}, 8.25f,5.18f,9.90f,9.30f, -1,0,0);
        face(vertices, pose, light, new float[][]{{.57f,-.57f,-.57f},{.57f,-.57f,.57f},{.57f,.57f,.57f},{.57f,.57f,-.57f}}, 14.15f,5.18f,15.85f,9.30f, 1,0,0);
        face(vertices, pose, light, new float[][]{{-.57f,.57f,-.57f},{.57f,.57f,-.57f},{.57f,.57f,.57f},{-.57f,.57f,.57f}}, .12f,.12f,3.90f,4.88f, 0,1,0);
        face(vertices, pose, light, new float[][]{{-.57f,-.57f,.57f},{.57f,-.57f,.57f},{.57f,-.57f,-.57f},{-.57f,-.57f,-.57f}}, .12f,5.18f,3.90f,9.30f, 0,-1,0);
        ci.cancel();
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, int light, float[][] p,
                             float x1,float y1,float x2,float y2,float nx,float ny,float nz) {
        float[][] uv={{x1,y2},{x2,y2},{x2,y1},{x1,y1}};
        for (int i=0;i<4;i++) out.addVertex(pose,p[i][0],p[i][1],p[i][2]).setColor(255,255,255,255)
                .setUv(uv[i][0]/16f,uv[i][1]/16f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose,nx,ny,nz);
    }
}
