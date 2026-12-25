package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud;
import com.pedrodalben.bigminecraftaddons.client.mission.PortoLayout;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;

/** Only move the server-owned Porto objective. Arena and third-party boards keep their own layout. */
@Mixin(Gui.class)
abstract class PortoMapClearance {
    @WrapMethod(method = "displayScoreboardSidebar")
    private void bigminecraftaddons$belowMap(GuiGraphics graphics, Objective objective, Operation<Void> draw) {
        if (!"bbe_porto".equals(objective.getName()) || !ObjectiveHud.reservePortoMap()) {
            draw.call(graphics, objective);
            return;
        }
        var layout = PortoLayout.belowMap(graphics.guiHeight(),
                objective.getScoreboard().listPlayerScores(objective).size());
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(graphics.guiWidth(), layout.top(), 0);
            pose.scale(layout.scale(), layout.scale(), 1);
            pose.translate(-graphics.guiWidth(), -layout.vanillaTop(), 0);
            draw.call(graphics, objective);
        } finally {
            pose.popPose();
        }
    }
}
