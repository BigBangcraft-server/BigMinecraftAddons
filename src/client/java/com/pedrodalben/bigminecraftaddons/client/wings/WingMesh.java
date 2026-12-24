package com.pedrodalben.bigminecraftaddons.client.wings;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

/** Extrude only exposed edges, including cutouts. Bake the arch once per resource reload. */
final class WingMesh implements SimpleSynchronousResourceReloadListener {
    static final WingMesh[] MODELS = new WingMesh[Wings.ALL.size()];
    private final List<Vertex> vertices = new ArrayList<>();
    private int faceVertices;
    ResourceLocation texture;

    record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}

    static ResourceLocation asset(int i, String suffix) {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons",
                "textures/wings/" + Wings.ALL.get(i).id() + suffix + ".png");
    }

    @Override public ResourceLocation getFabricId() {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "wings");
    }

    @Override public void onResourceManagerReload(ResourceManager manager) {
        for (int i = 0; i < MODELS.length; i++) {
            MODELS[i] = null;
            var model = new WingMesh();
            model.texture = asset(i, "");
            try (var stream = manager.open(model.texture); var image = NativeImage.read(stream)) {
                if (image.getWidth() != 40 || image.getHeight() != 48) throw new IOException("Expected 40 x 48");
                model.bake(image, switch (i) {
                    case 2, 6, 9, 13 -> 1.25f;
                    case 3, 5 -> .45f;
                    default -> .8f;
                });
                MODELS[i] = model;
            } catch (IOException failure) {
                LoggerFactory.getLogger("bigminecraftaddons/wings").warn("Cannot bake {}", model.texture, failure);
            }
        }
    }

    private void vertex(int x, int y, float z, float u, float v, int nx, int ny, int nz) {
        float arch = x * (40-x) * .009f;
        vertices.add(new Vertex(x, y-22, z + arch, u/40, v/48, nx, ny, nz));
    }

    private void bake(NativeImage image, float depth) {
        for (int x = 0; x < 40; x++) {
            for (int side : new int[]{-1, 1}) {
                float z = side * depth;
                vertex(x,0,z,x,0,0,0,side);
                vertex(x+1,0,z,x+1,0,0,0,side);
                vertex(x+1,48,z,x+1,48,0,0,side);
                vertex(x,48,z,x,48,0,0,side);
            }
        }
        faceVertices = vertices.size();
        for (int x = 0; x < 40; x++) {
            for (int y = 0; y < 48; y++) {
                if (!solid(image,x,y)) continue;
                if (!solid(image,x-1,y)) edge(x,y,x,y+1,-1,0,depth);
                if (!solid(image,x+1,y)) edge(x+1,y,x+1,y+1,1,0,depth);
                if (!solid(image,x,y-1)) edge(x,y,x+1,y,0,-1,depth);
                if (!solid(image,x,y+1)) edge(x,y+1,x+1,y+1,0,1,depth);
            }
        }
    }

    private static boolean solid(NativeImage image, int x, int y) {
        return x >= 0 && x < 40 && y >= 0 && y < 48 && (image.getPixelRGBA(x,y) >>> 24) > 0;
    }

    private void edge(int x, int y, int a, int b, int nx, int ny, float d) {
        float u = (x+a-nx)*.5f, v = (y+b-ny)*.5f;
        vertex(x,y,-d,u,v,nx,ny,0);
        vertex(x,y,d,u,v,nx,ny,0);
        vertex(a,b,d,u,v,nx,ny,0);
        vertex(a,b,-d,u,v,nx,ny,0);
    }

    void draw(PoseStack.Pose pose, VertexConsumer out, int light, boolean distant) {
        int count = distant ? faceVertices : vertices.size();
        for (int i = 0; i < count; i++) {
            Vertex p = vertices.get(i);
            out.addVertex(pose, p.x, p.y, p.z).setColor(-1).setUv(p.u, p.v)
               .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, p.nx, p.ny, p.nz);
        }
    }
}
