package com.pedrodalben.bigminecraftaddons.radar;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Resolve one representative icon per species, regardless of the actual form and shiny state. */
public final class IconIndex {
    public static final String ROOT = "textures/radar/maxi";
    private static final Pattern FILE = Pattern.compile(ROOT + "/([0-9]{4})_([a-z0-9_-]+)/(.+)\\.png");
    private final Map<Integer, String> paths = new TreeMap<>();

    public void add(String path) {
        var match = FILE.matcher(path);
        if (!match.matches() || path.contains("shiny") || path.contains("gigantamax")) return;
        var name = clean(match.group(2));
        var preference = Comparator.<String>comparingInt(p -> rank(name, p))
                .thenComparingInt(String::length).thenComparing(Comparator.naturalOrder());
        paths.merge(Integer.parseInt(match.group(1)), path, (a, b) -> preference.compare(a, b) <= 0 ? a : b);
    }

    private static String clean(String name) {
        return name.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
    }

    private static int rank(String name, String path) {
        var file = path.substring(path.lastIndexOf('/') + 1, path.length() - 4);
        if (clean(file).equals(name)) return 0;
        if (file.equals("zygarde_50percent") || file.equals("palafin_zero") || file.equals("wishiwashi_solo")
                || file.equals("gimmighoul_chest") || file.equals("dudunsparce_two_segment")) return 1;
        if (file.startsWith(name + "_")) return 2;
        return 3;
    }

    public String path(int nationalNumber) { return paths.get(nationalNumber); }
    public int size() { return paths.size(); }
}
