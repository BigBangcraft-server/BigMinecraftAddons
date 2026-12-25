package com.pedrodalben.bigminecraftaddons.client.mission;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.pedrodalben.bigminecraftaddons.client.dungeon.ExpeditionHud;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import java.util.List;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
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
    record Pins(List<String> ids) implements CustomPacketPayload {
        static final Type<Pins> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath("bigbangessentials", "sidebar/pins_v1"));
        static final StreamCodec<FriendlyByteBuf,Pins> CODEC = StreamCodec.composite(
                ByteBufCodecs.collection(java.util.ArrayList::new, ByteBufCodecs.stringUtf8(70), 4),
                Pins::ids, Pins::new);
        public Type<Pins> type() { return TYPE; }
    }

    private static List<String> previous;
    private static Boolean last;

    static void pins(MissionPackets.Board board, List<MissionPackets.Entry> entries, MissionPackets.Entry target) {
        if (!ClientPlayNetworking.canSend(Pins.TYPE)) return;
        var ids = new java.util.ArrayList<String>();
        if (board != null) {
            for (var e : entries) {
                var key = (e.daily() ? Long.toString(board.day()) : "fixed") + "/" + e.id();
                if (!ids.contains(key)) ids.add(e.equals(target) ? 0 : ids.size(), key);
            }
        }
        if (!ids.equals(previous)) {
            previous = List.copyOf(ids);
            ClientPlayNetworking.send(new Pins(previous));
        }
    }


    public Type<NativeSidebar> type() { return TYPE; }

    static void register() {
        PayloadTypeRegistry.playC2S().register(Pins.TYPE, Pins.CODEC);
        PayloadTypeRegistry.playC2S().register(TYPE, StreamCodec.composite(
                ByteBufCodecs.BOOL, NativeSidebar::visible, NativeSidebar::new));
    }

    static void reset() { last = null; previous = null; }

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
