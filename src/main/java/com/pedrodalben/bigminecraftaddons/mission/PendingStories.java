package com.pedrodalben.bigminecraftaddons.mission;

import java.util.ArrayList;
import java.util.List;

/** Ordered mission IDs are saved on the player until the corresponding story is read. */
final class PendingStories {
    private PendingStories() {}

    static List<String> add(List<String> pending, String id) {
        if (pending.contains(id)) return pending;
        var next = new ArrayList<>(pending);
        next.add(id);
        return List.copyOf(next);
    }

    static List<String> acknowledge(List<String> pending, String id) {
        if (pending.isEmpty() || !pending.getFirst().equals(id)) return pending;
        return List.copyOf(pending.subList(1, pending.size()));
    }
}
