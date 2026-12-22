package com.pedrodalben.bigminecraftaddons.dialogue;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.PortoNpcLocations;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A conversation and its continuation belong to one player and one verified NPC. */
public final class DialogueSessions {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, List<String>> CAPTURES = new HashMap<>();
    private static final Map<UUID, ChoiceSession> CHOICES = new HashMap<>();

    private record Session(UUID token, String npc, UUID entity, Vec3 position,
                           net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
                           Runnable continuation, Runnable busy, Runnable cancelled, long expires) {}
    private record ChoiceSession(Session location, List<Runnable> actions) {}

    private DialogueSessions() {}

    public record Open(UUID token, double x, double y, double z, String speaker, String text)
            implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "dialogue/open_v1"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUUID(value.token());
            buf.writeDouble(value.x());
            buf.writeDouble(value.y());
            buf.writeDouble(value.z());
            buf.writeUtf(value.speaker(), 100);
            buf.writeUtf(value.text(), 10000);
        }, buf -> new Open(buf.readUUID(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readUtf(100), buf.readUtf(10000)));
        @Override public Type<Open> type() { return TYPE; }
    }

    /** Non-interactive mission completion balloon; older clients receive an action-bar fallback. */
    public record Completion(String text) implements CustomPacketPayload {
        public static final Type<Completion> TYPE = new Type<>(BigMinecraftAddons.id("dialogue/completion_v1"));
        public static final StreamCodec<FriendlyByteBuf, Completion> CODEC = StreamCodec.of(
                (buf, value) -> buf.writeUtf(value.text(), 1000), buf -> new Completion(buf.readUtf(1000)));
        @Override public Type<Completion> type() { return TYPE; }
    }

    public record Finish(UUID token, boolean completed) implements CustomPacketPayload {
        public static final Type<Finish> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "dialogue/finish_v1"));
        public static final StreamCodec<FriendlyByteBuf, Finish> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUUID(value.token());
            buf.writeBoolean(value.completed());
        }, buf -> new Finish(buf.readUUID(), buf.readBoolean()));
        @Override public Type<Finish> type() { return TYPE; }
    }

    public record Busy(UUID token) implements CustomPacketPayload {
        public static final Type<Busy> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "dialogue/busy_v1"));
        public static final StreamCodec<FriendlyByteBuf, Busy> CODEC = StreamCodec.of(
                (buf, value) -> buf.writeUUID(value.token()), buf -> new Busy(buf.readUUID()));
        @Override public Type<Busy> type() { return TYPE; }
    }

    public record Options(UUID token, double x, double y, double z, String speaker, List<String> labels)
            implements CustomPacketPayload {
        public static final Type<Options> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "dialogue/options_v1"));
        public static final StreamCodec<FriendlyByteBuf, Options> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUUID(value.token());
            buf.writeDouble(value.x());
            buf.writeDouble(value.y());
            buf.writeDouble(value.z());
            buf.writeUtf(value.speaker(), 100);
            buf.writeVarInt(value.labels().size());
            for (String label : value.labels()) buf.writeUtf(label, 80);
        }, buf -> {
            var token = buf.readUUID();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            String speaker = buf.readUtf(100);
            int count = buf.readVarInt();
            if (count < 1 || count > 100) throw new IllegalArgumentException("Quantidade de opções inválida");
            var labels = new ArrayList<String>(count);
            for (int i = 0; i < count; i++) labels.add(buf.readUtf(80));
            return new Options(token, x, y, z, speaker, List.copyOf(labels));
        });
        @Override public Type<Options> type() { return TYPE; }
    }

    public record Choose(UUID token, int index) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "dialogue/choose_v1"));
        public static final StreamCodec<FriendlyByteBuf, Choose> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUUID(value.token());
            buf.writeVarInt(value.index());
        }, buf -> new Choose(buf.readUUID(), buf.readVarInt()));
        @Override public Type<Choose> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.playS2C().register(Completion.TYPE, Completion.CODEC);
        PayloadTypeRegistry.playS2C().register(Options.TYPE, Options.CODEC);
        PayloadTypeRegistry.playC2S().register(Choose.TYPE, Choose.CODEC);
        PayloadTypeRegistry.playC2S().register(Finish.TYPE, Finish.CODEC);
        PayloadTypeRegistry.playC2S().register(Busy.TYPE, Busy.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Finish.TYPE, (packet, context) -> {
            var player = context.player();
            var session = SESSIONS.get(player.getUUID());
            if (session == null || !session.token().equals(packet.token())) return;
            SESSIONS.remove(player.getUUID());
            if (packet.completed() && valid(player, session)) session.continuation().run();
            else session.cancelled().run();
        });
        ServerPlayNetworking.registerGlobalReceiver(Busy.TYPE, (packet, context) -> {
            var session = SESSIONS.get(context.player().getUUID());
            if (session == null || !session.token().equals(packet.token())) return;
            SESSIONS.remove(context.player().getUUID());
            session.busy().run();
        });
        ServerPlayNetworking.registerGlobalReceiver(Choose.TYPE, (packet, context) -> {
            var player = context.player();
            var choice = CHOICES.get(player.getUUID());
            if (choice == null || !choice.location().token().equals(packet.token())) return;
            CHOICES.remove(player.getUUID());
            int index = packet.index();
            if (index >= 0 && index < choice.actions().size() && valid(player, choice.location()))
                choice.actions().get(index).run();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            SESSIONS.remove(handler.player.getUUID());
            CAPTURES.remove(handler.player.getUUID());
            CHOICES.remove(handler.player.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SESSIONS.clear();
            CAPTURES.clear();
            CHOICES.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            SESSIONS.entrySet().removeIf(entry -> {
                var player = server.getPlayerList().getPlayer(entry.getKey());
                return player == null || !valid(player, entry.getValue());
            });
            CHOICES.entrySet().removeIf(entry -> {
                var player = server.getPlayerList().getPlayer(entry.getKey());
                return player == null || !valid(player, entry.getValue().location());
            });
        });
    }

    private static boolean valid(ServerPlayer player, Session session) {
        if (!player.isAlive() || player.isSpectator() || !player.level().dimension().equals(session.dimension())
                || System.nanoTime() >= session.expires()
                || player.distanceToSqr(session.position()) > 36) return false;
        if (session.npc() == null && session.entity() == null) return true;
        if (session.entity() == null) return PortoNpcLocations.nearby(player, session.npc(), 36, false);
        var entity = player.serverLevel().getEntity(session.entity());
        return entity != null && !entity.isRemoved() && player.distanceToSqr(entity) <= 36;
    }

    public static boolean active(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID()) || CHOICES.containsKey(player.getUUID());
    }

    /** Collect all mission responses from the same validated click into one conversation. */
    public static boolean begin(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, Open.TYPE)) return false;
        SESSIONS.remove(player.getUUID());
        CHOICES.remove(player.getUUID());
        CAPTURES.put(player.getUUID(), new ArrayList<>());
        return true;
    }

    public static boolean append(ServerPlayer player, String text) {
        var messages = CAPTURES.get(player.getUUID());
        if (messages == null) return false;
        if (!text.isBlank()) messages.add(text);
        return true;
    }

    public static void present(ServerPlayer player, String npc, String speaker, String extra, Runnable continuation) {
        var messages = CAPTURES.remove(player.getUUID());
        if (messages == null) {
            continuation.run();
            return;
        }
        String text = DialogueContent.combine(messages, extra);
        if (text.isBlank()) {
            continuation.run();
            return;
        }
        if (!open(player, npc, speaker, text, continuation)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(text));
            continuation.run();
        }
    }

    /** Returns false when the player uses a client without conversation support. */
    public static boolean open(ServerPlayer player, String npc, String speaker, String text, Runnable continuation) {
        if (!ServerPlayNetworking.canSend(player, Open.TYPE)) return false;
        var location = PortoNpcLocations.position(player, npc);
        if (location == null || speaker.isBlank() || speaker.length() > 100 || text.isBlank() || text.length() > 10000) return false;
        var token = UUID.randomUUID();
        var session = new Session(token, npc, null, location, player.level().dimension(), continuation,
                () -> {}, () -> {}, System.nanoTime() + 120_000_000_000L);
        CHOICES.remove(player.getUUID());
        SESSIONS.put(player.getUUID(), session);
        String name = PortoNpcLocations.name(npc, speaker);
        if (name.length() > 100) name = speaker;
        ServerPlayNetworking.send(player, new Open(token, location.x, location.y, location.z, name, text));
        return true;
    }
    public static boolean choose(ServerPlayer player, String npc, String speaker, Map<String, Runnable> options) {
        if (!ServerPlayNetworking.canSend(player, Options.TYPE) || options.isEmpty() || options.size() > 100) return false;
        var pos = PortoNpcLocations.position(player, npc);
        if (pos == null || options.keySet().stream().anyMatch(label -> label.isBlank() || label.length() > 80)) return false;
        var token = UUID.randomUUID();
        var session = new Session(token, npc, null, pos, player.level().dimension(), () -> {}, () -> {},
                () -> {}, System.nanoTime() + 120_000_000_000L);
        String name = PortoNpcLocations.name(npc, speaker);
        if (name.isBlank() || name.length() > 100) name = speaker;
        SESSIONS.remove(player.getUUID());
        CHOICES.put(player.getUUID(), new ChoiceSession(session, List.copyOf(options.values())));
        ServerPlayNetworking.send(player, new Options(token, pos.x, pos.y, pos.z, name, List.copyOf(options.keySet())));
        return true;
    }

    /** Uses the physical trainer as the anchor for an encounter or post-battle line. */
    public static boolean openEntity(ServerPlayer player, net.minecraft.world.entity.Entity entity,
                                     String speaker, String text) {
        return openEntity(player, entity, speaker, text, () -> {});
    }

    public static boolean openEntity(ServerPlayer player, net.minecraft.world.entity.Entity entity,
                                     String speaker, String text, Runnable busy) {
        return openEntity(player, entity, speaker, text, () -> {}, busy, () -> {});
    }

    public static boolean openEntity(ServerPlayer player, net.minecraft.world.entity.Entity entity,
                                     String speaker, String text, Runnable completed, Runnable busy, Runnable cancelled) {
        if (!ServerPlayNetworking.canSend(player, Open.TYPE) || entity == null || entity.isRemoved()
                || entity.level() != player.level() || player.distanceToSqr(entity) > 36
                || speaker.isBlank() || speaker.length() > 100 || text.isBlank() || text.length() > 10000) return false;
        var token = UUID.randomUUID();
        var pos = entity.position();
        CHOICES.remove(player.getUUID());
        SESSIONS.put(player.getUUID(), new Session(token, "", entity.getUUID(), pos, player.level().dimension(), completed, busy, cancelled,
                System.nanoTime() + 120_000_000_000L));
        ServerPlayNetworking.send(player, new Open(token, pos.x, pos.y, pos.z, speaker, text));
        return true;
    }

    /** Shows a saved account when the original trainer is no longer present. */
    public static boolean openNarration(ServerPlayer player, String speaker, String text,
                                        Runnable completed, Runnable busy, Runnable cancelled) {
        if (!ServerPlayNetworking.canSend(player, Open.TYPE) || speaker.isBlank() || speaker.length() > 100
                || text.isBlank() || text.length() > 10000) return false;
        var token = UUID.randomUUID();
        var pos = player.position();
        CHOICES.remove(player.getUUID());
        SESSIONS.put(player.getUUID(), new Session(token, null, null, pos, player.level().dimension(),
                completed, busy, cancelled, System.nanoTime() + 120_000_000_000L));
        ServerPlayNetworking.send(player, new Open(token, pos.x, pos.y, pos.z, speaker, text));
        return true;
    }

}
