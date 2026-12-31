package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import java.util.HashSet;

/** Display-only data, never an authorization to open or mutate storage. */
public final class BenefitDisplay {
    private BenefitDisplay() {}

    public static boolean fresh(long age) { return age >= 0 && age < 3000; }

    public static int bags(FittingFrame wardrobe) {
        if (wardrobe == null || wardrobe.items().isEmpty()) return -1;
        var seen = new HashSet<String>();
        int count = 0;
        for (var item : wardrobe.items()) {
            if (!item.id().startsWith("mochila_")) continue;
            if (!seen.add(item.id()) || seen.size() > 12) return -1;
            if (item.owned()) count++;
        }
        return seen.isEmpty() ? -1 : count;
    }

    public static String capacity(int n) {
        if (n < 0 || n > 12) return "Sem confirmação";
        return n == 1 ? "1 baú • 54 espaços" : n+" baús • "+(54*n)+" espaços";
    }

    public static String clock(int seconds) {
        int n = Math.max(0,seconds);
        return n/60+":"+(n%60<10?"0":"")+n%60;
    }
}
