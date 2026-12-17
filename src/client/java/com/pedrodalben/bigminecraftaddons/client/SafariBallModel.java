package com.pedrodalben.bigminecraftaddons.client;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Use an inventory sprite while retaining the Cobblemon model in both hands. */
final class SafariBallModel extends ForwardingBakedModel {
    private final BakedModel icon;
    private final ItemTransforms transforms;

    static void init() {
        var icons = List.of("floresta", "deserto", "oceano", "vale", "ruinas", "draconico").stream()
                .collect(Collectors.toUnmodifiableMap(name -> BigMinecraftAddons.id("item/safari/" + name),
                        name -> BigMinecraftAddons.id("item/safari/icons/" + name)));
        ModelLoadingPlugin.register(loader -> {
            loader.addModels(icons.values());
            loader.modifyModelAfterBake().register((model, context) -> {
                var id = context.resourceId();
                if (model == null || id == null) return model;
                var icon = icons.get(id);
                if (icon == null) return model;
                var baked = context.baker().bake(icon, context.settings());
                return baked == null ? model : new SafariBallModel(model, baked);
            });
        });
    }

    private SafariBallModel(BakedModel model, BakedModel icon) {
        super(model);
        this.icon = icon;
        // The resource pack alone centers its 3D model in the GUI. The sprite is already centered.
        var t = model.getTransforms();
        transforms = new ItemTransforms(t.thirdPersonLeftHand, t.thirdPersonRightHand,
                t.firstPersonLeftHand, t.firstPersonRightHand, t.head, ItemTransform.NO_TRANSFORM, t.ground, t.fixed);
    }

    @Override public ItemTransforms getTransforms() { return transforms; }
    @Override public boolean isVanillaAdapter() { return false; }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
        var model = context.itemTransformationMode() == ItemDisplayContext.GUI ? icon : wrapped;
        model.emitItemQuads(stack, random, context);
    }
}
