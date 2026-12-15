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

/** The narrow belt follows the chest joint without expanding the arms or boots. */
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
                .texOffs(0, 11).addBox(-5, 8, -3, 10, 1, 6, new CubeDeformation(0.08F)), PartPose.ZERO);
        for (String joint : new String[]{"left_arm", "right_arm", "left_leg", "right_leg"}) {
            root.addOrReplaceChild(joint, CubeListBuilder.create(), PartPose.ZERO);
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                              HumanoidModel<?> source, EquipmentSlot slot) {
        if (slot != EquipmentSlot.CHEST) return;
        DETAILS.young = source.young;
        DETAILS.setAllVisible(false);
        DETAILS.body.copyFrom(source.body);
        DETAILS.body.visible = true;
        ArmorRenderer.renderPart(pose, buffers, light, stack, DETAILS, TEXTURE);
    }
}
