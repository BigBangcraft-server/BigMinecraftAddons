package com.pedrodalben.bigminecraftaddons.wings;

import java.util.List;
import java.util.Set;

/** Append-only wire order. Index zero is reserved for compatibility, -1 means unequipped. */
public record Wings(String id, String name) {
    public static final List<Wings> ALL = List.of(
        new Wings("basic", "Andorinha"),
        new Wings("wing_01", "Monarca Solar"),
        new Wings("wing_02", "Dragão de Jade"),
        new Wings("wing_03", "Véu Fantasma"),
        new Wings("wing_04", "Mariposa do Eclipse"),
        new Wings("wing_05", "Fada do Orvalho"),
        new Wings("wing_06", "Ametista Imperial"),
        new Wings("wing_07", "Maré de Coral"),
        new Wings("wing_08", "Fênix de Brasa"),
        new Wings("wing_09", "Geada Boreal"),
        new Wings("wing_10", "Flor de Lótus"),
        new Wings("wing_11", "Serafim Dourado"),
        new Wings("wing_12", "Morcego Rubro"),
        new Wings("wing_13", "Engrenagem a Vapor"),
        new Wings("wing_14", "Raio Cobalto"),
        new Wings("wing_15", "Lua Crescente")
    );

    public static int index(String id) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).id.equals(id)) return i;
        return -1;
    }

    public static int mask(Set<?> rights) {
        int mask = 0;
        for (int i = 1; i < ALL.size(); i++) if (rights.contains(ALL.get(i).id)) mask |= 1 << i;
        return mask;
    }

    /** An unowned or retired selection does not provide flight or appearance. */
    static int display(int saved, int mask) {
        if (saved < 0 || saved >= ALL.size()) return -1;
        return owned(mask, saved) ? saved : -1;
    }

    public static boolean owned(int mask, int index) {
        return index > 0 && index < ALL.size() && (mask & (1 << index)) != 0;
    }
}
