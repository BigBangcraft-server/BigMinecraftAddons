package com.pedrodalben.bigminecraftaddons.client.screen;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

final class VipNavigation {
    private static final MenuDefinition.Tab VIP = new MenuDefinition.Tab("vips",new MenuDefinition.Caption("VIPs",false),
            ResourceLocation.withDefaultNamespace("amethyst_shard"),List.of(),List.of());
    private static MenuScreen origin;

    private VipNavigation() {}
    static boolean isEntry(MenuDefinition.Tab tab) { return tab == VIP; }
    static MenuDefinition withTab(MenuDefinition input) {
        var connection=Minecraft.getInstance().getConnection();
        if (connection==null || connection.getCommands().getRoot().getChild("easyvip")==null) return input;
        var tabs=new ArrayList<MenuDefinition.Tab>();
        var seen=new HashSet<String>();
        for (var tab : input.tabs()) {
            // Retain custom pages, links and presentation. Collapse only duplicate service shortcuts.
            var widgets=unique(tab.widgets(),seen);
            var side=unique(tab.sidebar(),seen);
            tabs.add(widgets.equals(tab.widgets()) && side.equals(tab.sidebar()) ? tab :
                    new MenuDefinition.Tab(tab.id(),tab.label(),tab.icon(),widgets,side));
        }
        if (tabs.stream().noneMatch(t -> t.id().equals(VIP.id()))) tabs.add(Math.min(2,tabs.size()),VIP);
        return new MenuDefinition(input.title(),input.icon(),input.accent(),input.theme(),List.copyOf(tabs));
    }
    private static List<MenuDefinition.Widget> unique(List<MenuDefinition.Widget> widgets,Set<String> seen) {
        return widgets.stream().filter(w -> !(w instanceof MenuDefinition.Service s)
                || !s.command().equals("easyvip") || seen.add(s.command())).toList();
    }
    static void open(MenuScreen from,Minecraft mc) {
        var connection=mc.getConnection();
        if (connection==null) return;
        var root=connection.getCommands().getRoot().getChild("easyvip");
        if (root==null) return;
        boolean central=root.getChild("central")!=null &&
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(
                        com.pedrodalben.bigminecraftaddons.menu.VipWire.TYPE);
        origin=central?from:null;
        from.onClose();
        connection.sendCommand(central?"easyvip central":"easyvip comprar");
    }
    static void clear() { origin=null; }
    static void back(Minecraft mc,boolean main) {
        var from=origin;
        clear();
        if (from!=null) mc.setScreen(from);
        else if(main) MenuFiles.openDefault(mc);
    }
}
