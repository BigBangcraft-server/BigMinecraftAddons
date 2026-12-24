package com.pedrodalben.bigminecraftaddons.mixin.wings;

import com.pedrodalben.bigminecraftaddons.wings.WingServer;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class WingTeleportMixin {
    @Shadow public ServerPlayer player;

    // Includes same-world teleports, which do not fire AFTER_PLAYER_CHANGE_WORLD.
    @Inject(method = "teleport(DDDFFLjava/util/Set;)V", at = @At("HEAD"))
    private void wings$teleport(double x, double y, double z, float yaw, float pitch,
                                Set<RelativeMovement> flags, CallbackInfo ci) {
        WingServer.interrupt(player);
    }
}
