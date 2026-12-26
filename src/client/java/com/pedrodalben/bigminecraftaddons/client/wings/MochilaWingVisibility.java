package com.pedrodalben.bigminecraftaddons.client.wings;

import net.minecraft.client.player.AbstractClientPlayer;

/** Read-only bridge. Keep WingLayer and its display state untouched. */
public final class MochilaWingVisibility {
    private MochilaWingVisibility() {}

    public static boolean occupied(AbstractClientPlayer player) {
        return player instanceof WingScreen.Mannequin || WingClient.DISPLAY.containsKey(player.getUUID());
    }
}
