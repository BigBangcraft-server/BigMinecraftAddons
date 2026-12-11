package com.pedrodalben.bigminecraftaddons.item;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.effect.AppetiteControlEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.List;

public final class MounjaroItem extends Item {
    public static final int MAX_DOSES = 3;
    public static final int APPLICATION_TICKS = 32;
    private static final int NAUSEA_CHANCE_PERCENT = 15;
    private static final int NAUSEA_DURATION_SECONDS = 5;
    private static final DustParticleOptions APPLICATION_PARTICLE =
            new DustParticleOptions(new Vector3f(0.28F, 0.86F, 0.76F), 0.65F);

    public MounjaroItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (doses(stack) == 0) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.hasEffect(BigMinecraftAddons.APPETITE_CONTROL)) {
            return InteractionResultHolder.fail(stack);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return APPLICATION_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)
                || doses(stack) == 0 || player.hasEffect(BigMinecraftAddons.APPETITE_CONTROL)) {
            return stack;
        }

        if (player.addEffect(new MobEffectInstance(BigMinecraftAddons.APPETITE_CONTROL,
                AppetiteControlEffect.DURATION_TICKS, 0, false, false, true))) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(this));
            // Separate older stacks while keeping the applicator in the player's hand.
            while (stack.getCount() > 1) {
                player.getInventory().placeItemBackInInventory(stack.split(1));
            }
            stack.set(BigMinecraftAddons.MOUNJARO_DOSES, doses(stack) - 1);

            if (player.getRandom().nextInt(100) < NAUSEA_CHANCE_PERCENT) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                        NAUSEA_DURATION_SECONDS * 20, 0, false, false, true));
            }

            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.65F, 1.35F);
            float bodyYaw = player.yBodyRot * Mth.DEG_TO_RAD;
            double frontX = player.getX() - Mth.sin(bodyYaw) * 0.26;
            double frontZ = player.getZ() + Mth.cos(bodyYaw) * 0.26;
            serverLevel.sendParticles(APPLICATION_PARTICLE, frontX, player.getY(0.53), frontZ,
                    6, 0.10, 0.09, 0.10, 0.015);
        }
        return stack;
    }

    public static int doses(ItemStack stack) {
        return stack.getOrDefault(BigMinecraftAddons.MOUNJARO_DOSES, MAX_DOSES);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return doses(stack) < MAX_DOSES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * doses(stack) / MAX_DOSES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x48DCC1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = getDescriptionId();
        int remaining = doses(stack);
        tooltip.add(Component.translatable(key + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable(key + ".doses", remaining, MAX_DOSES).withStyle(ChatFormatting.GRAY));
        if (remaining == 0) {
            tooltip.add(Component.translatable(key + ".empty").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable(key + ".effect", AppetiteControlEffect.EXHAUSTION_REDUCTION_PERCENT,
                AppetiteControlEffect.DURATION_MINUTES).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(key + ".nausea", NAUSEA_CHANCE_PERCENT, NAUSEA_DURATION_SECONDS)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(key + ".use", Component.keybind("key.use")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
