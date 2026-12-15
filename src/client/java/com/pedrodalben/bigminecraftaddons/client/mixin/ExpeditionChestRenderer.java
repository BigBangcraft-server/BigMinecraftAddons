package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ChestVisual;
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
        // A narrow body, a raised rim and a faceted lid make a distinct chest silhouette.
        box(vertices, pose, light, -.44f, -.49f, -.44f, .44f, .04f, .44f,
                3.94f, 5.45f, 8.02f, 9.30f);
        box(vertices, pose, light, -.47f, .04f, -.47f, .47f, .12f, .47f,
                4.0f, .48f, 8.0f, 1.55f);
        float[] z = {-.46f, -.39f, -.23f, 0f, .23f, .39f, .46f};
        float[] y = {.12f, .27f, .38f, .43f, .38f, .27f, .12f};
        // The curved top is made of six strips so it remains consistent with Minecraft geometry.
        for (int i=0; i<z.length-1; i++) {
            float top1 = 4.88f - 4.76f * (i + 1) / (z.length - 1);
            float top2 = 4.88f - 4.76f * i / (z.length - 1);
            face(vertices, pose, light,
                    new float[][]{{-.45f,y[i],z[i]},{.45f,y[i],z[i]},
                            {.45f,y[i+1],z[i+1]},{-.45f,y[i+1],z[i+1]}},
                    .12f,top1,3.90f,top2, 0,1,0);
            float u1=3.94f+(8.02f-3.94f)*i/(z.length-1);
            float u2=3.94f+(8.02f-3.94f)*(i+1)/(z.length-1);
            face(vertices, pose, light,
                    new float[][]{{-.45f,.12f,z[i+1]},{-.45f,.12f,z[i]},
                            {-.45f,y[i],z[i]},{-.45f,y[i+1],z[i+1]}},
                    u1,.45f,u2,2.25f, -1,0,0);
            face(vertices, pose, light,
                    new float[][]{{.45f,.12f,z[i]},{.45f,.12f,z[i+1]},
                            {.45f,y[i+1],z[i+1]},{.45f,y[i],z[i]}},
                    u1,.45f,u2,2.25f, 1,0,0);
        }
        // A protruding latch catches light and hides the seam between the lid and body.
        box(vertices, pose, light, -.105f, -.10f, -.50f, .105f, .20f, -.435f,
                5.55f, 5.95f, 6.70f, 7.20f);
        ci.cancel();
    }

    private static void box(VertexConsumer out, PoseStack.Pose pose, int light,
                            float x1,float y1,float z1,float x2,float y2,float z2,
                            float u1,float v1,float u2,float v2) {
        face(out,pose,light,new float[][]{{x1,y1,z1},{x2,y1,z1},{x2,y2,z1},{x1,y2,z1}},u1,v1,u2,v2,0,0,-1);
        face(out,pose,light,new float[][]{{x2,y1,z2},{x1,y1,z2},{x1,y2,z2},{x2,y2,z2}},u1,v1,u2,v2,0,0,1);
        face(out,pose,light,new float[][]{{x1,y1,z2},{x1,y1,z1},{x1,y2,z1},{x1,y2,z2}},8.25f,5.18f,9.90f,9.30f,-1,0,0);
        face(out,pose,light,new float[][]{{x2,y1,z1},{x2,y1,z2},{x2,y2,z2},{x2,y2,z1}},14.15f,5.18f,15.85f,9.30f,1,0,0);
        face(out,pose,light,new float[][]{{x1,y2,z1},{x2,y2,z1},{x2,y2,z2},{x1,y2,z2}},.12f,.12f,3.9f,4.88f,0,1,0);
        face(out,pose,light,new float[][]{{x1,y1,z2},{x2,y1,z2},{x2,y1,z1},{x1,y1,z1}},.12f,5.18f,3.9f,9.30f,0,-1,0);
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, int light, float[][] p,
                             float x1,float y1,float x2,float y2,float nx,float ny,float nz) {
        float[][] uv={{x1,y2},{x2,y2},{x2,y1},{x1,y1}};
        for (int i=0;i<4;i++) out.addVertex(pose,p[i][0],p[i][1],p[i][2]).setColor(255,255,255,255)
                .setUv(uv[i][0]/16f,uv[i][1]/16f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose,nx,ny,nz);
    }
}
