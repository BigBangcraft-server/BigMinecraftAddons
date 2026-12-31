package com.pedrodalben.bigminecraftaddons.client.mochila;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/** Client-only. The shared wardrobe owns snapshots, receipts, preferences and preview mannequins. */
public final class Mochilas implements SimpleSynchronousResourceReloadListener {
    public static final String CATEGORY = "mochila";
    public enum Status { BLOQUEADA, DESBLOQUEADA, EQUIPADA }
    public record Entry(String id, String name, ResourceLocation icon) {
        public Status status(java.util.Set<String> owned, String active) {
            if (!owned.contains(id)) return Status.BLOQUEADA;
            return id.equals(active) ? Status.EQUIPADA : Status.DESBLOQUEADA;
        }
    }
    public record Selection(String id, boolean preview) {}
    private record Catalog(String category, List<Descriptor> entries) {}
    private record Descriptor(String id, String name, String icon) {}
    private record Pack(ModelPart bag, ModelPart straps, ModelPart shoulders, RenderType material) {}
    private record Assets(List<Entry> entries, Map<String, Pack> models) {}

    private static final Gson JSON = new Gson();
    private static volatile Assets assets = new Assets(List.of(), Map.of());
    private static Mochilas renderer;

    public static boolean visibleOn(AbstractClientPlayer player) {
        return renderer != null && renderer.visiblePack(player) != null;
    }

    private Pack visiblePack(AbstractClientPlayer p) {
        var selection = lookup.apply(p);
        if (selection == null || selection.id() == null) return null;
        if (!selection.preview()) {
            int limit = Math.min(64, range.getAsInt());
            if (limit <= 0 || p.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())
                    > limit * limit) return null;
        }
        return assets.models().get(selection.id());
    }

    private final Function<AbstractClientPlayer, Selection> lookup;
    private final IntSupplier range;

    private Mochilas(Function<AbstractClientPlayer, Selection> lookup, IntSupplier range) {
        this.lookup = lookup;
        this.range = range;
    }

    public static List<Entry> catalog() { return assets.entries(); }

    public static void register(Function<AbstractClientPlayer, Selection> lookup, IntSupplier range) {
        var listener = new Mochilas(lookup, range);
        Mochilas.renderer = listener;
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(listener);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(listener.new Layer(player));
        });
    }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", path);
    }

    @Override public ResourceLocation getFabricId() { return resource(CATEGORY); }

    @Override public void onResourceManagerReload(ResourceManager manager) {
        var models = new HashMap<String, Pack>();
        var entries = new java.util.ArrayList<Entry>();
        var log = LoggerFactory.getLogger("bigminecraftaddons/mochila");
        try (var reader = manager.openAsReader(resource("mochila/catalog.json"))) {
            var catalog = JSON.fromJson(reader, Catalog.class);
            if (!CATEGORY.equals(catalog.category()) || catalog.entries().size() > 64)
                throw new IOException("Invalid backpack catalog");
            for (var entry : catalog.entries()) {
                if (entry == null || entry.id() == null || !entry.id().matches("mochila_[a-z0-9_]+")
                        || models.containsKey(entry.id()) || entry.name() == null) continue;
                try (var data = manager.openAsReader(resource("mochila/" + entry.id() + ".json"))) {
                    var texture = resource("textures/mochila/" + entry.id() + ".png");
                    var icon = resource("textures/mochila/" + entry.id() + "_icon.png");
                    if (!icon.toString().equals(entry.icon()) || manager.getResource(texture).isEmpty()
                            || manager.getResource(icon).isEmpty()) throw new IOException("Missing artwork");
                    models.put(entry.id(), bake(JSON.fromJson(data, int[][].class), texture));
                    entries.add(new Entry(entry.id(), entry.name(), icon));
                } catch (IOException | RuntimeException failure) {
                    log.warn("Skipping {}", entry.id(), failure);
                }
            }
        } catch (IOException | RuntimeException failure) {
            log.warn("Backpack catalog unavailable", failure);
        }
        assets = new Assets(List.copyOf(entries), Map.copyOf(models));
    }

    private static Pack bake(int[][] boxes, ResourceLocation texture) throws IOException {
        if (boxes.length == 0 || boxes.length > 96) throw new IOException("Invalid box count");
        var bag = CubeListBuilder.create();
        var straps = CubeListBuilder.create();
        var shoulders = CubeListBuilder.create();
        for (int[] b : boxes) {
            if (b.length != 8) throw new IOException("Expected UV, position and size");
            int u=b[0], v=b[1], x=b[2], y=b[3], z=b[4], w=b[5], h=b[6], d=b[7];
            if (w<1 || w>16 || h<1 || h>24 || d<1 || d>12 || x < -8 || x>8-w || y<0 || y>24-h
                    || z < -10 || z>12-d || u<0 || u>128-2*(w+d) || v<0 || v>128-h-d)
                throw new IOException("Out of bounds backpack part");
            var builder = z>=0 ? bag : y==0 ? shoulders : straps;
            builder.texOffs(u,v).addBox(x,y,z,w,h,d);
        }
        return new Pack(part(bag), part(straps), part(shoulders), RenderType.entityCutout(texture));
    }

    private static ModelPart part(CubeListBuilder builder) {
        return new ModelPart(builder.getCubes().stream().map(c -> c.bake(128,128)).toList(), Map.of());
    }

    private final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(PlayerRenderer renderer) { super(renderer); }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p,
                float swing, float stride, float partial, float age, float yaw, float pitch) {
            if (p.isInvisible() || p.isSpectator() || !getParentModel().body.visible) return;
            var chest = p.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.is(Items.ELYTRA)) return;
            var pack = visiblePack(p);
            if (pack == null) return;
            var out = buffers.getBuffer(pack.material());
            float depth = chest.isEmpty() ? 2.32f : 3.06f;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.scale(.5f,.5f,.5f);
            draw(pack.bag(), pose, out, light, chest.isEmpty() ? 0 : -.62f, depth, 1);
            float top = chest.isEmpty() ? -.3f : -1.06f;
            draw(pack.straps(), pose, out, light, top, -depth, 1);
            draw(pack.shoulders(), pose, out, light, top, depth+.45f, (depth+.45f)/2.5f);
            pose.popPose();
        }

        private void draw(ModelPart part, PoseStack pose, VertexConsumer out, int light, float y, float z, float scale) {
            pose.pushPose();
            pose.translate(0, y/8, z/8);
            pose.scale(1,1,scale);
            part.render(pose, out, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
