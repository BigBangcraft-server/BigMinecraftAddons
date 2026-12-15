package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ChestVisual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
abstract class ExpeditionChestBlockRenderer {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"), cancellable = true)
    private void expedition$hideUnderlyingChest(BlockEntity block, float tick, PoseStack poses,
                                                MultiBufferSource buffers, int light, int overlay,
                                                CallbackInfo ci) {
        if (!(block instanceof ChestBlockEntity) || block.getLevel() == null) return;
        var pos = block.getBlockPos();
        var displays = block.getLevel().getEntitiesOfClass(Display.ItemDisplay.class,
                new AABB(pos).inflate(.01), item -> item.blockPosition().equals(pos)
                        && ChestVisual.marked(item));
        if (!displays.isEmpty()) ci.cancel();
    }
}
