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

/** Raised cloth and leather pieces, rendered on the same joints as the underlying armor. */
public final class ExpeditionOutfit {
    private static final ResourceLocation TEXTURE =
            BigMinecraftAddons.id("textures/models/armor/farol_3.png");
    private static final HumanoidModel<LivingEntity> DETAILS = bake();

    private ExpeditionOutfit() {}

    private static HumanoidModel<LivingEntity> bake() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create()
                // Scarf, belt, satchel, clasp and overlapping flap.
                .texOffs(15, 0).addBox(-5, -0.6F, -3.5F, 10, 3, 7)
                .texOffs(0, 11).addBox(-5, 8, -3, 10, 2, 6, new CubeDeformation(0.15F))
                .texOffs(0, 0).addBox(-0.5F, 7.6F, 3, 5, 4, 2)
                .texOffs(0, 7).addBox(1.5F, 8.7F, 4.6F, 1, 2, 1)
                .texOffs(25, 21).addBox(-0.5F, 7.5F, 4.3F, 5, 2, 1),
                PartPose.ZERO);
        for (boolean left : new boolean[]{false, true}) {
            String side = left ? "left_" : "right_";
            root.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                    .texOffs(33, 11).addBox(left ? -2 : -4, -3, -3, 6, 4, 6,
                            new CubeDeformation(0.2F)), PartPose.ZERO);
            root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                    .texOffs(0, 21).addBox(left ? -2 : -3, 5.9F, -3, 5, 2, 6,
                            new CubeDeformation(0.18F)), PartPose.ZERO);
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                              HumanoidModel<?> source, EquipmentSlot slot) {
        if (slot != EquipmentSlot.CHEST && slot != EquipmentSlot.FEET) return;
        // Only the posed joints for this slot are copied. Never mutate a shared vanilla model.
        DETAILS.young = source.young;
        DETAILS.setAllVisible(false);
        if (slot == EquipmentSlot.CHEST) {
            DETAILS.body.copyFrom(source.body);
            DETAILS.leftArm.copyFrom(source.leftArm);
            DETAILS.rightArm.copyFrom(source.rightArm);
            DETAILS.body.visible = DETAILS.leftArm.visible = DETAILS.rightArm.visible = true;
        } else {
            DETAILS.leftLeg.copyFrom(source.leftLeg);
            DETAILS.rightLeg.copyFrom(source.rightLeg);
            DETAILS.leftLeg.visible = DETAILS.rightLeg.visible = true;
        }
        ArmorRenderer.renderPart(pose, buffers, light, stack, DETAILS, TEXTURE);
    }
}
