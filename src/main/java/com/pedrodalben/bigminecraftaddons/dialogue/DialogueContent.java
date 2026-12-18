package com.pedrodalben.bigminecraftaddons.dialogue;

import java.util.ArrayList;
import java.util.List;

/** Avoid repeating a guide's hint when its discovery already contains the same sentence. */
final class DialogueContent {
    private DialogueContent() {}

    static String combine(List<String> captured, String extra) {
        var messages = new ArrayList<>(captured);
        if (!extra.isBlank()) {
            String candidate = comparable(extra);
            boolean duplicate = !candidate.isEmpty() && messages.stream()
                    .map(DialogueContent::comparable).anyMatch(message -> message.contains(candidate));
            if (!duplicate) messages.add(extra);
        }
        return String.join("\n\n", messages);
    }

    private static String comparable(String text) {
        return text.replaceAll("(?i)§[0-9a-fk-or]", "").replaceAll("\\s+", " ").strip();
    }
}
