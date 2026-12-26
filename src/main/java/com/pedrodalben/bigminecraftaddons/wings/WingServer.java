package com.pedrodalben.bigminecraftaddons.wings;

import com.cobblemon.mod.common.battles.BattleRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

public final class WingServer implements ModInitializer {
    private static final AttachmentType<String> CHOICE = AttachmentRegistry.create(
        ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "wing"),
        builder -> builder.persistent(Codec.STRING).copyOnDeath());
    private static final GameRules.Key<GameRules.BooleanValue> ENABLED = GameRuleRegistry.register(
        "bigWingFlight", GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(false));
    private static final Map<UUID, Session> ONLINE = new HashMap<>();
    private static FlightZones zones;

    private static final class Session {
        int selected = -1;
        int blockedUntil;
        int nextRequest;
        long revision;
        boolean flight;
        boolean gliding;
    }

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(WingFrame.TYPE, WingFrame.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> zones = new FlightZones());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ONLINE.clear();
            zones = null;
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            zones = new FlightZones();
            server.getPlayerList().getPlayers().forEach(WingServer::restore);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> restore(handler.player));
        // Fabric copies persistent attachments in the default AFTER_RESPAWN phase.
        // Restore only afterwards, regardless of mod initialization order.
        var afterCopy = ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "after_wing_copy");
        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, afterCopy);
        ServerPlayerEvents.AFTER_RESPAWN.register(afterCopy, (old, player, alive) -> restore(player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            interrupt(handler.player);
            ONLINE.remove(handler.player.getUUID());
        });
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayer p) show(p, viewer);
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayer p && p != viewer && supports(viewer))
                ServerPlayNetworking.send(viewer, new WingFrame(p.getUUID(), -1, false, 0, false, 0));
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (source.getEntity() instanceof LivingEntity attacker) {
                if (entity instanceof ServerPlayer p) interrupt(p);
                if (attacker instanceof ServerPlayer p) interrupt(p);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) interrupt(p);
            if (source.getEntity() instanceof ServerPlayer p) interrupt(p);
        });
        EntityElytraEvents.CUSTOM.register((entity, tick) -> {
            if (!(entity instanceof ServerPlayer p)) return false;
            Session s = ONLINE.get(p.getUUID());
            if (s == null || s.selected < 0 || !s.flight || flightStatus(p, s) != 0) return false;
            s.gliding = true;
            if (tick && (p.getFallFlyingTicks() + 1) % 10 == 0) p.gameEvent(GameEvent.ELYTRA_GLIDE);
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var p : server.getPlayerList().getPlayers()) {
                Session s = ONLINE.get(p.getUUID());
                if (s == null || s.selected < 0) continue;
                if (s.gliding && !p.isFallFlying()) s.gliding = false;
                boolean allowed = flightStatus(p, s) == 0;
                if (!allowed) stop(p, s);
                if (s.flight != allowed) {
                    s.flight = allowed;
                    show(p, p);
                }
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
            dispatcher.register(Commands.literal("asas")
                .executes(ctx -> request(ctx.getSource().getPlayerOrException(), null))
                .then(Commands.literal("desativar")
                    .executes(ctx -> request(ctx.getSource().getPlayerOrException(), "")))
                .then(Commands.literal("equipar").then(Commands.argument("id", StringArgumentType.word())
                    .executes(ctx -> request(ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "id")))))));
    }

    private static boolean supports(ServerPlayer player) {
        return player.connection != null && ServerPlayNetworking.canSend(player, WingFrame.TYPE);
    }

    private static void restore(ServerPlayer p) {
        interrupt(p);
        var s = new Session();
        ONLINE.put(p.getUUID(), s);
        s.blockedUntil = p.server.getTickCount() + 100;
        int saved = Wings.index(p.getAttached(CHOICE));
        if (saved == 0) p.removeAttached(CHOICE);
        broadcast(p);
        if (saved > 0 && supports(p)) query(p, s, rights -> {
            s.selected = Wings.display(saved, rights.mask());
            broadcast(p);
        });
        if (supports(p)) for (var other : p.serverLevel().players())
            if (other != p && PlayerLookup.tracking(other).contains(p)) show(other, p);
    }

    public static void interrupt(ServerPlayer p) {
        Session s = ONLINE.get(p.getUUID());
        if (s == null) return;
        s.blockedUntil = p.server.getTickCount() + 100;
        stop(p, s);
    }

    private static void stop(ServerPlayer p, Session s) {
        if (s.gliding && p.isFallFlying()) p.stopFallFlying();
        s.gliding = false;
    }

    /** Server-only candidate for a separate Essentials receipt and region check.
     * Never authorizes flight, a purchase or a benefit on its own. */
    public static String benefitCandidateV1(ServerPlayer p) {
        if (!p.server.isSameThread() || p.server.getPlayerList().getPlayer(p.getUUID()) != p) return "";
        Session s = ONLINE.get(p.getUUID());
        if (s == null || s.selected <= 0 || s.selected >= Wings.ALL.size()) return "";
        String id = Wings.ALL.get(s.selected).id();
        boolean swimming = id.equals("wing_07") && p.isSwimming() && p.isInWater();
        return status(p, s, swimming) == 0 ? id : "";
    }

    // The selection becomes active only after a verified permanent receipt.
    private static int flightStatus(ServerPlayer p, Session s) {
        return status(p, s, false);
    }

    private static int status(ServerPlayer p, Session s, boolean swimming) {
        if (!p.server.getGameRules().getBoolean(ENABLED)) return 1;
        if (s.selected <= 0) return 2;
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return 3;
        if (p.server.getTickCount() < s.blockedUntil || !p.isAlive() || p.isSleeping() || p.isPassenger()
                || p.isChangingDimension() || p.level().dimension() != Level.OVERWORLD
                || p.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || p.getAbilities().flying
                || p.containerMenu != p.inventoryMenu || !p.containerMenu.getCarried().isEmpty()
                || (!swimming && p.isInWaterOrBubble()) || p.isInLava() || !supports(p)
                || BattleRegistry.getBattleByParticipatingPlayer(p) != null || zones == null || !zones.allows(p))
            return 4;
        return 0;
    }

    private static void query(ServerPlayer p, Session s, Consumer<GemRights> apply) {
        UUID id = p.getUUID();
        long revision = ++s.revision;
        var server = p.server;
        GemRights.read(id).thenAccept(rights -> server.execute(() -> {
            // Reject stale results after a newer request, reload, respawn, disconnect or UUID reuse.
            if (s.revision != revision || ONLINE.get(id) != s || server.getPlayerList().getPlayer(id) != p
                    || !p.isAlive() || !supports(p)) return;
            apply.accept(rights);
        }));
    }

    private static int request(ServerPlayer p, String action) {
        Session s = ONLINE.get(p.getUUID());
        if (s == null || !supports(p)) {
            p.sendSystemMessage(Component.literal("Atualize o Big Minecraft Addons para usar /asas."));
            return 0;
        }
        if (!p.isAlive() || p.isChangingDimension() || p.server.getTickCount() < s.nextRequest) return 0;
        s.nextRequest = p.server.getTickCount() + 3;
        // Disabling is immediate even when the shop is slow or unavailable.
        if ("".equals(action)) {
            p.removeAttached(CHOICE);
            s.selected = -1;
            s.flight = false;
            stop(p, s);
            broadcast(p);
        }
        var world = p.serverLevel();
        query(p, s, rights -> {
            if (!p.isChangingDimension() && p.serverLevel() == world) applyRequest(p, s, action, rights);
        });
        return 1;
    }

    private static void applyRequest(ServerPlayer p, Session s, String action, GemRights rights) {
        int old = s.selected;
        int saved = Wings.index(p.getAttached(CHOICE));
        s.selected = Wings.display(saved, rights.mask());
        if (action != null && !action.isEmpty()) {
            int desired = Wings.index(action);
            if (!Wings.owned(rights.mask(), desired)) {
                p.sendSystemMessage(Component.literal("Esta asa não está na sua coleção."));
            } else if (!p.onGround() || p.isPassenger() || p.containerMenu != p.inventoryMenu
                    || !p.containerMenu.getCarried().isEmpty() || p.isFallFlying()) {
                p.sendSystemMessage(Component.literal("Pouse e feche o inventário para trocar de asa."));
            } else {
                p.setAttached(CHOICE, action);
                s.selected = desired;
            }
        }
        int status = flightStatus(p, s);
        s.flight = s.selected >= 0 && status == 0;
        if (s.selected != old) {
            if (s.selected < 0) stop(p, s);
            broadcast(p);
        }
        if (rights.mask() == 0 && action == null) {
            p.sendSystemMessage(Component.literal(rights.available()
                ? "Sua coleção está vazia. Use /gemas asas para comprar por 50 gemas."
                : "Sua coleção está vazia ou indisponível."));
        }
        ServerPlayNetworking.send(p, new WingFrame(p.getUUID(), s.selected, s.flight, rights.mask(),
                rights.available(), status | (rights.mask() == 0 ? WingFrame.COLLECTION : 0)));
    }

    private static void broadcast(ServerPlayer p) {
        show(p, p);
        for (var viewer : PlayerLookup.tracking(p)) show(p, viewer);
    }

    private static void show(ServerPlayer p, ServerPlayer viewer) {
        Session s = ONLINE.get(p.getUUID());
        if (s != null && supports(viewer))
            ServerPlayNetworking.send(viewer, new WingFrame(p.getUUID(), s.selected, p == viewer && s.flight,
                    0, false, 0));
    }
}
