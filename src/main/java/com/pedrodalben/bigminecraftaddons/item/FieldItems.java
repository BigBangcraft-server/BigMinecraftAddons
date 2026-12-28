package com.pedrodalben.bigminecraftaddons.item;

import com.mojang.serialization.Codec;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

public final class FieldItems {
    private static DataComponentType<Integer> boxRoll;
    public static Item energy;
    public static Item snowGlobe;
    public static Item mysteryBox;
    private static final java.util.ArrayList<Item> ANIMATED = new java.util.ArrayList<>();

    private FieldItems() {}

    public static void register() {
        BoxReveal.register();
        boxRoll = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, BigMinecraftAddons.id("mystery_roll"),
                DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 3)).build());
        energy = register("energetico", new Item.Properties().stacksTo(16), new FieldItem.Use(28, 600, true,
                UseAnim.DRINK, SoundEvents.HONEY_DRINK, ParticleTypes.ELECTRIC_SPARK), FieldItems::drink);
        snowGlobe = register("globo_de_neve", new Item.Properties().stacksTo(1), new FieldItem.Use(20, 140, false,
                UseAnim.BLOCK, SoundEvents.AMETHYST_BLOCK_CHIME, ParticleTypes.SNOWFLAKE), (player, stack) -> true);
        mysteryBox = register("caixa_misteriosa", new Item.Properties().stacksTo(1), new FieldItem.Use(36, 40, true,
                UseAnim.BRUSH, SoundEvents.CHEST_OPEN, ParticleTypes.WAX_ON), FieldItems::open);
        register("incenso_pokemon", new Item.Properties().stacksTo(8), new FieldItem.Use(26, 60, true,
                UseAnim.BLOCK, SoundEvents.CANDLE_EXTINGUISH, ParticleTypes.SMOKE), FieldTools::incense);
        register("amuleto_da_sorte", new Item.Properties().stacksTo(8), new FieldItem.Use(24, 60, true,
                UseAnim.BLOCK, SoundEvents.AMETHYST_BLOCK_RESONATE, ParticleTypes.HAPPY_VILLAGER), FieldTools::amulet);
        register("radar_pokemon", new Item.Properties().stacksTo(1), new FieldItem.Use(20, 100, false,
                UseAnim.BLOCK, SoundEvents.NOTE_BLOCK_PLING.value(), ParticleTypes.ELECTRIC_SPARK), FieldTools::radar);
        register("bussola_de_raids", new Item.Properties().stacksTo(1), new FieldItem.Use(20, 120, false,
                UseAnim.BLOCK, SoundEvents.LODESTONE_COMPASS_LOCK, ParticleTypes.ENCHANT), FieldTools::raidCompass);
        register("extrator_de_iv", new Item.Properties().stacksTo(8), new FieldItem.Use(32, 120, true,
                UseAnim.BLOCK, SoundEvents.AMETHYST_BLOCK_STEP, ParticleTypes.END_ROD), FieldTools::improveIv);
        register("ticket_de_expedicao", new Item.Properties().stacksTo(1), new FieldItem.Use(28, 60, false,
                UseAnim.BLOCK, SoundEvents.BOOK_PAGE_TURN, ParticleTypes.WAX_ON), FieldTools::expeditionTicket);
        register("passe_de_pesca", new Item.Properties().stacksTo(8), new FieldItem.Use(24, 60, true,
                UseAnim.BLOCK, SoundEvents.FISHING_BOBBER_SPLASH, ParticleTypes.SPLASH), FieldTools::fishingPass);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> ANIMATED.forEach(entries::accept));
    }

    public static List<Item> animated() {
        return List.copyOf(ANIMATED);
    }

    private static Item register(String id, Item.Properties properties, FieldItem.Use use, FieldItem.Action action) {
        var item = Registry.register(BuiltInRegistries.ITEM, BigMinecraftAddons.id(id), new FieldItem(properties, use, action));
        ANIMATED.add(item);
        return item;
    }

    private static boolean drink(ServerPlayer player, ItemStack stack) {
        boolean speed = player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25 * 20));
        boolean resistance = player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12 * 20));
        return speed || resistance;
    }

    private static boolean open(ServerPlayer player, ItemStack stack) {
        if (stack.getCount() != 1) return false;
        var pending = PendingBoxes.get(player.getServer());
        var chosen = pending.resolve(stack, stack.get(boxRoll), () -> FieldTools.boxes.draw(player.getRandom()));
        var id = chosen == null ? null : ResourceLocation.tryParse(chosen.item());
        if (id == null || chosen.count() < 1 || chosen.count() > MysteryLoot.limit(id)) {
            player.sendSystemMessage(Component.literal("Prêmio indisponível. Guarde a caixa e avise a administração."));
            return false;
        }
        var reward = new ItemStack(BuiltInRegistries.ITEM.get(id), chosen.count());
        if (!Missions.tryDeliverItem(player, reward)) {
            if (!stack.has(boxRoll)) {
                int index = MysteryLoot.legacyIndex(chosen);
                if (index >= 0) stack.set(boxRoll, index);
                else pending.reserve(stack, chosen);
            }
            player.getInventory().setChanged();
            player.sendSystemMessage(Component.translatable("message.bigminecraftaddons.field.inventory_full"));
            return false;
        }
        pending.claim(stack);
        if (ServerPlayNetworking.canSend(player, BoxReveal.TYPE)) {
            ServerPlayNetworking.send(player, new BoxReveal(reward.copy()));
        } else {
            player.sendSystemMessage(Component.translatable("message.bigminecraftaddons.field.revealed",
                    reward.getCount(), reward.getHoverName()));
        }
        return true;
    }
}
