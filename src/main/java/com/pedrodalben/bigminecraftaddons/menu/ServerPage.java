package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneText;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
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
    private final Map<Integer, Card> cards = new HashMap<>();
    private final Map<Integer, String> pokemon = new HashMap<>();
    private final Map<Integer, java.time.Instant> deadlines = new HashMap<>();
    private boolean paginated;
    private boolean phone;
    private long highlighted;
    private int frame, backdrop;

    private record Card(ItemStack icon, Component label, List<Component> details) {}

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
        cards.put(slot, new Card(stack.copy(), label, List.of(details)));
        if (action == null) actions.remove(slot);
        else actions.put(slot, action);
        return this;
    }

    public ServerPage avatarStyle(int frame, int backdrop) {
        this.frame = frame & 0xFFFFFF;
        this.backdrop = backdrop & 0xFFFFFF;
        return this;
    }

    /** Opt in only for pages whose callbacks and lifecycle have been reviewed for phone sessions. */
    public ServerPage phone() {
        phone = true;
        return this;
    }

    /** Adds an animated portrait to the phone presentation while retaining the original card. */
    public ServerPage pokemon(int slot, String speciesAndAspects) {
        pokemon.put(slot, speciesAndAspects);
        return this;
    }

    public void highlight(int slot) {
        if (slot >= 0 && slot < ROWS * 9) highlighted |= 1L << slot;
    }

    public ServerPage deadline(int slot, java.time.Instant deadline) {
        CustomData.update(DataComponents.CUSTOM_DATA, items.getItem(slot),
                data -> data.putLong("bma_deadline_ms", deadline.toEpochMilli()));
        deadlines.put(slot, deadline);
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
        if (!isCurrent() || !available.getAsBoolean()) return;
        if (phone && openPhone()) return;
        owner.openMenu(this);
    }

    private boolean openPhone() {
        // Keep the original visual treatment until phone support exists for these effects.
        if (frame != 0 || backdrop != 0 || !PhoneMenus.supportsComponents(owner)) return false;
        var callbacks = new LinkedHashMap<String, Runnable>();
        for (var entry : actions.entrySet()) callbacks.put("slot_" + entry.getKey(), entry.getValue());
        try {
            Supplier<PhonePage> view = this::phoneView;
            var page = view.get();
            page.toJson();
            return deadlines.isEmpty() ? PhoneMenus.open(owner, page, callbacks, available)
                    : PhoneMenus.openDynamic(owner, view, callbacks, available);
        } catch (IllegalArgumentException | NullPointerException unsupported) {
            // Preserve the entire original page when its contents exceed the phone protocol.
            return false;
        }
    }

    private PhonePage phoneView() {
        var elements = new ArrayList<PhonePage.Element>();
        for (int slot = 0; slot < ROWS * 9; slot++) {
            var card = cards.get(slot);
            if (card == null) continue;
            String key = "slot_" + slot;
            var description = Component.empty();
            var deadline = deadlines.get(slot);
            if (deadline != null) description.append(Component.literal("Tempo: " + remaining(deadline)));
            for (int i = 0; i < card.details().size(); i++) {
                if (i > 0 || deadline != null) description.append(" • ");
                description.append(card.details().get(i));
            }
            var callback = actions.get(slot);
            String value = card.details().isEmpty() && deadline == null ? ""
                    : PhoneText.encode(description, owner.registryAccess());
            String icon = BuiltInRegistries.ITEM.getKey(card.icon().getItem()).toString();
            var caption = (highlighted & (1L << slot)) == 0 ? card.label()
                    : Component.literal("★ ").append(card.label());
            String label = PhoneText.encode(caption, owner.registryAccess());
            if (pokemon.containsKey(slot)) {
                elements.add(PhonePage.Element.pokemon("pokemon_" + slot, label, pokemon.get(slot)));
            }
            elements.add(new PhonePage.Element(key, callback == null ? PhonePage.Kind.VALUE : PhonePage.Kind.BUTTON,
                    label, value, icon));
        }
        return new PhonePage(PhoneText.encode(title, owner.registryAccess()), PhonePage.Orientation.PORTRAIT,
                elements, PhoneConfig.theme());
    }

    private static String remaining(java.time.Instant deadline) {
        long seconds = Math.max(0, java.time.Duration.between(java.time.Instant.now(), deadline).getSeconds());
        long days = seconds / 86_400;
        return (days == 0 ? "" : days + "d ") + String.format(java.util.Locale.ROOT, "%02d:%02d:%02d",
                seconds / 3600 % 24, seconds / 60 % 60, seconds % 60);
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
