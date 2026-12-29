package com.pedrodalben.bigminecraftaddons.client.screen;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Only the current reign is timed. Never interpret a legacy 0 h 0 min as a new victory. */
record ConquestView(String name, String defenses, boolean guardian, long elapsed, long received,
                    boolean precise, List<Member> members) {
    private static final Pattern OLD = Pattern.compile("(\\d+) h (\\d+) min • Defesas (\\d+)");
    record Member(String species, String form) {}

    static ConquestView read(String title, List<String> lore, String leader, int defenses,
                             boolean guardian, long elapsed, long received) {
        boolean precise = !leader.isBlank() && defenses >= 0;
        String count = precise ? Integer.toString(defenses) : "—";
        if (!precise) {
            leader = title.substring(title.indexOf(':')+1).strip();
            elapsed = -1;
            if (!lore.isEmpty()) {
                var old = OLD.matcher(lore.getFirst());
                if (old.find() && old.group(1).length() <= 9 && old.group(2).length() <= 2) {
                    count = old.group(3);
                    long minutes = Long.parseLong(old.group(1))*60 + Integer.parseInt(old.group(2));
                    if (minutes > 0) elapsed = minutes*60000;
                }
            }
        }
        var members = lore.stream().skip(1).limit(6).map(line -> {
            var parts = line.split(" • ", 2);
            String id = parts[0].strip().toLowerCase(Locale.ROOT);
            if (!id.contains(":")) id = "cobblemon:" + id;
            return new Member(id, parts.length == 2 ? parts[1].strip() : "");
        }).toList();
        return new ConquestView(leader, count, guardian, elapsed, received, precise, members);
    }

    String clock(long now) {
        if (guardian) return "Sem conquista";
        if (elapsed < 0) return precise ? "Sem registro" : "—";
        long seconds = elapsed / 1000 + (elapsed % 1000 + Math.max(0, now-received)) / 1000;
        long hours = seconds / 3600, minutes = seconds / 60 % 60;
        if (!precise) return "≈ " + hours + " h " + minutes + " min";
        String days = hours >= 24 ? (hours / 24) + "d " : "";
        return days + String.format(Locale.ROOT, "%02d:%02d:%02d", hours % 24, minutes, seconds % 60);
    }
}
