package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.List;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * Client mirror of a server-owned page. The server keeps its own ChestMenu subclass and
 * actions. Vanilla handles the container id, inventory synchronization and close lifecycle.
 */
public final class ServiceMenu extends ChestMenu {
    public static final ExtendedScreenHandlerType<ServiceMenu, CompoundTag> TYPE =
            new ExtendedScreenHandlerType<>(ServiceMenu::new, ByteBufCodecs.COMPOUND_TAG);

    public static void register() {
        VipWire.register();
        Registry.register(BuiltInRegistries.MENU, BigMinecraftAddons.id("service_v1"), TYPE);
    }

    public final ResourceLocation page;
    public final CompoundTag gemGallery;
    public final CompoundTag skills;
    public final int size, back, close;
    public final int frame, backdrop;
    public final boolean pagination;
    public final boolean vip;
    public final String ticket, vipLayout;
    public final long previewMask;
    private final long highlighted;
    private final ServiceSlots actions;
    private final String[] vipButtons;
    private int revision;
    private final long openedAtNanos = System.nanoTime();
    private final long serverTime;

    private ServiceMenu(int id, Inventory inventory, CompoundTag data) {
        this(id, inventory, data, Math.clamp(data.getInt("rows"), 1, 6));
    }

    private ServiceMenu(int id, Inventory inventory, CompoundTag data, int rows) {
        super(TYPE, id, inventory, new SimpleContainer(rows * 9), rows);
        size = rows * 9;
        page = ResourceLocation.parse(data.getString("page"));
        skills = page.toString().equals("bigbangskills:panel") && size == 45 && data.getInt("skills_schema") == 1
                ? data : new CompoundTag();
        vip = page.getNamespace().equals("easyvip");
        vipLayout = vip ? data.getString("vip_layout") : "";
        ticket = vip ? data.getString("vip_ticket") : "";
        previewMask = vip ? data.getLong("vip_items") : 0;
        actions = new ServiceSlots(size, data.getIntArray("slots"), data.getLong("primary"), data.getLong("secondary"));
        var gallery = data.getCompound("gem_gallery");
        gemGallery = page.getNamespace().equals("bigmongems") && size == 54
                && GemGallery.accepts(gallery, page.getPath(), slot -> allows(slot, 0))
                ? gallery : new CompoundTag();
        vipButtons = vip && ticket.isEmpty() ? new String[size] : null;
        if (vipButtons != null) {
            for (int i = 0; i < size; i++) vipButtons[i] = data.getString("vip_button_" + i);
        }
        back = data.contains("back") ? data.getInt("back") : -1;
        close = data.contains("close") ? data.getInt("close") : -1;
        pagination = data.getBoolean("pagination");
        highlighted = data.getLong("highlighted");
        serverTime = data.getLong("server_time");
        frame = data.getInt("frame") & 0xFFFFFF;
        backdrop = data.getInt("backdrop") & 0xFFFFFF;
    }

    public String vipButton(int logical) {
        return vipButtons == null || !allows(logical, 0) ? "" : vipButtons[position(logical)];
    }

    public int position(int logical) {
        return actions.position(logical);
    }

    public boolean allows(int logical, int button) {
        return actions.allows(logical, button);
    }

    public boolean highlighted(int logical) {
        return logical >= 0 && logical < size && (highlighted & 1L << logical) != 0;
    }

    public long serverClock() {
        return serverTime == 0 ? 0 : serverTime + (System.nanoTime() - openedAtNanos) / 1_000_000;
    }

    public int revision() {
        return revision;
    }

    @Override
    public void initializeContents(int state, List<ItemStack> items, ItemStack carried) {
        super.initializeContents(state, items, carried);
        revision++;
    }

    @Override
    public void setItem(int slot, int state, ItemStack stack) {
        super.setItem(slot, state, stack);
        if (slot >= 0 && slot < size) revision++;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // Do not predict moving icons into the player's inventory on a page click.
    }
}
