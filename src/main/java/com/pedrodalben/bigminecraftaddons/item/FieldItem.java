package com.pedrodalben.bigminecraftaddons.item;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Native hold-to-use state drives the animation and server completion. */
final class FieldItem extends Item {
    @FunctionalInterface
    interface Action {
        boolean apply(ServerPlayer player, ItemStack stack);
    }

    record Use(int ticks, int cooldown, boolean expendable, UseAnim pose, SoundEvent sound, ParticleOptions particles) {}

    private final Use use;
    private final Action action;

    FieldItem(Properties properties, Use use, Action action) {
        super(properties);
        this.use = use;
        this.action = action;
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) {
        return use.pose;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return use.ticks;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!level.isClientSide && !Modules.FIELD_ITEMS.enabled()) {
            player.displayClientMessage(Component.translatable("screen.bigminecraftaddons.module_disabled"), true);
            return InteractionResultHolder.fail(held);
        }
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(held);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!Modules.FIELD_ITEMS.enabled() || !(level instanceof ServerLevel world) || !(entity instanceof ServerPlayer player)
                || !player.isAlive() || player.isSpectator() || stack.isEmpty() || !stack.is(this)
                || player.getUseItem() != stack || player.getCooldowns().isOnCooldown(this)
                || !Missions.permanentInventoryAvailable(player)) return stack;
        var hand = player.getUsedItemHand();
        if (!action.apply(player, stack)) return stack;
        CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(this, use.cooldown);
        world.playSound(null, player.blockPosition(), use.sound, SoundSource.PLAYERS, 0.65F, 1F);
        world.sendParticles(use.particles, player.getX(), player.getY(0.6), player.getZ(), 8, .32, .24, .32, .025);
        var held = player.getItemInHand(hand);
        if (held == stack && use.expendable) stack.shrink(1);
        player.getInventory().setChanged();
        return held;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY));
    }
}
