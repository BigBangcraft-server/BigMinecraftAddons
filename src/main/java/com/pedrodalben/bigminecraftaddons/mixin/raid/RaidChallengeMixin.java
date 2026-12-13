package com.pedrodalben.bigminecraftaddons.mixin.raid;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.necro.raid.dens.common.network.packets.RaidChallengePacket;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.util.IRaidAccessor;
import com.pedrodalben.bigminecraftaddons.raid.RaidAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(value = RaidChallengePacket.class, remap = false)
abstract class RaidChallengeMixin {
    @Shadow public abstract int targetedEntityId();

    @WrapMethod(method = "handle")
    private void bigminecraftaddons$checkBoss(ServerPlayer player, Operation<Void> original) {
        if (!(player.level().getEntity(targetedEntityId()) instanceof IRaidAccessor boss) || !boss.crd_isRaidBoss()) {
            original.call(player);
            return;
        }
        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(boss.crd_getRaidId());
        if (raid == null) {
            return;
        }
        if (raid.startDimension() == null) {
            // The player already paid at the den. A different den's admission is never valid.
            if (!RaidAccess.canChallenge(player, raid.getRaid())) {
                player.displayClientMessage(Component.translatable("message.cobblemonraiddens.raid.not_participating"), true);
                return;
            }
            original.call(player);
            return;
        }

        // /crd spawnboss has no crystal or join event. Pay only on the first successful battle.
        if (raid.isPlayerIn(player)) {
            original.call(player);
            return;
        }
        ItemStack key = RaidAccess.requireBossClick(player, raid);
        if (!key.isEmpty()) {
            original.call(player);
            if (raid.isPlayerIn(player)) {
                RaidAccess.consume(player, key, raid);
            }
        }
    }
}
