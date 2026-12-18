import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Compiles the hand-positioned cells of the Farol atlas. Run from the repository root with Java 21. */
class FarolAtlas {
    static final Path ITEMS = Path.of("src/client/resources/assets/bigminecraftaddons/textures/item");
    static final int SIZE = 128;

    // Bounds in tools/art/farol.png. Trainer gear is baked separately by generate_equipment.py.
    record Cell(String name, int x, int y, int width, int height) {}
    static final Cell[] CELLS = {
        new Cell("curativo", 579, 36, 249, 220),
        new Cell("bussola", 866, 9, 221, 262),
        new Cell("pluma", 1150, 12, 235, 258),
        new Cell("diario", 16, 297, 249, 250),
        new Cell("medalha", 44, 573, 201, 259),
        new Cell("reliquia", 314, 570, 208, 261),
        new Cell("chave_caixa", 574, 579, 239, 241),
        new Cell("lente", 853, 576, 249, 248),
        new Cell("tonico", 1161, 572, 195, 255),
        new Cell("provisoes", 10, 871, 254, 220),
        new Cell("coroa", 298, 868, 252, 217),
        new Cell("arco", 572, 851, 250, 258),
        new Cell("chave_do_farol", 857, 853, 240, 253)
    };

    static BufferedImage sprite(BufferedImage atlas, Cell c) {
        var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        double scale = Math.max(c.width, c.height) / (SIZE - 6.0);
        // Area sample in premultiplied alpha. Cutout pixels must be fully opaque or empty
        // so Minecraft extrudes just the actual silhouette of the item.
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int alpha = 0, red = 0, green = 0, blue = 0;
                for (int i = 0; i < 16; i++) {
                    int u = (int) Math.floor(c.width * .5 + (x - SIZE / 2 + (i % 4 + .5) / 4) * scale);
                    int v = (int) Math.floor(c.height * .5 + (y - SIZE / 2 + (i / 4 + .5) / 4) * scale);
                    if (u < 0 || v < 0 || u >= c.width || v >= c.height) continue;
                    int argb = atlas.getRGB(c.x + u, c.y + v);
                    int a = argb >>> 24;
                    alpha += a;
                    red += a * (argb >> 16 & 255);
                    green += a * (argb >> 8 & 255);
                    blue += a * (argb & 255);
                }
                if (alpha >= 16 * 120) {
                    image.setRGB(x, y, 0xff000000 | red / alpha << 16 | green / alpha << 8 | blue / alpha);
                }
            }
        }
        return image;
    }

    // The three draw frames share the exact same carved limbs and nocks.
    static BufferedImage drawFrame(BufferedImage bow, int step) {
        var frame = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        int nock = 63 - 15 * step;
        int tip = 120 - step * 5;
        for (int width : new int[]{3, 1}) {
            g.setColor(width == 3 ? new Color(0x271622) : new Color(0xfbe4b3));
            g.setStroke(new BasicStroke(width));
            g.drawPolyline(new int[]{11, nock, 113}, new int[]{14, 127 - nock, 118}, 3);
        }
        g.setColor(new Color(0x291c21));
        g.setStroke(new BasicStroke(5));
        g.drawLine(nock, 127 - nock, tip, 127 - tip);
        g.setColor(new Color(0xeabb72));
        g.setStroke(new BasicStroke(2));
        g.drawLine(nock, 126 - nock, tip, 126 - tip);
        for (int inset = 0; inset <= 3; inset += 3) {
            int x = tip + 6 - inset;
            int y = 127 - x;
            int d = 14 - 2 * inset;
            g.setColor(new Color(inset == 0 ? 0x0d1f2a : 0x6bebdc));
            g.fillPolygon(new Polygon(new int[]{x, x - d, x - d / 2, x},
                    new int[]{y, y, y + d / 2, y + d}, 4));
        }
        g.dispose();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (x > 12 && x < 108 && y - x >= -1) continue;
                if (bow.getRGB(x, y) != 0) frame.setRGB(x, y, bow.getRGB(x, y));
            }
        }
        return frame;
    }

    static void save(BufferedImage sprite, String name) throws IOException {
        Path folder = name.equals("chave_do_farol") ? ITEMS : ITEMS.resolve("expedition");
        ImageIO.write(sprite, "png", folder.resolve(name + ".png").toFile());
    }

    // The atlas faces right. The vanilla held-bow transforms expect the arrow to face left.
    static void saveBow(BufferedImage sprite, String name) throws IOException {
        var held = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                held.setRGB(SIZE - 1 - x, y, sprite.getRGB(x, y));
            }
        }
        save(held, name);
    }

    public static void main(String[] args) throws IOException {
        var atlas = ImageIO.read(Path.of("tools/art/farol.png").toFile());
        for (Cell cell : CELLS) {
            BufferedImage image = sprite(atlas, cell);
            if (cell.name.equals("arco")) {
                saveBow(image, cell.name);
                for (int step = 1; step <= 3; step++) saveBow(drawFrame(image, step), "arco_" + step);
            } else {
                save(image, cell.name);
            }
        }
        save(new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB), "transparente");
    }
}
