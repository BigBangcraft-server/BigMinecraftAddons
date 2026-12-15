package com.pedrodalben.bigminecraftaddons.client.dungeon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Trainer details follow the vanilla head and torso poses independently. */
public final class ExpeditionOutfit {
    private static final ResourceLocation TEXTURE =
            BigMinecraftAddons.id("textures/models/armor/farol_3.png");
    private static final HumanoidModel<LivingEntity> DETAILS = bake();

    private ExpeditionOutfit() {}

    private static HumanoidModel<LivingEntity> bake() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -6.95F, -7.5F, 8, 1, 3), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-4.45F, 7.7F, -4.8F, 2, 2, 2)
                .texOffs(30, 0).addBox(2.45F, 7.7F, -4.8F, 2, 2, 2)
                .texOffs(0, 11).addBox(-5, 8, -3, 10, 1, 6, new CubeDeformation(0.08F)), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            head.addOrReplaceChild("antenna" + side, CubeListBuilder.create()
                    .texOffs(24, 0).addBox(-.5F, -3, -.5F, 1, 3, 1)
                    .texOffs(24, 6).addBox(-.5F, -4, -.5F, 1, 1, 1),
                    PartPose.offsetAndRotation(2.7F * side, -8.7F, -.5F, -.38F, 0, .48F * side));
            float x = side == 1 ? 0 : -2;
            body.addOrReplaceChild("wing" + side, CubeListBuilder.create()
                    .texOffs(40, 0).addBox(x, -2, 0, 2, 6, 1)
                    .texOffs(48, 0).addBox(x + 2 * side, -3, 0, 2, 5, 1)
                    .texOffs(56, 0).addBox(x + 4 * side, -3, 0, 2, 3, 1),
                    PartPose.offsetAndRotation(2.4F * side, 3.2F, 2.95F, 0, -.38F * side, -.38F * side));
        }
        for (String joint : new String[]{"left_arm", "right_arm", "left_leg", "right_leg"}) {
            root.addOrReplaceChild(joint, CubeListBuilder.create(), PartPose.ZERO);
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                              HumanoidModel<?> source, EquipmentSlot slot) {
        if (slot != EquipmentSlot.CHEST && slot != EquipmentSlot.HEAD) return;
        DETAILS.young = source.young;
        DETAILS.setAllVisible(false);
        if (slot == EquipmentSlot.HEAD) {
            DETAILS.head.copyFrom(source.head);
            DETAILS.head.visible = true;
        } else {
            DETAILS.body.copyFrom(source.body);
            DETAILS.body.visible = true;
        }
        ArmorRenderer.renderPart(pose, buffers, light, stack, DETAILS, TEXTURE);
    }
}
