package com.pedrodalben.bigminecraftaddons.client.wings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

final class WingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    WingLayer(PlayerRenderer renderer) { super(renderer); }

    @Override public void render(PoseStack matrices, MultiBufferSource buffers, int light, AbstractClientPlayer p,
             float swing, float stride, float partial, float age, float yaw, float pitch) {
        if (p.isInvisible() || p.isSpectator() || p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        boolean preview = p instanceof WingScreen.Mannequin;
        int index = p instanceof WingScreen.Mannequin model ? model.index : WingClient.DISPLAY.getOrDefault(p.getUUID(), -1);
        if (index < 0) return;
        if (index >= WingMesh.MODELS.length) return;
        var mesh = WingMesh.MODELS[index];
        if (mesh == null) return;
        boolean far = !preview && p.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 1024;
        var out = buffers.getBuffer(index == 3 ? RenderType.entityTranslucent(mesh.texture)
                : RenderType.entityCutoutNoCull(mesh.texture));
        float flap = (float) Math.sin(age * .115f + index);
        float spread = p.isFallFlying() ? 7 + 2*flap : (p.isCrouching() ? 58 : 31) + 5*flap;
        matrices.pushPose();
        getParentModel().body.translateAndRotate(matrices);
        // Keep both hinges at the outer top corners of an equipped backpack.
        boolean bag = !preview && com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas.visibleOn(p);
        matrices.translate(0, bag ? .205 : .27, bag ? .30 : .245);
        for (int side = -1; side <= 1; side += 2) {
            matrices.pushPose();
            matrices.translate(side*(bag ? .245 : .105), 0, 0);
            matrices.mulPose(Axis.YP.rotationDegrees(-side * spread));
            if (p.isFallFlying()) matrices.mulPose(Axis.XP.rotationDegrees(14));
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (p.isFallFlying() ? 16 : 2*flap)));
            float scale = p.isFallFlying() ? .055f : .048f;
            matrices.scale(side*scale, scale, scale);
            mesh.draw(matrices.last(), out, light, far);
            matrices.popPose();
        }
        matrices.popPose();
    }
}
