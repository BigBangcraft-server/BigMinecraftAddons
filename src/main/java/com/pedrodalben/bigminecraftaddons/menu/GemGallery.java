package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.wings.Wings;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;

/** Optional metadata on service_v1. Unknown layouts keep the normal service screen. */
public final class GemGallery {
    public static final List<String> REGIONS = List.of("floresta", "deserto", "oceano", "vale", "ruinas", "draconico");

    private GemGallery() {}

    static boolean accepts(CompoundTag data, String page, IntPredicate action) {
        if (data.getInt("version") != 2 || !data.contains("available") || !action.test(45)) return false;
        String view = data.getString("view");
        return switch (view) {
            case "home" -> page.equals("home") && action.test(20) && action.test(22)
                    && action.test(38) && action.test(40);
            case "wings" -> page.equals("products") && action.test(49) && items(data, true, action);
            case "safari" -> page.equals("safari") && action.test(43) && items(data, false, action);
            case "wing_confirm", "boost_confirm" -> {
                var item = data.getCompound("slot22");
                yield page.equals("confirm") && action.test(30) && item.getLong("cost") > 0
                        && (view.equals("wing_confirm") ? Wings.index(item.getString("id")) > 0 : boost(item));
            }
            default -> false;
        };
    }

    private static boolean items(CompoundTag data, boolean wings, IntPredicate action) {
        var seen = new HashSet<String>();
        for (int i = 0; i < 54; i++) {
            if (!data.contains("slot" + i)) continue;
            var item = data.getCompound("slot" + i);
            String id = item.getString("id");
            if (!seen.add(id)) return false;
            if (wings) {
                if (Wings.index(id) <= 0 || item.getLong("cost") <= 0
                        || item.getBoolean("owned") == action.test(i)) return false;
            } else if (!boost(item)) return false;
        }
        return !wings || seen.size() == 15;
    }

    private static boolean boost(CompoundTag item) {
        String id = item.getString("id");
        return item.contains("rate") && item.contains("duration") && item.contains("scope")
                && (id.equals("shiny") || REGIONS.contains(id) ||
                    id.startsWith("combo_") && REGIONS.contains(id.substring(6)) && item.contains("shiny"));
    }
}
