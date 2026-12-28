package com.pedrodalben.bigminecraftaddons.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;

/** Only a ticket travels with a full-inventory box. Its value lives in the overworld. */
final class PendingBoxes extends SavedData {
    private static final String TICKET = "bigminecraftaddons:pending_box";
    private static final Factory<PendingBoxes> FACTORY = new Factory<>(PendingBoxes::new, PendingBoxes::load, null);
    private final Map<UUID, MysteryLoot.Entry> prizes = new HashMap<>();

    static PendingBoxes get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "bigminecraftaddons_pending_boxes");
    }

    private CompoundTag data(ItemStack box) {
        return box.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    MysteryLoot.Entry resolve(ItemStack box, Integer legacy, Supplier<MysteryLoot.Entry> draw) {
        var tag = data(box);
        if (tag.contains(TICKET)) {
            return legacy == null && tag.hasUUID(TICKET) ? prizes.get(tag.getUUID(TICKET)) : null;
        }
        if (legacy == null) return draw.get();
        return legacy >= 0 && legacy < MysteryLoot.LEGACY.entries.size() ? MysteryLoot.LEGACY.entries.get(legacy) : null;
    }

    void reserve(ItemStack box, MysteryLoot.Entry prize) {
        if (data(box).contains(TICKET)) return;
        UUID ticket = UUID.randomUUID();
        prizes.put(ticket, prize);
        CustomData.update(DataComponents.CUSTOM_DATA, box, tag -> tag.putUUID(TICKET, ticket));
        setDirty();
    }

    void claim(ItemStack box) {
        var tag = data(box);
        if (tag.hasUUID(TICKET) && prizes.remove(tag.getUUID(TICKET)) != null) setDirty();
    }

    static PendingBoxes load(CompoundTag tag, HolderLookup.Provider lookup) {
        var boxes = new PendingBoxes();
        var entries = tag.getCompound("prizes");
        for (var key : entries.getAllKeys()) {
            var prize = entries.getCompound(key);
            boxes.prizes.put(UUID.fromString(key), new MysteryLoot.Entry(prize.getString("item"), prize.getInt("count"), 1));
        }
        return boxes;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        var entries = new CompoundTag();
        prizes.forEach((ticket, prize) -> {
            var value = new CompoundTag();
            value.putString("item", prize.item());
            value.putInt("count", prize.count());
            entries.put(ticket.toString(), value);
        });
        tag.put("prizes", entries);
        return tag;
    }
}
