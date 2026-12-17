package com.pedrodalben.bigminecraftaddons.raid;

import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.necro.raid.dens.common.util.IRaidAccessor;
import com.necro.raid.dens.common.util.RaidUtils;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Only loaded when Raid Dens is installed. All checks run on the server thread. */
public final class RaidAccess {
    private static final int BOSS_CLICK_SECONDS = 15;

    // Raid Dens tracks its queue by player only. A late reply must still match the requested den.
    private static AttachmentType<Visit> visit;
    private static AttachmentType<BossClick> bossClick;
    private static AttachmentType<PaidAttempt> paidAttempt;

    private record PaidAttempt(UUID receipt, RaidBoss boss) {}

    record BossClick(UUID raid, long tick) {
        boolean valid(UUID id, long now) {
            return raid.equals(id) && now >= tick && now - tick < BOSS_CLICK_SECONDS * 20;
        }
    }

    record Visit(UUID den, boolean paid) {
        boolean requested(UUID id) {
            return !paid && den.equals(id);
        }

        boolean admitted(UUID id) {
            return paid && den.equals(id);
        }
    }

    private RaidAccess() {}

    public static void init() {
        visit = AttachmentRegistry.create(BigMinecraftAddons.id("raid_visit"));
        bossClick = AttachmentRegistry.create(BigMinecraftAddons.id("raid_boss_click"));
        paidAttempt = AttachmentRegistry.create(BigMinecraftAddons.id("paid_raid_attempt"));
        RaidEvents.RAID_BATTLE_END.subscribe(event -> {
            var paid = event.player().getAttached(paidAttempt);
            if (paid == null || paid.boss() != event.raidBoss()) return;
            event.player().removeAttached(paidAttempt);
            if (event.isWin()) TrainerProfiles.raidWon(event.player(), paid.receipt(),
                    tierNumber(event.raidBoss().getTier()));
        });
        // A directly spawned boss has no crystal. Its normal challenge packet carries no hand.
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(entity instanceof IRaidAccessor boss) || !boss.crd_isRaidBoss()
                    || RaidUtils.isRaidDimension(level) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(boss.crd_getRaidId());
                if (raid == null || raid.startDimension() == null || raid.isPlayerIn(serverPlayer)) {
                    return InteractionResult.PASS;
                }
                player.removeAttached(bossClick);
                if (requireClick(player, raid.boss().getTier(), hand, player.getItemInHand(hand))) {
                    player.setAttached(bossClick, new BossClick(raid.getRaid(), level.getGameTime()));
                    player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.ready",
                            BOSS_CLICK_SECONDS).withStyle(ChatFormatting.GREEN), true);
                }
            }
            return InteractionResult.SUCCESS;
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> {
            player.removeAttached(bossClick);
            // Native membership can outlive a trip, e.g. while other players are still in the den.
            if (RaidUtils.isRaidDimension(from)) {
                player.removeAttached(visit);
                player.removeAttached(paidAttempt);
            }
        });
    }

    public static void requested(Player player, UUID den) {
        player.setAttached(visit, new Visit(den, false));
        player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.waiting")
                .withStyle(ChatFormatting.GOLD), true);
    }

    public static void admit(Player player, UUID den, ItemStack key) {
        consume(player, key, RaidHelper.ACTIVE_RAIDS.get(den));
        player.setAttached(visit, new Visit(den, true));
    }

    public static boolean canChallenge(Player player, UUID den) {
        Visit current = player.getAttached(visit);
        return current != null && current.admitted(den) && RaidJoinHelper.isParticipating(player, den)
                && RaidUtils.isRaidDimension(player.level());
    }

    public static boolean validRequest(ServerPlayer host, Player player, UUID den) {
        RaidSession raid = RaidHelper.ACTIVE_RAIDS.get(den);
        Visit current = player.getAttached(visit);
        return raid != null && host.getUUID().equals(raid.getHost()) && current != null && current.requested(den)
                && RaidJoinHelper.isInQueue(player) && !RaidJoinHelper.isParticipating(player, false)
                && host.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    static int tierNumber(RaidTier tier) {
        return switch (tier) {
            case TIER_ONE -> 1;
            case TIER_TWO -> 2;
            case TIER_THREE -> 3;
            case TIER_FOUR -> 4;
            case TIER_FIVE -> 5;
            case TIER_SIX -> 6;
            case TIER_SEVEN -> 7;
        };
    }

    static boolean matches(InteractionHand hand, ItemStack clicked, ItemStack mainHand, Item key) {
        return hand == InteractionHand.MAIN_HAND && clicked == mainHand && !clicked.isEmpty() && clicked.is(key);
    }

    public static boolean requireClick(Player player, RaidTier tier, InteractionHand hand, ItemStack clicked) {
        if (player instanceof ServerPlayer p && !com.pedrodalben.bigminecraftaddons.tutorial.Tutorials.require(p,"raids")) return false;
        RaidKeyItem key = RaidKeyItem.forTier(tierNumber(tier));
        if (matches(hand, clicked, player.getMainHandItem(), key)) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.required",
                key.label()).withStyle(ChatFormatting.RED), true);
        return false;
    }

    public static ItemStack requireHeld(Player player, RaidTier tier) {
        ItemStack held = player.getMainHandItem();
        return requireClick(player, tier, InteractionHand.MAIN_HAND, held) ? held : ItemStack.EMPTY;
    }

    public static ItemStack requireBossClick(ServerPlayer player, RaidSession raid) {
        BossClick click = player.removeAttached(bossClick);
        RaidTier tier = raid.boss().getTier();
        if (click == null || !click.valid(raid.getRaid(), player.level().getGameTime())) {
            player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.click_boss",
                    RaidKeyItem.forTier(tierNumber(tier)).label()).withStyle(ChatFormatting.RED), true);
            return ItemStack.EMPTY;
        }
        return requireHeld(player, tier);
    }

    public static void consume(Player player, ItemStack stack, RaidSession raid) {
        Component label = stack.getHoverName();
        stack.shrink(1); // Deliberately applies to creative players, too.
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer trainer) {
            Missions.admittedToRaid(trainer);
            if (raid != null) {
                var receipt = UUID.randomUUID();
                trainer.setAttached(paidAttempt, new PaidAttempt(receipt, raid.boss()));
                TrainerProfiles.raidEntered(trainer, receipt);
            }
        }
        player.displayClientMessage(Component.translatable("message.bigminecraftaddons.raid_key.used", label), false);
    }
}
