package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.CustomData;

/** A server-owned page rendered by the common owo menu. */
public final class ServerPage implements ExtendedScreenHandlerFactory<CompoundTag> {
    private static final int ROWS = 6;
    private static final int BACK = 45;
    private static final int CLOSE = 53;
    private final ServerPlayer owner;
    private final String id;
    private final Component title;
    private final BooleanSupplier available;
    private final SimpleContainer items = new SimpleContainer(ROWS * 9);
    private final Map<Integer, Runnable> actions = new HashMap<>();
    private boolean paginated;
    private long highlighted;
    private int frame, backdrop;

    public ServerPage(ServerPlayer owner, String id, Component title, BooleanSupplier available) {
        this.owner = owner;
        this.id = BigMinecraftAddons.id(id).toString();
        this.title = title;
        this.available = available;
    }

    public ServerPage card(int slot, ItemStack stack, Component label, Runnable action, Component... details) {
        ItemStack icon = stack.copy();
        icon.set(DataComponents.CUSTOM_NAME, label);
        if (details.length > 0) icon.set(DataComponents.LORE, new ItemLore(java.util.List.of(details)));
        items.setItem(slot, icon);
        if (action == null) actions.remove(slot);
        else actions.put(slot, action);
        return this;
    }

    public ServerPage avatarStyle(int frame, int backdrop) {
        this.frame = frame & 0xFFFFFF;
        this.backdrop = backdrop & 0xFFFFFF;
        return this;
    }

    public void highlight(int slot) {
        if (slot >= 0 && slot < ROWS * 9) highlighted |= 1L << slot;
    }

    public ServerPage deadline(int slot, java.time.Instant deadline) {
        CustomData.update(DataComponents.CUSTOM_DATA, items.getItem(slot),
                data -> data.putLong("bma_deadline_ms", deadline.toEpochMilli()));
        return this;
    }

    public ServerPage back(Runnable action) {
        return card(BACK, new ItemStack(Items.ARROW), Component.translatable("screen.bigminecraftaddons.services.back"), action);
    }

    public ServerPage paginate(int page, Runnable previous, Runnable next) {
        paginated = true;
        card(47, new ItemStack(Items.ARROW), Component.translatable("screen.bigminecraftaddons.services.previous"), previous);
        card(49, new ItemStack(Items.PAPER), Component.translatable("screen.bigminecraftaddons.services.page", page + 1), null);
        return card(51, new ItemStack(Items.ARROW), Component.translatable("screen.bigminecraftaddons.services.next"), next);
    }

    public void open() {
        if (isCurrent() && available.getAsBoolean()) owner.openMenu(this);
    }

    private boolean isCurrent() {
        return owner.getServer() != null && owner.getServer().getPlayerList().getPlayer(owner.getUUID()) == owner;
    }

    @Override public Component getDisplayName() {
        return title;
    }

    @Override public CompoundTag getScreenOpeningData(ServerPlayer player) {
        var tag = new CompoundTag();
        tag.putString("page", id);
        tag.putInt("rows", ROWS);
        tag.putLong("server_time", System.currentTimeMillis());
        tag.putInt("frame", frame);
        tag.putLong("highlighted", highlighted);
        tag.putInt("backdrop", backdrop);
        tag.putInt("back", BACK);
        tag.putInt("close", CLOSE);
        tag.putBoolean("pagination", paginated);
        long mask = 0;
        for (int slot : actions.keySet()) mask |= 1L << slot;
        tag.putLong("primary", mask);
        return tag;
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (player != owner || !isCurrent() || !available.getAsBoolean()) return null;
        var callbacks = Map.copyOf(actions);
        return new ChestMenu(ServiceMenu.TYPE, id, inventory, items, ROWS) {
            private boolean busy;

            @Override public boolean stillValid(Player player) {
                return player == owner && available.getAsBoolean();
            }

            @Override public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override public void clicked(int slot, int button, ClickType click, Player player) {
                if (player != owner || !isCurrent() || owner.containerMenu != this || busy) return;
                if (!available.getAsBoolean()) {
                    owner.closeContainer();
                    return;
                }
                busy = true;
                try {
                    if (click == ClickType.PICKUP && button == 0 && getCarried().isEmpty()) {
                        var callback = callbacks.get(slot);
                        if (callback != null) callback.run();
                    }
                } finally {
                    busy = false;
                    if (owner.containerMenu == this) sendAllDataToRemote();
                }
            }
        };
    }
}
