package com.pedrodalben.bigminecraftaddons.client.screen;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

final class VipNavigation {
    // Retain the identity of an inserted tab if a reload arrives while the trainer menu is open.
    private static final List<MenuDefinition.Widget> ENTRY = Collections.unmodifiableList(new ArrayList<>());
    private static final VipPresentation.Tab LEGACY = new VipPresentation.Tab("VIPs", "minecraft:amethyst_shard", 2);
    private static MenuScreen origin;
    private static VipPresentation.Tab entry;

    static void update(String data) {
        try {
            var tab = VipPresentation.tab(data);
            var icon = ResourceLocation.parse(tab.icon());
            if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(icon)) throw new IllegalArgumentException();
            // Only store plain data here. The trainer menu codecs may not have initialized yet.
            entry = tab;
        } catch (RuntimeException invalid) {
            entry = null;
        }
        clear();
    }

    static void disconnect() {
        entry = null;
        clear();
    }

    private VipNavigation() {}
    static boolean isEntry(MenuDefinition.Tab tab) { return tab.widgets() == ENTRY; }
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
        var root = connection.getCommands().getRoot().getChild("easyvip");
        boolean remote = root.getChild("central") != null && net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
                .canSend(com.pedrodalben.bigminecraftaddons.menu.VipWire.TYPE);
        var vip = remote ? entry : LEGACY;
        if (vip != null && tabs.stream().noneMatch(t -> t.id().equals("vips"))) {
            tabs.add(Math.min(vip.index(), tabs.size()), new MenuDefinition.Tab("vips",
                    new MenuDefinition.Caption(vip.label(), false), ResourceLocation.parse(vip.icon()), ENTRY, List.of()));
        }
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
