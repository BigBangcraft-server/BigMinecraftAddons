package com.pedrodalben.bigminecraftaddons.wardrobe;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** One exclusive selection per Essentials category, for the current session only. */
record FittingRoom(Map<String, String> slots, Set<String> owned, Map<String, String> worn) {
    private static final String API = "com.pedrodalben.bigbangessentials.economy.gems.";

    FittingRoom {
        slots = Map.copyOf(slots);
        owned = Set.copyOf(owned);
        worn = Map.copyOf(worn);
        for (var e : worn.entrySet()) {
            if (!owned.contains(e.getValue()) || !e.getKey().equals(slots.get(e.getValue())))
                throw new IllegalArgumentException("Seleção sem recibo");
        }
    }

    // Read the six slot definitions from Essentials. No parallel product list.
    static Map<String, String> catalog() throws ReflectiveOperationException {
        Class<?> category = Class.forName(API + "shop.Wardrobe$Category");
        var slots = new HashMap<String, String>();
        for (Object entry : category.getEnumConstants()) {
            String key = (String) category.getField("id").get(entry);
            if (!Set.of("head", "mochila", "effects_aura", "effects_trail", "effects_arrival", "effects_capture").contains(key))
                continue;
            for (Object item : (Set<?>) category.getField("products").get(entry)) {
                if (slots.put((String) item, key) != null) throw new IllegalStateException("ID duplicado");
            }
        }
        if (slots.size() < 36 || slots.size() > 47) throw new IllegalStateException("Catálogo incompatível");
        return Map.copyOf(slots);
    }

    static Set<?> receipts(UUID id) {
        try {
            Class<?> api = Class.forName(API + "api.GemsApi");
            if (Integer.valueOf(1).equals(api.getMethod("version").invoke(null)))
                return (Set<?>) api.getMethod("entitlements", UUID.class).invoke(null, id);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
        return null;
    }

    static FittingRoom refresh(Map<String, String> slots, Set<?> receipts, Map<String, String> previous, String toggle) {
        var owned = new java.util.HashSet<>(slots.keySet());
        owned.retainAll(receipts);
        var selected = new HashMap<String, String>();
        previous.forEach((slot, id) -> {
            if (owned.contains(id) && slot.equals(slots.get(id))) selected.put(slot, id);
        });
        if (owned.contains(toggle)) {
            String slot = slots.get(toggle);
            if (!selected.remove(slot, toggle)) selected.put(slot, toggle);
        }
        return new FittingRoom(slots, owned, selected);
    }
}
