package com.pedrodalben.bigminecraftaddons.phone;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Entry point for other server-side mods. The caller owns its permissions and business actions. */
public final class PhoneMenus {
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID);
    private static final Map<ServerPlayer, PhoneSession> SESSIONS = new java.util.IdentityHashMap<>();
    private static final Map<ServerPlayer, NativeReturn> NATIVE_RETURNS = new java.util.IdentityHashMap<>();
    private static final PhoneRateLimit<ServerPlayer> RATE_LIMIT = new PhoneRateLimit<>();
    private record NativeReturn(PhoneSession source, AbstractContainerMenu container, Runnable reopen,
                                BooleanSupplier available, long expiresAtNanos) {}

    private PhoneMenus() {}

    public static void register() {
        PhonePackets.register();
        ServerPlayNetworking.registerGlobalReceiver(PhonePackets.Activate.TYPE, (packet, context) -> {
            var player = context.player();
            var session = SESSIONS.get(player);
            if (session == null || !online(player)) return;
            if (!RATE_LIMIT.allow(player, System.nanoTime())) {
                dismiss(player, session);
                return;
            }
            if (player.containerMenu != player.inventoryMenu) {
                dismiss(player, session);
                return;
            }
            try {
                if (!session.id.equals(packet.session()) || session.revision != packet.revision()
                        || !session.available.getAsBoolean()) return;
                // Recheck the current view before executing an action. A delayed click cannot
                // invoke a button that was removed or whose data changed since it was drawn.
                if (session.view != null && refresh(player, session)) return;
                PhonePage page = PhonePage.fromJson(session.json);
                boolean visible = page.elements().stream().anyMatch(element ->
                        element.hasAction() && element.id().equals(packet.action()));
                if (!visible) {
                    dismiss(player, session);
                    return;
                }
                Map<String, String> inputs;
                try {
                    inputs = PhoneInputs.parse(packet.inputs(), page);
                } catch (IllegalArgumentException error) {
                    dismiss(player, session);
                    return;
                }
                if (!session.invoke(packet.session(), packet.revision(), packet.sequence(), packet.action(), inputs)) {
                    dismiss(player, session);
                    return;
                }
                // An action may replace this phone or open a native inventory. Only acknowledge
                // the old page if it is still the active, authorized view after the callback.
                if (SESSIONS.get(player) == session && player.containerMenu == player.inventoryMenu) {
                    if (!online(player) || !player.isAlive() || !session.available.getAsBoolean()) {
                        dismiss(player, session);
                    } else if (session.view == null || !refresh(player, session)) {
                        ServerPlayNetworking.send(player, new PhonePackets.Update(session.id, session.revision, session.json));
                    }
                }
            } catch (RuntimeException | LinkageError error) {
                LOGGER.error("Phone action failed for player {}", player.getUUID(), error);
                dismiss(player, session);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(PhonePackets.Close.TYPE, (packet, context) -> {
            var session = SESSIONS.get(context.player());
            if (session != null && session.id.equals(packet.session())) SESSIONS.remove(context.player());
        });
        ServerPlayNetworking.registerGlobalReceiver(PhonePackets.Home.TYPE, (packet, context) -> {
            boolean opened = false;
            try {
                opened = packet.request() > 0 && RATE_LIMIT.allow(context.player(), System.nanoTime())
                        && PhoneConfig.openRequested(context.player(), packet.request());
            } catch (RuntimeException | LinkageError error) {
                LOGGER.error("Phone home could not be opened for {}", context.player().getUUID(), error);
            }
            if (!opened) {
                if (ServerPlayNetworking.canSend(context.player(), PhonePackets.Unavailable.TYPE)) {
                    ServerPlayNetworking.send(context.player(), new PhonePackets.Unavailable(packet.request()));
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            SESSIONS.remove(handler.player);
            NATIVE_RETURNS.remove(handler.player);
            RATE_LIMIT.remove(handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { SESSIONS.clear(); NATIVE_RETURNS.clear(); RATE_LIMIT.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(PhoneMenus::tickNativeReturns);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            for (var player : server.getPlayerList().getPlayers()) {
                var session = SESSIONS.get(player);
                if (session != null) {
                    try {
                        if (!player.isAlive() || player.containerMenu != player.inventoryMenu
                                || !session.available.getAsBoolean()) {
                            dismiss(player, session);
                        } else if (session.view != null) refresh(player, session);
                    } catch (RuntimeException | LinkageError error) {
                        LOGGER.warn("Phone page could not be refreshed for {}", player.getUUID(), error);
                        dismiss(player, session);
                    }
                }
            }
        });
    }

    public static boolean isSupported(ServerPlayer player) {
        return online(player) && ServerPlayNetworking.canSend(player, PhonePackets.Open.TYPE)
                && ServerPlayNetworking.canSend(player, PhonePackets.Update.TYPE);
    }

    public static boolean supportsGrid(ServerPlayer player) {
        return isSupported(player) && ServerPlayNetworking.canSend(player, PhonePackets.GridCapability.TYPE);
    }

    public static boolean supportsComponents(ServerPlayer player) {
        return isSupported(player) && ServerPlayNetworking.canSend(player, PhonePackets.ComponentCapability.TYPE);
    }

    /** Identifies the currently displayed page for an asynchronous result, or null after it closes. */
    public static String currentSessionId(ServerPlayer player) {
        var session = SESSIONS.get(player);
        return session != null && online(player) && player.isAlive() && player.containerMenu == player.inventoryMenu
                && session.available.getAsBoolean()
                ? session.id : null;
    }

    /** Check before opening a delayed result so it cannot replace a page opened in the meantime. */
    public static boolean isCurrentSession(ServerPlayer player, String id) {
        return id != null && id.equals(currentSessionId(player));
    }

    /** Capture inside an action before starting asynchronous work. Later actions invalidate it. */
    public static String currentOperationId(ServerPlayer player) {
        var session = SESSIONS.get(player);
        return session != null && session.id.equals(currentSessionId(player)) ? session.operationToken() : null;
    }

    /** Check on the server thread before showing the result of an asynchronous action. */
    public static boolean isCurrentOperation(ServerPlayer player, String id) {
        return id != null && id.equals(currentOperationId(player));
    }

    public static boolean open(ServerPlayer player, PhonePage page, Map<String, Runnable> actions,
                               BooleanSupplier available) {
        Objects.requireNonNull(page);
        return open(player, () -> page, actions, Map.of(), available, false, 0);
    }

    /** The supplier runs on the server thread and must not perform blocking I/O. */
    public static boolean openDynamic(ServerPlayer player, Supplier<PhonePage> view,
                                      Map<String, Runnable> actions, BooleanSupplier available) {
        return open(player, view, actions, Map.of(), available, true, 0);
    }

    /** Form actions receive only bounded fields declared by the current server-authored page. */
    public static boolean openForm(ServerPlayer player, Supplier<PhonePage> view,
                                   Map<String, Consumer<Map<String, String>>> actions, BooleanSupplier available) {
        return open(player, view, Map.of(), actions, available, true, 0);
    }

    static boolean openRequested(ServerPlayer player, Supplier<PhonePage> view, Map<String, Runnable> actions,
                                 Map<String, Consumer<Map<String, String>>> formActions,
                                 BooleanSupplier available, long request) {
        return open(player, view, actions, formActions, available, true, request);
    }

    private static boolean open(ServerPlayer player, Supplier<PhonePage> view, Map<String, Runnable> actions,
                                Map<String, Consumer<Map<String, String>>> formActions,
                                BooleanSupplier available, boolean dynamic, long request) {
        Objects.requireNonNull(view);
        Objects.requireNonNull(actions);
        Objects.requireNonNull(formActions);
        Objects.requireNonNull(available);
        if (!isSupported(player) || !available.getAsBoolean()) return false;
        PhonePage page = Objects.requireNonNull(view.get());
        if (page.elements().stream().anyMatch(element -> element.kind() == PhonePage.Kind.GRID_CELL)
                && !supportsGrid(player)) return false;
        if (actions.size() + formActions.size() > PhonePage.MAX_ELEMENTS) {
            throw new IllegalArgumentException("too many actions");
        }
        for (var entry : actions.entrySet()) {
            boolean buttonExists = page.elements().stream().anyMatch(element ->
                    element.hasAction() && element.id().equals(entry.getKey()));
            if (!validActionId(entry.getKey()) || (!dynamic && !buttonExists) || entry.getValue() == null) {
                throw new IllegalArgumentException("unknown action " + entry.getKey());
            }
        }
        for (var entry : formActions.entrySet()) {
            boolean buttonExists = page.elements().stream().anyMatch(element ->
                    element.hasAction() && element.id().equals(entry.getKey()));
            if (!validActionId(entry.getKey()) || (!dynamic && !buttonExists)
                    || entry.getValue() == null || actions.containsKey(entry.getKey())) {
                throw new IllegalArgumentException("unknown or duplicate action " + entry.getKey());
            }
        }
        String json = page.toJson();
        var session = new PhoneSession(1, actions, formActions, available, dynamic ? view : null, json);
        NATIVE_RETURNS.remove(player);
        boolean nativeMenu = player.containerMenu != player.inventoryMenu;
        var previous = nativeMenu ? null : SESSIONS.get(player);
        if (nativeMenu) player.closeContainer();
        SESSIONS.put(player, session);
        if (ServerPlayNetworking.canSend(player, PhonePackets.OpenV2.TYPE)) {
            ServerPlayNetworking.send(player, new PhonePackets.OpenV2(session.id, session.revision, json, request,
                    previous == null ? "" : previous.id));
        } else {
            ServerPlayNetworking.send(player, new PhonePackets.Open(session.id, session.revision, json, request));
        }
        return true;
    }

    private static boolean validActionId(String id) {
        return id != null && id.matches("[a-z0-9_.-]{1,64}");
    }

    /**
     * Runs an action from the current phone page and remembers a native container it opens.
     * When that exact container closes, reopen runs only while the original page and the
     * supplied permission check are still valid. Opening a different screen cancels return.
     * A false result means the originating phone session is no longer valid; openNative
     * has not run. This method and both callbacks run on the server thread.
     */
    public static boolean openNativeWithReturn(ServerPlayer player, Runnable openNative, Runnable reopen,
                                               BooleanSupplier available) {
        Objects.requireNonNull(openNative);
        Objects.requireNonNull(reopen);
        Objects.requireNonNull(available);
        var source = SESSIONS.get(player);
        if (source == null || !source.id.equals(currentSessionId(player)) || !available.getAsBoolean()) return false;
        NATIVE_RETURNS.remove(player);
        openNative.run();
        if (SESSIONS.get(player) == source && player.containerMenu != player.inventoryMenu) {
            NATIVE_RETURNS.put(player, new NativeReturn(source, player.containerMenu, reopen, available,
                    System.nanoTime() + java.util.concurrent.TimeUnit.MINUTES.toNanos(5)));
        }
        return true;
    }

    private static void tickNativeReturns(net.minecraft.server.MinecraftServer server) {
        for (var player : new ArrayList<>(NATIVE_RETURNS.keySet())) {
            if (player.getServer() != server) continue;
            var pending = NATIVE_RETURNS.get(player);
            if (pending == null) continue;
            try {
                var current = SESSIONS.get(player);
                boolean eligible = online(player) && player.isAlive() && pending.source.available.getAsBoolean()
                        && pending.available.getAsBoolean();
                var decision = NativeReturnPolicy.decide(eligible, System.nanoTime() >= pending.expiresAtNanos,
                        current != null && current != pending.source, player.containerMenu == pending.container,
                        player.containerMenu == player.inventoryMenu);
                if (decision == NativeReturnPolicy.Decision.WAIT) continue;
                if (!NATIVE_RETURNS.remove(player, pending)) continue;
                if (decision == NativeReturnPolicy.Decision.RETURN) pending.reopen.run();
            } catch (RuntimeException | LinkageError error) {
                NATIVE_RETURNS.remove(player, pending);
                LOGGER.warn("Native phone return failed for {}", player.getUUID(), error);
            }
        }
    }

    public static void dismiss(ServerPlayer player) {
        NATIVE_RETURNS.remove(player);
        var session = SESSIONS.get(player);
        if (session != null) dismiss(player, session);
    }

    private static void dismiss(ServerPlayer player, PhoneSession session) {
        if (!SESSIONS.remove(player, session)) return;
        if (ServerPlayNetworking.canSend(player, PhonePackets.Dismiss.TYPE)) {
            ServerPlayNetworking.send(player, new PhonePackets.Dismiss(session.id));
        }
    }

    private static boolean refresh(ServerPlayer player, PhoneSession session) {
        PhonePage page = session.view.get();
        if (page.elements().stream().anyMatch(element -> element.kind() == PhonePage.Kind.GRID_CELL)
                && !supportsGrid(player)) {
            dismiss(player, session);
            return true;
        }
        String json = page.toJson();
        if (json.equals(session.json) || SESSIONS.get(player) != session) return false;
        session.json = json;
        session.revision++;
        ServerPlayNetworking.send(player, new PhonePackets.Update(session.id, session.revision, json));
        return true;
    }

    /** Optional reflection bridge for mods that cannot compile against the addon. */
    public static boolean openSimple(ServerPlayer player, String title, Map<String, String> values,
                                     Map<String, Runnable> callbacks, BooleanSupplier available) {
        var elements = new ArrayList<PhonePage.Element>();
        var actions = new LinkedHashMap<String, Runnable>();
        PhonePage page;
        try {
            int index = 0;
            for (var entry : values.entrySet()) {
                elements.add(PhonePage.Element.value("value_" + index++, entry.getKey(), entry.getValue(), ""));
            }
            index = 0;
            for (var entry : callbacks.entrySet()) {
                String id = "action_" + index++;
                elements.add(PhonePage.Element.button(id, entry.getKey(), ""));
                actions.put(id, entry.getValue());
            }
            page = new PhonePage(title, PhonePage.Orientation.PORTRAIT, elements, PhoneConfig.theme());
            page.toJson();
        } catch (IllegalArgumentException | NullPointerException error) {
            // An older presentation can still show values that do not fit this protocol.
            return false;
        }
        return open(player, page, actions, available);
    }

    /** Reflection-friendly cards retain stable IDs, icons, descriptions and independent callbacks. */
    public static boolean openCards(ServerPlayer player, String title, List<Map<String, String>> cards,
                                    Map<String, Runnable> actions, BooleanSupplier available) {
        if (!isSupported(player)) return false;
        PhonePage page;
        try {
            page = PhoneCards.page(title, cards, actions.keySet(), PhoneConfig.theme());
            page.toJson();
        } catch (IllegalArgumentException | NullPointerException error) {
            return false;
        }
        return open(player, page, actions, available);
    }

    /** Optional bridge for a simple server-validated form; field keys are stable component IDs. */
    public static boolean openFormSimple(ServerPlayer player, String title, Map<String, String> values,
                                         Map<String, String> fields,
                                         Map<String, Consumer<Map<String, String>>> callbacks,
                                         BooleanSupplier available) {
        if (!isSupported(player)) return false;
        var elements = new ArrayList<PhonePage.Element>();
        var actions = new LinkedHashMap<String, Consumer<Map<String, String>>>();
        PhonePage page;
        try {
            int index = 0;
            for (var entry : values.entrySet()) {
                elements.add(PhonePage.Element.value("value_" + index++, entry.getKey(), entry.getValue(), ""));
            }
            for (var entry : fields.entrySet()) {
                elements.add(PhonePage.Element.input(entry.getKey(), entry.getValue(), ""));
            }
            index = 0;
            for (var entry : callbacks.entrySet()) {
                String id = "action_" + index++;
                elements.add(PhonePage.Element.button(id, entry.getKey(), ""));
                actions.put(id, Objects.requireNonNull(entry.getValue()));
            }
            page = new PhonePage(title, PhonePage.Orientation.PORTRAIT, elements, PhoneConfig.theme());
            page.toJson();
        } catch (IllegalArgumentException | NullPointerException error) {
            return false;
        }
        return openForm(player, () -> page, actions, available);
    }

    /** Cells are informational. Each cell map has label, value and an optional icon. */
    public static boolean openGridSimple(ServerPlayer player, String title, int columns, Map<String, String> values,
                                         List<Map<String, String>> cells, Map<String, Runnable> callbacks,
                                         BooleanSupplier available) {
        if (!supportsGrid(player)) return false;
        var elements = new ArrayList<PhonePage.Element>();
        var actions = new LinkedHashMap<String, Runnable>();
        PhonePage page;
        try {
            if (columns < 1 || columns > 5 || cells.isEmpty() || cells.size() > 25) return false;
            int index = 0;
            for (var entry : values.entrySet()) {
                elements.add(PhonePage.Element.value("value_" + index++, entry.getKey(), entry.getValue(), ""));
            }
            index = 0;
            for (var cell : cells) {
                elements.add(PhonePage.Element.gridCell("cell_" + index++, Objects.requireNonNull(cell.get("label")),
                        cell.getOrDefault("value", ""), cell.getOrDefault("icon", "")));
            }
            index = 0;
            for (var entry : callbacks.entrySet()) {
                String id = "action_" + index++;
                elements.add(PhonePage.Element.button(id, entry.getKey(), ""));
                actions.put(id, Objects.requireNonNull(entry.getValue()));
            }
            page = new PhonePage(title, PhonePage.Orientation.PORTRAIT, elements, PhoneConfig.theme(), columns);
            page.toJson();
        } catch (IllegalArgumentException | NullPointerException error) {
            return false;
        }
        return open(player, page, actions, available);
    }

    private static boolean online(ServerPlayer player) {
        return player != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayer(player.getUUID()) == player;
    }
}
