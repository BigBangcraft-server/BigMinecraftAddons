package com.pedrodalben.bigminecraftaddons.mixin.raid;

import com.llamalad7.mixinextras.sugar.Local;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.util.RaidUtils;
import com.pedrodalben.bigminecraftaddons.raid.RaidAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(RaidCrystalBlock.class)
abstract class RaidCrystalBlockMixin {
    @Shadow(remap = false)
    private boolean startOrJoinRaid(Player player, BlockState state, RaidCrystalBlockEntity crystal, ItemStack key) {
        throw new AssertionError();
    }

    // After USE_ITEM_ON_CRYSTAL (e.g. Wishing Piece) and the null boss check, before any
    // native open/return/key path. This is still the hand and stack of the actual click.
    @Inject(method = "useItemOn", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/necro/raid/dens/common/blocks/entity/RaidCrystalBlockEntity;getUuid()Ljava/util/UUID;",
            remap = false))
    private void bigminecraftaddons$click(ItemStack clicked, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> result,
            @Local RaidCrystalBlockEntity crystal) {
        result.setReturnValue(ItemInteractionResult.FAIL);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(crystal.getUuid());
        var tier = (raid == null ? crystal.getRaidBoss() : raid.boss()).getTier();
        if (!RaidAccess.requireClick(player, tier, hand, clicked)) {
            return;
        }
        boolean returning = crystal.isPlayerParticipating(player);
        if (returning && (raid == null || raid.hasFailed(serverPlayer) || RaidUtils.isRaidDimension(level))) {
            player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.closed"), true);
            return;
        }

        // Never give the native queue a key to consume early or refund. RaidJoinMixin
        // charges the held stack when the host or guest is actually admitted.
        if (startOrJoinRaid(player, state, crystal, null)) {
            if (returning) {
                // Native re-entry teleports directly, skipping addParticipant.
                RaidAccess.admit(player, crystal.getUuid(), clicked);
            } else if (!crystal.isPlayerParticipating(player)) {
                RaidAccess.requested(player, crystal.getUuid());
            }
            result.setReturnValue(ItemInteractionResult.CONSUME);
        }
    }

    // A fallback interaction carries no proof of which hand was used.
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void bigminecraftaddons$denyFallback(CallbackInfoReturnable<InteractionResult> result) {
        result.setReturnValue(InteractionResult.FAIL);
    }
}
