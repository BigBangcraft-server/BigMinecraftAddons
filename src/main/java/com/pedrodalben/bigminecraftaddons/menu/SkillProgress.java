package com.pedrodalben.bigminecraftaddons.menu;

import java.util.regex.Pattern;

/** The server already computes the percentage and balances for the legacy lore. */
public record SkillProgress(int percent, String status, String total, String remaining) {
    private static final Pattern BAR = Pattern.compile("[|·]{10} (100|[0-9]{1,2})%");

    public static SkillProgress parse(String[] lines) {
        for (int i = 0; i <= 1 && i + 2 < lines.length; i++) {
            var bar = BAR.matcher(lines[i]);
            if (bar.matches()) return new SkillProgress(Integer.parseInt(bar.group(1)),
                    i == 0 ? "" : lines[0], lines[i + 1], lines[i + 2]);
        }
        return null;
    }
}
