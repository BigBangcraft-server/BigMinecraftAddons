package com.pedrodalben.bigminecraftaddons.client.dialogue;

import java.util.ArrayList;
import java.util.List;

/** Keeps sentence endings together when a conversation spans multiple pages. */
final class DialoguePagination {
    private DialoguePagination() {}

    static List<Integer> pageSizes(List<String> lines) {
        var sizes = new ArrayList<Integer>();
        int offset = 0;
        while (offset < lines.size()) {
            int remaining = lines.size() - offset;
            if (remaining <= 4) {
                sizes.add(remaining);
                break;
            }
            int count = 0;
            for (int i = 0; i < 4; i++) {
                String line = lines.get(offset + i).strip();
                if (line.isEmpty() || line.endsWith(".") || line.endsWith("!")
                        || line.endsWith("?") || line.endsWith("…")) count = i + 1;
            }
            if (count == 0) count = remaining == 5 ? 3 : 4;
            sizes.add(count);
            offset += count;
        }
        return List.copyOf(sizes);
    }
}
