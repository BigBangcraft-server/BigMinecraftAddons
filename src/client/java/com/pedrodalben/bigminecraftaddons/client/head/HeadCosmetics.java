package com.pedrodalben.bigminecraftaddons.client.head;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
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
import org.slf4j.LoggerFactory;

/** Client display only. The shared wardrobe owns selection, lifecycle and protocol. */
public final class HeadCosmetics implements SimpleSynchronousResourceReloadListener {
    public interface Preview {
        String headId();
    }

    public record Item(String id, String name, ResourceLocation icon, ResourceLocation preview) {}
    private record Entry(String id, String name) {}
    private record Catalog(String category, List<Entry> items) {}
    private record Vertex(float x, float y, float z, float u, int nx, int ny, int nz) {}
    private record Mesh(ResourceLocation texture, Vertex[] vertices) {}
    private record Assets(List<Item> items, Map<String, Mesh> meshes) {}
    private static volatile Assets assets = new Assets(List.of(), Map.of());
    private static final Gson JSON = new Gson();

    private final Function<AbstractClientPlayer, String> equipped;
    private final BooleanSupplier enabled;
    private final IntSupplier range;

    private HeadCosmetics(Function<AbstractClientPlayer, String> equipped, BooleanSupplier enabled, IntSupplier range) {
        this.equipped = equipped;
        this.enabled = enabled;
        this.range = range;
    }

    public static List<Item> items() {
        return assets.items();
    }

    /** Call once during client initialization. A nonpositive range disables world drawing. */
    public static void register(Function<AbstractClientPlayer, String> equipped, BooleanSupplier enabled, IntSupplier range) {
        var feature = new HeadCosmetics(equipped, enabled, range);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(feature);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(feature.new Layer(player));
        });
    }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", path);
    }

    @Override public ResourceLocation getFabricId() {
        return resource("head");
    }

    @Override public void onResourceManagerReload(ResourceManager manager) {
        var log = LoggerFactory.getLogger("bigminecraftaddons/head");
        var items = new ArrayList<Item>();
        var meshes = new HashMap<String, Mesh>();
        try (var reader = manager.openAsReader(resource("head/catalog.json"))) {
            Catalog catalog = JSON.fromJson(reader, Catalog.class);
            if (!"head".equals(catalog.category) || catalog.items.size() > 64) throw new IOException("Invalid catalog");
            for (Entry item : catalog.items) {
                try {
                    String id = item.id;
                    if (!id.matches("head_[a-z0-9_]{1,32}") || meshes.containsKey(id) || item.name.isBlank())
                        throw new IOException("Invalid entry");
                    String base = "textures/head/" + id;
                    var mesh = bake(manager, id, resource(base + ".png"));
                    items.add(new Item(id, item.name, resource(base + "_icon.png"), resource(base + "_preview.png")));
                    meshes.put(id, mesh);
                } catch (IOException | RuntimeException failure) {
                    log.warn("Skipping head accessory {}", item, failure);
                }
            }
        } catch (IOException | RuntimeException failure) {
            log.warn("Cannot read head collection", failure);
        }
        assets = new Assets(List.copyOf(items), Map.copyOf(meshes));
    }

    // Each corner is encoded by three bits (high X, high Y, high Z).
    private static final int[][] FACES = {
        {0,4,6,2,-1,0,0}, {1,3,7,5,1,0,0}, {0,1,5,4,0,-1,0},
        {2,6,7,3,0,1,0}, {0,2,3,1,0,0,-1}, {4,5,7,6,0,0,1}
    };

    private static Mesh bake(ResourceManager manager, String id, ResourceLocation texture) throws IOException {
        try (var stream = manager.open(texture); var palette = NativeImage.read(stream)) {
            if (palette.getWidth() != 8 || palette.getHeight() != 1) throw new IOException("Expected 8 swatches");
        }
        try (var reader = manager.openAsReader(resource("head/" + id + ".json"))) {
            float[][] boxes = JSON.fromJson(reader, float[][].class);
            if (boxes.length == 0 || boxes.length > 32) throw new IOException("Invalid box count");
            var vertices = new ArrayList<Vertex>(boxes.length * 24);
            for (float[] b : boxes) {
                if (b.length != 7) throw new IOException("Invalid box");
                for (float v : b) if (!Float.isFinite(v) || Math.abs(v) > 16) throw new IOException("Out of bounds");
                if (b[3] <= 0 || b[4] <= 0 || b[5] <= 0 || b[6] < 0 || b[6] > 7 || b[6] != (int)b[6])
                    throw new IOException("Invalid size or swatch");
                for (int[] face : FACES) {
                    for (int i = 0; i < 4; i++) {
                        int k = face[i];
                        float x = b[0] + ((k & 1) - .5f) * b[3];
                        float y = -b[1] - ((k & 2) == 0 ? b[4] : 0);
                        float z = -b[2] + ((k >> 2) - .5f) * b[5];
                        vertices.add(new Vertex(x/16, y/16, z/16, (b[6]+.5f)/8, face[4], face[5], face[6]));
                    }
                }
            }
            return new Mesh(texture, vertices.toArray(Vertex[]::new));
        }
    }

    private final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(PlayerRenderer renderer) { super(renderer); }

        @Override public void render(PoseStack matrices, MultiBufferSource buffers, int light, AbstractClientPlayer p,
                float swing, float stride, float partial, float age, float yaw, float pitch) {
            if (p.isInvisible() || p.isSpectator() || !getParentModel().head.visible
                    || !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
            String id;
            if (p instanceof Preview mannequin) {
                id = mannequin.headId();
            } else {
                var client = Minecraft.getInstance();
                if (!enabled.getAsBoolean() || (p == client.getCameraEntity() && client.options.getCameraType().isFirstPerson())) return;
                double distance = range.getAsInt();
                if (distance <= 0 || p.distanceToSqr(client.gameRenderer.getMainCamera().getPosition()) > distance*distance) return;
                id = equipped.apply(p);
            }
            Mesh mesh = id == null ? null : assets.meshes.get(id);
            if (mesh == null) return;
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(mesh.texture));
            matrices.pushPose();
            try {
                getParentModel().head.translateAndRotate(matrices);
                var pose = matrices.last();
                for (Vertex v : mesh.vertices) {
                    out.addVertex(pose, v.x, v.y, v.z).setColor(-1).setUv(v.u, .5f)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, v.nx, v.ny, v.nz);
                }
            } finally {
                matrices.popPose();
            }
        }
    }
}
