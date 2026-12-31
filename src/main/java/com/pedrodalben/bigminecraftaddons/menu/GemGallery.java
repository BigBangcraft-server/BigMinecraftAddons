package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.wings.Wings;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.nbt.CompoundTag;

/** Optional metadata on service_v1. Unknown layouts keep the normal service screen. */
public final class GemGallery {
    public static final List<String> REGIONS = List.of("floresta", "deserto", "oceano", "vale", "ruinas", "draconico");

    private GemGallery() {}

    /** Only permanent products count. Never infer a receipt from a selection or a booster. */
    public static String collectionCount(long wings, FittingFrame frame) {
        if (frame == null || frame.items().isEmpty() || wings < 0 || wings > 15) return "";
        var ids = new HashSet<String>();
        long count = wings;
        for (var item : frame.items()) {
            if (!ids.add(item.id()) || !item.id().matches("(head|mochila|effects)_[a-z0-9_]+")) return "";
            if (item.owned()) count++;
        }
        return count + "/" + (15 + ids.size());
    }

    static boolean accepts(CompoundTag data, String page, IntPredicate action) {
        if (data.getInt("version") != 2 || !data.contains("available") || !action.test(45)) return false;
        String view = data.getString("view");
        return switch (view) {
            case "home" -> page.equals("home") && action.test(20) && action.test(22)
                    && action.test(38) && action.test(40);
            case "categories" -> page.equals("categories") && action.test(10) && action.test(11)
                    && action.test(12) && action.test(13) && action.test(40);
            case "wardrobe" -> page.equals("products") && action.test(49) && wardrobe(data, action, false);
            case "wardrobe_confirm" -> page.equals("confirm") && action.test(30) && wardrobe(data, action, true);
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

    private static boolean wardrobe(CompoundTag data, IntPredicate action, boolean confirm) {
        String category = data.getString("category");
        int price = switch (category) {
            case "head" -> 15;
            case "mochila" -> 25;
            case "effects" -> 20;
            default -> 0;
        };
        if (price == 0) return false;
        var seen = new HashSet<String>();
        for (int slot = 0; slot < 54; slot++) {
            if (!data.contains("slot" + slot)) continue;
            var item = data.getCompound("slot" + slot);
            String id = item.getString("id");
            if (!id.startsWith(category + "_") || !seen.add(id) || item.getLong("cost") != price
                    || item.getString("detail").isBlank()) return false;
            boolean owned = item.getBoolean("owned"), available = item.getBoolean("available");
            if (confirm ? slot != 22 || owned || !available : action.test(slot) != (owned || available)) return false;
        }
        return !seen.isEmpty() && seen.size() <= 21;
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
