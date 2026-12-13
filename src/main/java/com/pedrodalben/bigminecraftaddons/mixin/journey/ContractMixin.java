package com.pedrodalben.bigminecraftaddons.mixin.journey;

import com.pedrodalben.bigminecraftaddons.mission.Missions;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Essentials jobs API doesn't publish a successful contract claim event. */
@Pseudo
@Mixin(targets = "com.pedrodalben.bigbangessentials.jobs.contracts.JobContractService", remap = false)
abstract class ContractMixin {
    @Inject(method = "claimContract", at = @At("RETURN"), require = 0)
    private void bigminecraftaddons$claimed(ServerPlayer player, String id, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()) Missions.recordMilestone(player, "contrato");
    }
}
