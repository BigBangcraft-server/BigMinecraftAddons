package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.wings.Wings;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GemGalleryTest {
    private CompoundTag view(String name) {
        var d = new CompoundTag();
        d.putInt("version", 2);
        d.putString("view", name);
        d.putLong("available", 0L);
        return d;
    }

    @Test void collectionCountsWingsAndReceiptsButNotSafariOrDuplicateIds() {
        var all = new java.util.ArrayList<FittingFrame.Item>();
        for (int i=0;i<47;i++) all.add(new FittingFrame.Item(
                i<23?"head_"+i:i<35?"mochila_"+i:"effects_"+i,i==23,i==23));
        assertEquals("3/62",GemGallery.collectionCount(2,new FittingFrame(all)));
        assertEquals("",GemGallery.collectionCount(2,null));
        all.add(all.getFirst());
        assertEquals("",GemGallery.collectionCount(2,new FittingFrame(all)));
        all.set(47,new FittingFrame.Item("shiny",true,false));
        assertEquals("",GemGallery.collectionCount(2,new FittingFrame(all)));
    }

    @Test void legacyAndUnrecognizedPagesKeepServiceScreen() {
        var d = view("home");
        assertTrue(GemGallery.accepts(d, "home", i -> true));
        assertFalse(GemGallery.accepts(d, "products", i -> true));
        assertFalse(GemGallery.accepts(d, "home", i -> i != 22));
        d.putInt("version", 3);
        assertFalse(GemGallery.accepts(d, "home", i -> true));
        assertFalse(GemGallery.accepts(new CompoundTag(), "home", i -> true));
    }

    @Test void wardrobeKeepsPreviewSeparateFromPurchaseAndEquip() {
        var data = view("wardrobe");
        data.putString("category", "mochila");
        var item = new CompoundTag();
        item.putLong("cost", 25);
        item.putString("id", "mochila_polar");
        item.putString("detail", "Travessia Polar");
        data.put("slot22", item);
        assertTrue(GemGallery.accepts(data, "products", i -> i == 45 || i == 49));
        assertFalse(GemGallery.accepts(data, "products", i -> true));
        item.putBoolean("owned", true);
        assertTrue(GemGallery.accepts(data, "products", i -> true));
        data.putString("view", "wardrobe_confirm");
        assertFalse(GemGallery.accepts(data, "confirm", i -> true));
        item.putBoolean("owned", false);
        item.putBoolean("available", true);
        assertTrue(GemGallery.accepts(data, "confirm", i -> i != 32));
        item.putLong("cost", 20);
        assertFalse(GemGallery.accepts(data, "confirm", i -> true));
    }

    @Test void allFifteenDistinctModelsAndMatchingRightsAreRequired() {
        var d = view("wings");
        for (int n=1; n<=15; n++) {
            var item = new CompoundTag();
            item.putString("id", Wings.ALL.get(n).id());
            item.putLong("cost", 50);
            item.putBoolean("owned", n == 1);
            d.put("slot"+n, item);
        }
        assertTrue(GemGallery.accepts(d,"products",i -> i != 1));
        assertFalse(GemGallery.accepts(d,"products",i -> true));
        d.put("slot2", d.getCompound("slot3"));
        assertFalse(GemGallery.accepts(d,"products",i -> i != 1));
    }

    @Test void missingComboRateAndMissingCancelNeverSelectConfirmation() {
        var d = view("boost_confirm");
        var item = new CompoundTag();
        item.putString("id", "combo_floresta");
        item.putLong("cost", 30);
        for (String k : new String[]{"scope","duration","rate"}) item.putString(k,k);
        d.put("slot22", item);
        assertFalse(GemGallery.accepts(d,"confirm",i -> true));
        item.putString("shiny","Shiny ×5");
        assertFalse(GemGallery.accepts(d,"confirm",i -> i != 30));
        assertTrue(GemGallery.accepts(d,"confirm",i -> i != 32));
    }
}
