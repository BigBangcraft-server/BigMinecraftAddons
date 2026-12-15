package com.pedrodalben.bigminecraftaddons.client.dungeon;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;

/** The server marks only the visual belonging to the expedition chest. */
public final class ChestVisual {
    private ChestVisual() {}

    public static boolean marked(Display.ItemDisplay entity) {
        var data = entity.getItemStack().get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getString("bbd_visual").equals("bau_farol");
    }
}
