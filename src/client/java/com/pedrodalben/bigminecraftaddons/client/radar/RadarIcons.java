package com.pedrodalben.bigminecraftaddons.client.radar;

import com.mojang.blaze3d.platform.NativeImage;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.radar.IconIndex;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import journeymap.api.v2.client.model.MapImage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

final class RadarIcons {
    private static final ResourceLocation QUESTION = BigMinecraftAddons.id("textures/radar/mystery.png");
    static final Sprite UNKNOWN = new Sprite(null, 32, 32, 16, 16, 32);
    private final Map<Integer, Sprite> sprites = new HashMap<>();
    private final IconIndex index = new IconIndex();
    private final ResourceManager resources;

    RadarIcons(ResourceManager resources) {
        this.resources = resources;
        resources.listResources(IconIndex.ROOT, id -> id.getNamespace().equals(BigMinecraftAddons.MOD_ID)
                && id.getPath().endsWith(".png")).keySet().forEach(id -> index.add(id.getPath()));
        LoggerFactory.getLogger("bigminecraftaddons/radar").info("JourneyMap: {} species icons indexed from bigminecraftaddons", index.size());
    }

    Sprite get(int number) {
        return sprites.computeIfAbsent(number, this::load);
    }

    private Sprite load(int number) {
        var path = index.path(number);
        if (path == null) return UNKNOWN;
        var id = BigMinecraftAddons.id(path);
        try (var input = resources.open(id); var image = NativeImage.read(input)) {
            int w = image.getWidth(), h = image.getHeight();
            if (w > 256 || h > 256) return UNKNOWN;
            int left = w, top = h, right = -1, bottom = -1;
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int pixel = image.getPixelRGBA(x, y);
                if ((pixel >>> 24) == 0) continue;
                pixels[y * w + x] = pixel;
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x);
                bottom = Math.max(bottom, y);
            }
            if (right < 0) return UNKNOWN;
            return new Sprite(pixels, w, h, (left + right + 1) * .5, (top + bottom + 1) * .5,
                    Math.max(right - left, bottom - top) + 1);
        } catch (IOException | IllegalArgumentException ex) {
            LoggerFactory.getLogger("bigminecraftaddons/radar").warn("Unreadable radar resource {}", id);
            return UNKNOWN;
        }
    }

    record Sprite(int[] pixels, int width, int height, double anchorX, double anchorY, int side) {
        MapImage marker(double guiScale) {
            MapImage result;
            if (pixels == null) {
                result = new MapImage(QUESTION, width, height);
            } else {
                // JourneyMap takes ownership of this image. Keep the reusable pixels on the heap.
                var image = new NativeImage(width, height, false);
                for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                    image.setPixelRGBA(x, y, pixels[y * width + x]);
                }
                result = new MapImage(image);
            }
            double scale = (pixels == null ? 8 : 12) * Math.clamp(guiScale, 1.5, 3) / side;
            return result.setBlur(false).setDisplayWidth(width * scale).setDisplayHeight(height * scale)
                    .setAnchorX(anchorX * scale).setAnchorY(anchorY * scale);
        }
    }
}
