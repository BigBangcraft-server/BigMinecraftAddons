package com.pedrodalben.bigminecraftaddons.mixin.raid;

import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.network.packets.RequestResponsePacket;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.pedrodalben.bigminecraftaddons.raid.RaidAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = RequestResponsePacket.class, remap = false)
abstract class RaidRequestMixin {
    // RAID_JOIN sends the success overlay before checking the queue. Reject stale replies first.
    @Inject(method = "acceptRequest", at = @At("HEAD"), cancellable = true)
    private void bigminecraftaddons$validateRequest(ServerPlayer host, Player player, RaidCrystalBlockEntity den,
                                                    CallbackInfo callback) {
        if (!RaidAccess.validRequest(host, player, den.getUuid())) {
            host.displayClientMessage(Component.translatable("message.cobblemonraiddens.raid.request_time_out"), true);
            callback.cancel();
            return;
        }
        var tier = RaidHelper.ACTIVE_RAIDS.get(den.getUuid()).boss().getTier();
        if (RaidAccess.requireHeld(player, tier).isEmpty()) {
            RaidJoinHelper.removeFromQueue(player, false);
            RaidHelper.getRequest(host).removePlayer(player);
            host.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.guest_missing",
                    player.getDisplayName()), true);
            callback.cancel();
        }
    }
}
