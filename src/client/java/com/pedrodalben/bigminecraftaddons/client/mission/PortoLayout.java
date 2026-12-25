package com.pedrodalben.bigminecraftaddons.client.mission;

/** Vanilla 1.21.1 puts nine-pixel rows above height/2 + rows*3, plus a title. */
public record PortoLayout(float scale, int top, int vanillaTop) {
    public static PortoLayout belowMap(int height, int rows) {
        int count = Math.clamp(rows, 1, 15);
        int vanillaTop = height / 2 - 6 * count - 10;
        int top = Math.max(vanillaTop, height / 3 + 24);
        int available = Math.max(1, height - 48 - top);
        return new PortoLayout(Math.min(1f, available / (count * 9f + 12)), top, vanillaTop);
    }
}
