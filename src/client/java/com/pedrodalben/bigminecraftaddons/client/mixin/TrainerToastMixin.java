package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.pedrodalben.bigminecraftaddons.client.screen.TrainerScreen;
import com.pedrodalben.bigminecraftaddons.client.screen.PhoneScreen;
import com.pedrodalben.bigminecraftaddons.client.screen.PodiumScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ToastComponent.class)
abstract class TrainerToastMixin {
    // Toasts render after screens. Leave the queue intact until the trainer panel closes.
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void bigminecraftaddons$deferTrainerToasts(GuiGraphics graphics, CallbackInfo callback) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof TrainerScreen || screen instanceof PhoneScreen || screen instanceof PodiumScreen) callback.cancel();
    }
}
