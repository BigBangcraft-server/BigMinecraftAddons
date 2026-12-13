package com.pedrodalben.bigminecraftaddons.mixin.raid;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.pedrodalben.bigminecraftaddons.raid.RaidAccess;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(value = RaidJoinHelper.class, remap = false)
abstract class RaidJoinMixin {
    // Both host and guest commit here, after cancellable events and before any teleport.
    @WrapMethod(method = "addParticipant")
    private static boolean bigminecraftaddons$admit(Player player, UUID id, boolean host, boolean notify,
                                                   Operation<Boolean> original) {
        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(id);
        if (raid == null) {
            return false;
        }
        ItemStack key = RaidAccess.requireHeld(player, raid.boss().getTier());
        if (key.isEmpty() || !original.call(player, id, host, notify)) {
            return false;
        }

        RaidAccess.admit(player, id, key);
        return true;
    }
}
