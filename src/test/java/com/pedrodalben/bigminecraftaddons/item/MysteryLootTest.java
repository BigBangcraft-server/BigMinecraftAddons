package com.pedrodalben.bigminecraftaddons.item;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MysteryLootTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void defaultsAndArbitraryPoolSizes() throws Exception {
        var defaults = MysteryLoot.parse(MysteryLoot.defaults(), id -> 64);
        assertEquals(MysteryLoot.LEGACY.entries, defaults.entries);
        String one = "{\"item\":\"minecraft:diamond\",\"count\":7,\"weight\":10}";
        var pool = MysteryLoot.parse("[" + (one + ",").repeat(5) + one.replace(":7", ":9") + "]", MysteryLoot::limit);
        assertEquals(60, pool.total);
        assertEquals(7, pool.pick(49).count());
        assertEquals(9, pool.pick(50).count());
    }

    @Test
    void malformedEntriesRejectTheWholeTable() {
        String valid = "{\"item\":\"minecraft:diamond\",\"count\":7,\"weight\":10}";
        for (String value : List.of("[]", "null", "[{}]", "[" + valid + "]{}", "[" + valid + ",]",
                "[" + valid + "," + valid.replace(":10", ":2147483647") + "]",
                "[" + valid + "," + valid.replace("diamond", "missing_item") + "]")) {
            assertThrows(Exception.class, () -> MysteryLoot.parse(value, MysteryLoot::limit), value);
        }
        for (String change : List.of("65", "0", "-2", "1.5", "1e1", "\"1\"", "true", "7,\"count\":7",
                "7,\"extra\":1", "2147483648")) {
            String json = "[" + valid.replace(":7", ":" + change) + "]";
            assertThrows(IllegalArgumentException.class, () -> MysteryLoot.parse(json, MysteryLoot::limit), change);
        }
        for (String item : List.of("minecraft:air", "stone", "minecraft:bow", "a:B", ":apple")) {
            String json = "[" + valid.replace("minecraft:diamond", item) + "]";
            assertThrows(IllegalArgumentException.class, () -> MysteryLoot.parse(json, MysteryLoot::limit), item);
        }
    }

    @Test
    void ticketSurvivesReloadAndCanOnlyBeRedeemedOnce() {
        var box = new ItemStack(Items.CHEST);
        var first = new PendingBoxes();
        var prize = new MysteryLoot.Entry("minecraft:diamond", 7, 1);
        var legacy = first.resolve(box, 3, () -> fail("reroll"));
        assertEquals(new MysteryLoot.Entry("bigminecraftaddons:raid_key_2", 1, 5), legacy);
        assertEquals(3, MysteryLoot.legacyIndex(new MysteryLoot.Entry(legacy.item(), 1, 900)));
        assertEquals(-1, MysteryLoot.legacyIndex(new MysteryLoot.Entry(legacy.item(), 2, 5)));
        first.reserve(box, prize);
        first.reserve(box, legacy);
        var restored = PendingBoxes.load(first.save(new CompoundTag(), null), null);
        var copy = box.copy();
        assertEquals(prize, restored.resolve(copy, null, () -> fail("reroll")));
        assertNull(restored.resolve(copy, 3, () -> fail("conflict")));
        restored.claim(box);
        assertNull(restored.resolve(copy, null, () -> fail("replay")));
        CustomData.update(DataComponents.CUSTOM_DATA, copy, tag -> tag.putString("bigminecraftaddons:pending_box", "minecraft:diamond"));
        assertNull(restored.resolve(copy, null, () -> fail("forged")));
    }
}
