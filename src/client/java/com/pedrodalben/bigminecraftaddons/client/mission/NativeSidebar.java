package com.pedrodalben.bigminecraftaddons.client.mission;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionHud;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.scores.DisplaySlot;

/** One-time compatibility bridge. Layout and values always come from vanilla packets. */
record NativeSidebar(boolean visible) implements CustomPacketPayload {
    private static final Type<NativeSidebar> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("bigbangessentials", "sidebar/visibility_v1"));
    private static Boolean last;

    public Type<NativeSidebar> type() { return TYPE; }

    static void register() {
        PayloadTypeRegistry.playC2S().register(TYPE, StreamCodec.composite(
                ByteBufCodecs.BOOL, NativeSidebar::visible, NativeSidebar::new));
    }

    static void reset() { last = null; }

    static boolean managed(Minecraft client) {
        return client.level != null && client.level.getScoreboard().getObjective("bbe_hud_owner") != null;
    }

    static void update(Minecraft client, ObjectivePins pins) {
        if (client.getConnection() == null || !ClientPlayNetworking.canSend(TYPE)) {
            reset();
            return;
        }
        var scores = client.level.getScoreboard();
        var sidebar = scores.getDisplayObjective(DisplaySlot.SIDEBAR);
        var cobblemon = CobblemonClient.INSTANCE;
        var data = cobblemon.getClientPlayerData();
        boolean starterPrompt = data != null && data.getPromptStarter() && !data.getStarterLocked()
                && !data.getStarterSelected() && !cobblemon.getCheckedStarterScreen();
        boolean show = pins.visible() && !ExpeditionHud.active() && !starterPrompt
                && (!pins.hideInBattle() || cobblemon.getBattle() == null)
                && (sidebar == null || sidebar.getName().equals("bbe_porto"));
        if (last == null || show != last) {
            ClientPlayNetworking.send(new NativeSidebar(show));
            last = show;
        }
    }
}
