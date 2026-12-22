package com.pedrodalben.bigminecraftaddons.mission;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/** Coalesces adjacent road tiles, never drawing a shortcut across a missing section. */
public final class PortoMapRoute {
    private PortoMapRoute() {}
    public record Strip(BlockPos northWest, BlockPos southEast) {}

    public static List<Strip> strips(List<BlockPos> path) {
        if (path.size() < 2 || path.size() > 1100) return List.of();
        var result = new ArrayList<Strip>();
        var start = path.getFirst();
        var end = start;
        int dx = 0, dz = 0;
        for (int i = 1; i < path.size(); i++) {
            var next = path.get(i);
            int x = next.getX() - end.getX(), z = next.getZ() - end.getZ();
            if (Math.abs(x) + Math.abs(z) != 1 || Math.abs(next.getY() - end.getY()) > 1) {
                add(result, start, end);
                start = next; dx = 0; dz = 0;
            } else {
                if ((dx != 0 || dz != 0) && (x != dx || z != dz)) {
                    add(result, start, end);
                    start = end;
                }
                dx = x; dz = z;
            }
            end = next;
        }
        add(result, start, end);
        return List.copyOf(result);
    }

    private static void add(List<Strip> result, BlockPos start, BlockPos end) {
        result.add(new Strip(new BlockPos(Math.min(start.getX(), end.getX()), start.getY(), Math.min(start.getZ(), end.getZ())),
                new BlockPos(Math.max(start.getX(), end.getX()) + 1, end.getY(), Math.max(start.getZ(), end.getZ()) + 1)));
    }
}
