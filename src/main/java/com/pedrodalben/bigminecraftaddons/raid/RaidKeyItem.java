package com.pedrodalben.bigminecraftaddons.raid;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class RaidKeyItem extends Item {
    private static final int[] COLORS = {0xFFAD71, 0xA6E8FF, 0x74F2B0, 0x749AFF, 0xDA91FF, 0xFF708F, 0xFFDA60};
    private static final RaidKeyItem[] KEYS = new RaidKeyItem[COLORS.length];
    private final int tier;

    private RaidKeyItem(int tier) {
        super(new Properties().stacksTo(16));
        this.tier = tier;
    }

    public static void registerAll() {
        for (int tier = 1; tier <= KEYS.length; tier++) {
            KEYS[tier - 1] = Registry.register(BuiltInRegistries.ITEM,
                    BigMinecraftAddons.id("raid_key_" + tier), new RaidKeyItem(tier));
        }
    }

    public static int tierCount() {
        return KEYS.length;
    }

    public int tier() {
        return tier;
    }

    public int color() {
        return COLORS[tier - 1];
    }

    public static RaidKeyItem forTier(int tier) {
        return KEYS[tier - 1];
    }

    Component label() {
        return Component.translatable(getDescriptionId()).withColor(color());
    }

    @Override
    public Component getName(ItemStack stack) {
        return label();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("★".repeat(tier)).withColor(color()));
        lines.add(Component.translatable("item.bigminecraftaddons.raid_key.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.bigminecraftaddons.raid_key.spent").withStyle(ChatFormatting.GOLD));
    }
}
