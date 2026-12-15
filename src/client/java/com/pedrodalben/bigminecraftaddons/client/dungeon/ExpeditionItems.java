package com.pedrodalben.bigminecraftaddons.client.dungeon;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A marker describes the slot's role, independent of the server's configurable base item. */
public final class ExpeditionItems {
    private static final Map<String, ResourceLocation> MODELS = List.of(
            "espada", "curativo", "bussola", "pluma", "diario", "escudo", "escudo_erguido",
            "elmo", "peitoral", "calcas", "botas", "medalha", "reliquia", "chave_caixa",
            "lente", "tonico", "provisoes", "coroa", "arco", "arco_1", "arco_2", "arco_3",
            "bau_farol", "pavio", "nacar_0", "nacar_1", "nacar_2", "nacar_3", "nacar_4"
    ).stream().collect(Collectors.toUnmodifiableMap(name -> name,
            name -> BigMinecraftAddons.id("item/expedition/" + name)));
    private static final ResourceLocation OUTER = armor("farol_1");
    private static final ResourceLocation INNER = armor("farol_2");
    private static final ResourceLocation CROWN = armor("vigia");

    private ExpeditionItems() {}

    public static void init() {
        ModelLoadingPlugin.register(loader -> loader.addModels(MODELS.values()));
    }

    private static ResourceLocation armor(String name) {
        return BigMinecraftAddons.id("textures/models/armor/" + name + ".png");
    }

    @SuppressWarnings("deprecation")
    private static String style(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        // Read-only access avoids copying NBT on every frame. No stack data becomes a file path.
        return data == null ? "" : data.getUnsafe().getString("bbd_visual");
    }

    public static BakedModel model(ItemStack stack, LivingEntity holder) {
        String key = style(stack);
        if (key.isEmpty()) return null;
        if (holder != null && holder.isUsingItem() && holder.getUseItem() == stack) {
            if (key.equals("escudo") && stack.is(Items.SHIELD)) key = "escudo_erguido";
            if (key.equals("arco") && stack.is(Items.BOW)) {
                int ticks = holder.getTicksUsingItem();
                key = ticks >= 18 ? "arco_3" : ticks >= 13 ? "arco_2" : "arco_1";
            }
        }
        var id = MODELS.get(key);
        if (id == null) return null;
        var manager = Minecraft.getInstance().getModelManager();
        var model = manager.getModel(id);
        return model == manager.getMissingModel() ? null : model;
    }

    public static ResourceLocation worn(ItemStack stack, EquipmentSlot slot) {
        return switch (style(stack)) {
            case "elmo" -> slot == EquipmentSlot.HEAD ? OUTER : null;
            case "peitoral" -> slot == EquipmentSlot.CHEST ? OUTER : null;
            case "calcas" -> slot == EquipmentSlot.LEGS ? INNER : null;
            case "botas" -> slot == EquipmentSlot.FEET ? OUTER : null;
            case "coroa" -> slot == EquipmentSlot.HEAD ? CROWN : null;
            default -> null;
        };
    }
}
