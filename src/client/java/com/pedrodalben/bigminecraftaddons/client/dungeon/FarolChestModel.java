package com.pedrodalben.bigminecraftaddons.client.dungeon;

import java.util.ArrayList;
import java.util.List;

/** Static mesh for the marked chest. Model units start at the base, UVs are pixels in bau_farol.png. */
public final class FarolChestModel {
    private static final float SIZE = 348, ATLAS = 1254;
    private static final int WIDTH = 162, DEPTH = 124, BODY = 172, RIM = 210, RISE = 98;
    private static final int LOCK = 36, LOCK_BASE = 116, PROJECTION = 16;
    private static final int CORNER = 40, BAND = WIDTH - CORNER, BEZEL = 11;
    private static final int STEPS = 6;

    public record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}
    private record Point(float x, float y, float z, float u, float v) {}
    public static final List<Vertex> VERTICES = build();

    private final List<Vertex> vertices = new ArrayList<>();
    private int sx, sz;

    private static List<Vertex> build() {
        var mesh = new FarolChestModel();
        // Author one quadrant. Reflections share the exact same texels, including the centre seam.
        for (int x : new int[]{-1, 1}) {
            for (int z : new int[]{-1, 1}) {
                mesh.sx = x;
                mesh.sz = z;
                mesh.base();
                mesh.lid();
            }
        }
        return List.copyOf(mesh.vertices);
    }

    private void base() {
        if (sz < 0) {
            // The opening in the wood and rim is filled by the projecting lock, never a second keyhole.
            panel(false, 0, WIDTH, 0, LOCK_BASE, 472, 728, 310, 564);
            panel(false, LOCK, WIDTH, LOCK_BASE, BODY, 436, 564, 310, 494);
            latch();
        } else {
            lighthouse(false, WIDTH);
        }
        lighthouse(true, DEPTH);
        rim(false, WIDTH, sz < 0 ? LOCK : 0);
        rim(true, DEPTH, 0);
        quad(0, -1, 0, new Point(0, 0, 0, 154, 567), new Point(WIDTH, 0, 0, 10, 567),
                new Point(WIDTH, 0, DEPTH, 10, 724), new Point(0, 0, DEPTH, 154, 724));
    }

    private void lighthouse(boolean end, int width) {
        // Carry the front plinth and its rivets around all four corners.
        panel(end, 0, width, 0, 24, 472, 728, 310, 694);
        panel(end, 0, width, 24, BODY, 479, 358, 314, 187);
    }

    private void rim(boolean end, int width, int start) {
        panel(end, start, width - CORNER, BODY, RIM, 435, 494, 351, 449);
        panel(end, width - CORNER, width, BODY, RIM, 351, 494, 308, 449);
    }

    private void panel(boolean end, int from, int to, int low, int high, int u0, int v0, int u1, int v1) {
        if (end) {
            quad(1, 0, 0, new Point(WIDTH, low, from, u0, v0), new Point(WIDTH, high, from, u0, v1),
                    new Point(WIDTH, high, to, u1, v1), new Point(WIDTH, low, to, u1, v0));
        } else {
            quad(0, 0, 1, new Point(from, low, DEPTH, u0, v0), new Point(to, low, DEPTH, u1, v0),
                    new Point(to, high, DEPTH, u1, v1), new Point(from, high, DEPTH, u0, v1));
        }
    }

    private void latch() {
        int front = DEPTH + PROJECTION;
        quad(0, 0, 1, new Point(0, LOCK_BASE, front, 472, 563), new Point(LOCK, LOCK_BASE, front, 437, 563),
                new Point(LOCK, RIM, front, 437, 455), new Point(0, RIM, front, 472, 455));
        quad(1, 0, 0, new Point(LOCK, LOCK_BASE, DEPTH, 641, 443), new Point(LOCK, RIM, DEPTH, 641, 411),
                new Point(LOCK, RIM, front, 657, 411), new Point(LOCK, LOCK_BASE, front, 657, 443));
        quad(0, 1, 0, new Point(0, RIM, front, 472, 475), new Point(LOCK, RIM, front, 446, 475),
                new Point(LOCK, RIM, DEPTH, 446, 459), new Point(0, RIM, DEPTH, 472, 459));
        quad(0, -1, 0, new Point(0, LOCK_BASE, DEPTH, 472, 551), new Point(LOCK, LOCK_BASE, DEPTH, 452, 551),
                new Point(LOCK, LOCK_BASE, front, 452, 539), new Point(0, LOCK_BASE, front, 472, 539));
    }

    private record Arc(float z, float y) {
        static Arc at(int index) {
            if (index == STEPS) return new Arc(1, 0);
            double angle = index * Math.PI / (2 * STEPS);
            return new Arc((float) Math.sin(angle), (float) Math.cos(angle));
        }

        Point roof(int x, float u, float v) {
            return new Point(x, RIM + RISE * y, DEPTH * z, u, v);
        }

        Point edge(int inset, int u, int v) {
            return new Point(WIDTH, RIM + (RISE - inset) * y, (DEPTH - inset) * z, u, v);
        }

        // Planar projection: the shell on the end cap stays level below the curved brass border.
        Point shell(boolean bottom) {
            float depth = (DEPTH - BEZEL) * z, height = bottom ? 0 : (RISE - BEZEL) * y;
            return new Point(WIDTH, RIM + height, depth, 479 - depth * .88f, 179 - height * 1.52f);
        }
    }

    private void lid() {
        float length = 0;
        for (int i = 0; i < STEPS; i++) {
            Arc a = Arc.at(i), b = Arc.at(i + 1);
            float dz = DEPTH * (b.z - a.z), dy = RISE * (a.y - b.y);
            float span = (float) Math.hypot(dz, dy);
            // Unwrap the compass by distance along the arc, with a separate lip above the rim.
            boolean lip = i == STEPS - 1;
            float u0 = lip ? 435 : 156.5f, u1 = lip ? 351 : 38;
            float v0 = lip ? 415 : 171 + length, v1 = lip ? 449 : 171 + length + span;
            quad(0, dz / span, dy / span, a.roof(0, u0, v0), b.roof(0, u0, v1),
                    b.roof(BAND, u1, v1), a.roof(BAND, u1, v0));
            length += span;
            // Both straps run directly into the riveted corner plates.
            int start = i % 2 == 0 ? 410 : 439, stop = i % 2 == 0 ? 439 : 410;
            quad(0, dz / span, dy / span, a.roof(BAND, 665, start), b.roof(BAND, 665, stop),
                    b.roof(WIDTH, 640, stop), a.roof(WIDTH, 640, start));
            quad(1, 0, 0, a.edge(BEZEL, 665, start), a.edge(0, 640, start),
                    b.edge(0, 640, stop), b.edge(BEZEL, 665, stop));
            quad(1, 0, 0, a.shell(true), a.shell(false), b.shell(false), b.shell(true));
        }
    }

    private void quad(float nx, float ny, float nz, Point a, Point b, Point c, Point d) {
        // A reflection in one axis reverses winding. Preserve outward normals for vanilla shading.
        boolean reverse = sx != sz;
        vertex(a, nx, ny, nz);
        vertex(reverse ? d : b, nx, ny, nz);
        vertex(c, nx, ny, nz);
        vertex(reverse ? b : d, nx, ny, nz);
    }

    private void vertex(Point p, float nx, float ny, float nz) {
        vertices.add(new Vertex(sx * p.x / SIZE, p.y / SIZE - .5f, sz * p.z / SIZE,
                p.u / ATLAS, p.v / ATLAS, sx * nx, ny, sz * nz));
    }

    private FarolChestModel() {}
}
