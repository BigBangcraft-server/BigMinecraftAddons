package com.pedrodalben.bigminecraftaddons.client.effects;

import com.pedrodalben.bigminecraftaddons.effects.Effect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Pure storefront preview, independent of world and network. Supply a frozen tick for reduced motion. */
public final class EffectPreview {
    private EffectPreview() {}

    public enum State { LOCKED, UNLOCKED, EQUIPPED }

    public static State state(Effect e, boolean receipt, String equippedId) {
        if (!receipt) return State.LOCKED;
        return e.id.equals(equippedId) ? State.EQUIPPED : State.UNLOCKED;
    }

    /** Reserve a 96 by 64 rectangle. Caller owns labels, clipping and controls. */
    public static void draw(GuiGraphics gui, Effect e, int x, int y, long tick) {
        ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", e.texture());
        boolean trail = e.slot == Effect.Slot.TRAIL;
        boolean continuous = trail || e.slot == Effect.Slot.AURA;
        for (int i = 0; i < 8; i++) {
            int age = Math.floorMod(tick + (continuous ? 5L * i : 0), continuous ? 40 : 34);
            if (age >= 18) continue;
            var m = e.pose(i, age / 18.0);
            int px = x + 48 + (int)(trail ? 32 - age * 3.6 : m.x() * 41);
            int py = y + 47 + (int)(m.z() * 10 - m.y() * 27);
            int size = Math.round(76 * m.size());
            gui.setColor(1, 1, 1, m.alpha());
            gui.blit(icon, px-size/2, py-size/2, 0, 0, size, size, size, size);
        }
        gui.setColor(1, 1, 1, 1);
    }
}
