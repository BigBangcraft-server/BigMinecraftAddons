package com.pedrodalben.bigminecraftaddons.client.dungeon;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverride;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Visual only. The server checks the owner's original stack and issuance code at the pedestal. */
public final class ExpeditionKey {
    private static final ResourceLocation HOOK = ResourceLocation.withDefaultNamespace("item/tripwire_hook");
    private static final ResourceLocation KEY = BigMinecraftAddons.id("item/chave_do_farol");
    private static final ResourceLocation PROPERTY = BigMinecraftAddons.id("expedition_key");

    private ExpeditionKey() {}

    public static void init() {
        ItemProperties.register(Items.TRIPWIRE_HOOK, PROPERTY, (stack, level, entity, seed) -> {
            CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            return data.contains("bbd_key") || data.contains("bbd_key_icon") ? 1f : 0f;
        });
        // Keep the hook model and any other resource pack overrides intact.
        ModelLoadingPlugin.register(loader -> loader.modifyModelOnLoad().register((model, context) -> {
            if (HOOK.equals(context.resourceId()) && model instanceof BlockModel hook
                    && hook.getOverrides().stream().noneMatch(rule -> KEY.equals(rule.getModel()))) {
                hook.getOverrides().add(new ItemOverride(KEY, List.of(new ItemOverride.Predicate(PROPERTY, 1f))));
            }
            return model;
        }));
    }
}
