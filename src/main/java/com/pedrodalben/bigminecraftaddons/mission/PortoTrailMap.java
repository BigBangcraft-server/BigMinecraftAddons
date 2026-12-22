package com.pedrodalben.bigminecraftaddons.mission;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;

/** Surveyed walking tiles and entrances, shared by the server and the legacy client renderer. */
public final class PortoTrailMap {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private final Map<Long, BlockPos> roads = new HashMap<>();
    private final Map<String, Destination> goals = new HashMap<>();
    private final LinkedHashMap<BlockPos, Map<BlockPos, BlockPos>> routes = new LinkedHashMap<>(16, .75f, true);

    public record Destination(BlockPos entrance, BlockPos finish) {}

    public static PortoTrailMap read(BufferedReader reader) throws IOException {
        var map = new PortoTrailMap();
        int number = 0;
        try {
            for (String line; (line = reader.readLine()) != null;) {
                number++;
                if (number > 200_000) throw new IOException("porto.tsv excede 200.000 linhas");
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.strip().split("\\s+");
                if (fields.length == 3) {
                    var pos = at(fields, 0);
                    map.roads.put(key(pos.getX(), pos.getZ()), pos);
                } else if (fields.length == 6 && fields[0].matches("[a-z0-9_-]{1,48}")) {
                    var entrance = map.roads.get(key(Integer.parseInt(fields[1]), Integer.parseInt(fields[2])));
                    if (entrance == null) throw new IllegalArgumentException("entrada ausente da malha");
                    map.goals.put(fields[0], new Destination(entrance, at(fields, 3)));
                } else throw new IllegalArgumentException("registro inválido");
            }
        } catch (IllegalArgumentException error) {
            throw new IOException("porto.tsv, linha " + number + ": " + error.getMessage(), error);
        }
        if (map.goals.isEmpty()) throw new IOException("porto.tsv sem destinos");
        if (map.goals.containsKey("porto_p02")) map.goals.putIfAbsent("licenca_porto", map.goals.get("porto_p02"));
        return map;
    }

    private static BlockPos at(String[] fields, int offset) {
        return new BlockPos(Integer.parseInt(fields[offset]), Integer.parseInt(fields[offset + 1]),
                Integer.parseInt(fields[offset + 2]));
    }

    public Destination destination(String id) {
        return goals.get(id);
    }

    public Destination moved(Destination original, BlockPos finish) {
        if (finish.equals(original.finish())) return original;
        // Prefer the closest tile on the surveyed floor. Interior gaps are handled
        // by the bounded collision-aware search at the end of the route.
        BlockPos entrance = null;
        double distance = Double.MAX_VALUE;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                var tile = roads.get(key(finish.getX() + dx, finish.getZ() + dz));
                if (tile == null || Math.abs(tile.getY() - finish.getY()) > 2) continue;
                double score = tile.distSqr(finish);
                if (score < distance) {
                    entrance = tile;
                    distance = score;
                }
            }
        }
        return new Destination(entrance == null ? original.entrance() : entrance, finish);
    }

    private Map<BlockPos, BlockPos> directions(BlockPos entrance) {
        var cached = routes.get(entrance);
        if (cached != null) return cached;
        var next = new HashMap<BlockPos, BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(entrance);
        next.put(entrance, entrance);
        while (!queue.isEmpty()) {
            var p = queue.remove();
            for (var direction : SIDES) {
                var n = roads.get(key(p.getX() + direction.getStepX(), p.getZ() + direction.getStepZ()));
                if (n != null && Math.abs(n.getY() - p.getY()) <= 1 && next.putIfAbsent(n, p) == null) queue.add(n);
            }
        }
        if (routes.size() >= 12) routes.pollFirstEntry();
        routes.put(entrance, next);
        return next;
    }

    public double particleHeight(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return -1;
        var state = level.getBlockState(pos);
        if (!state.isAir() && !state.is(BlockTags.STAIRS) && !state.is(BlockTags.SLABS)) return -1;
        var support = level.getBlockState(pos.below());
        if (support.isAir() || (support.is(BlockTags.DIRT) && !roads.containsKey(key(pos.getX(), pos.getZ())))
                || !clear(level, pos.above())) return -1;
        var floor = state.getCollisionShape(level, pos);
        return floor.isEmpty() ? 0 : floor.max(Direction.Axis.Y);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static boolean clear(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    // Resolve the short walk between an interior and the surveyed street.
    private List<BlockPos> walk(Level level, BlockPos start, BlockPos destination, Map<BlockPos, BlockPos> next) {
        var parent = new HashMap<BlockPos, BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        parent.put(start, start);
        while (!queue.isEmpty() && parent.size() < 2400) {
            var pos = queue.remove();
            if (destination == null ? next.containsKey(pos) : pos.distManhattan(destination) <= 1) {
                var result = new LinkedList<BlockPos>();
                for (; !pos.equals(start); pos = parent.get(pos)) result.addFirst(pos);
                return result;
            }
            for (var direction : SIDES) {
                var neighbor = pos.relative(direction);
                if (parent.containsKey(neighbor) || !level.hasChunkAt(neighbor) || !clear(level, neighbor.above())) continue;
                if (!clear(level, neighbor)) {
                    if (!clear(level, pos.above(2)) || !clear(level, neighbor.above(2))) continue;
                    neighbor = neighbor.above();
                } else if (clear(level, neighbor.below())) {
                    neighbor = neighbor.below();
                }
                if (parent.containsKey(neighbor) || !level.getFluidState(neighbor).isEmpty()) continue;
                var below = neighbor.below();
                var support = level.getBlockState(below);
                var shape = support.getCollisionShape(level, below);
                if ((support.is(BlockTags.DIRT) && !roads.containsKey(key(neighbor.getX(), neighbor.getZ())))
                        || shape.isEmpty() || shape.max(Direction.Axis.Y) > 1 || !level.getFluidState(below).isEmpty()) continue;
                parent.put(neighbor, pos);
                queue.add(neighbor);
            }
        }
        return null;
    }

    public List<BlockPos> route(Level level, BlockPos start, Destination target) {
        return route(level, start, target, 16);
    }

    /** Complete surveyed route for the fullscreen map; particles retain their short horizon. */
    public List<BlockPos> mapRoute(Level level, BlockPos start, Destination target) {
        var route = route(level, start, target, 1024);
        if (route.isEmpty() || route.size() > 1024) return List.of();
        var result = new ArrayList<BlockPos>();
        result.add(start);
        result.addAll(route);
        return List.copyOf(result);
    }

    private List<BlockPos> route(Level level, BlockPos start, Destination target, int limit) {
        var next = directions(target.entrance());
        var road = roads.get(key(start.getX(), start.getZ()));
        if (road != null && Math.abs(start.getY() - road.getY()) <= 1) start = road;
        if (start.distManhattan(target.finish()) <= 1) return List.of();
        // Buildings and arena interiors can also be in the surveyed graph.
        if (!next.containsKey(start) && start.distSqr(target.finish()) < 36) {
            var direct = walk(level, start, target.finish(), next);
            if (direct != null) return direct;
        }
        var result = next.containsKey(start) ? new ArrayList<BlockPos>() : walk(level, start, null, next);
        if (result == null) return List.of();
        var pos = result.isEmpty() ? start : result.getLast();
        while (result.size() < limit && !pos.equals(target.entrance())) {
            pos = next.get(pos);
            result.add(pos);
        }
        if (pos.equals(target.entrance()) && pos.distManhattan(target.finish()) > 1 && result.size() < limit) {
            var end = walk(level, pos, target.finish(), next);
            if (end != null) result.addAll(end);
        }
        return result;
    }
}
