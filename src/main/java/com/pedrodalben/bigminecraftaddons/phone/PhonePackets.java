package com.pedrodalben.bigminecraftaddons.phone;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Versioned packets only contain display data and action identifiers. */
public final class PhonePackets {
    private PhonePackets() {}

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenV2.TYPE, OpenV2.CODEC);
        PayloadTypeRegistry.playS2C().register(Dismiss.TYPE, Dismiss.CODEC);
        PayloadTypeRegistry.playS2C().register(Update.TYPE, Update.CODEC);
        PayloadTypeRegistry.playS2C().register(Unavailable.TYPE, Unavailable.CODEC);
        PayloadTypeRegistry.playS2C().register(Legacy.TYPE, Legacy.CODEC);
        PayloadTypeRegistry.playS2C().register(LegacyV2.TYPE, LegacyV2.CODEC);
        PayloadTypeRegistry.playS2C().register(Journey.TYPE, Journey.CODEC);
        PayloadTypeRegistry.playS2C().register(GridCapability.TYPE, GridCapability.CODEC);
        PayloadTypeRegistry.playS2C().register(ComponentCapability.TYPE, ComponentCapability.CODEC);
        PayloadTypeRegistry.playC2S().register(Activate.TYPE, Activate.CODEC);
        PayloadTypeRegistry.playC2S().register(Close.TYPE, Close.CODEC);
        PayloadTypeRegistry.playC2S().register(Home.TYPE, Home.CODEC);
    }

    public record Open(String session, int revision, String json, long request) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(BigMinecraftAddons.id("phone/open_v1"));
        static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeUtf(packet.session, 36);
            buf.writeVarInt(packet.revision);
            buf.writeUtf(packet.json, PhonePage.MAX_JSON_LENGTH);
            buf.writeVarLong(packet.request);
        }, buf -> new Open(buf.readUtf(36), buf.readVarInt(), buf.readUtf(PhonePage.MAX_JSON_LENGTH), buf.readVarLong()));
        @Override public Type<Open> type() { return TYPE; }
    }

    /** Adds the originating page so a delayed navigation cannot replace another screen. */
    public record OpenV2(String session, int revision, String json, long request, String origin) implements CustomPacketPayload {
        public static final Type<OpenV2> TYPE = new Type<>(BigMinecraftAddons.id("phone/open_v2"));
        static final StreamCodec<FriendlyByteBuf, OpenV2> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeUtf(packet.session, 36);
            buf.writeVarInt(packet.revision);
            buf.writeUtf(packet.json, PhonePage.MAX_JSON_LENGTH);
            buf.writeVarLong(packet.request);
            buf.writeUtf(packet.origin, 36);
        }, buf -> new OpenV2(buf.readUtf(36), buf.readVarInt(), buf.readUtf(PhonePage.MAX_JSON_LENGTH),
                buf.readVarLong(), buf.readUtf(36)));
        @Override public Type<OpenV2> type() { return TYPE; }
    }

    public record Activate(String session, int revision, int sequence, String action, String inputs) implements CustomPacketPayload {
        public static final Type<Activate> TYPE = new Type<>(BigMinecraftAddons.id("phone/action_v1"));
        static final StreamCodec<FriendlyByteBuf, Activate> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeUtf(packet.session, 36);
            buf.writeVarInt(packet.revision);
            buf.writeVarInt(packet.sequence);
            buf.writeUtf(packet.action, 64);
            buf.writeUtf(packet.inputs, PhoneInputs.MAX_JSON_LENGTH);
        }, buf -> new Activate(buf.readUtf(36), buf.readVarInt(), buf.readVarInt(), buf.readUtf(64),
                buf.readUtf(PhoneInputs.MAX_JSON_LENGTH)));
        @Override public Type<Activate> type() { return TYPE; }
    }

    public record Close(String session) implements CustomPacketPayload {
        public static final Type<Close> TYPE = new Type<>(BigMinecraftAddons.id("phone/close_v1"));
        static final StreamCodec<FriendlyByteBuf, Close> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeUtf(packet.session, 36), buf -> new Close(buf.readUtf(36)));
        @Override public Type<Close> type() { return TYPE; }
    }

    public record Dismiss(String session) implements CustomPacketPayload {
        public static final Type<Dismiss> TYPE = new Type<>(BigMinecraftAddons.id("phone/dismiss_v1"));
        static final StreamCodec<FriendlyByteBuf, Dismiss> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeUtf(packet.session, 36), buf -> new Dismiss(buf.readUtf(36)));
        @Override public Type<Dismiss> type() { return TYPE; }
    }

    public record Update(String session, int revision, String json) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(BigMinecraftAddons.id("phone/update_v1"));
        static final StreamCodec<FriendlyByteBuf, Update> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeUtf(packet.session, 36);
            buf.writeVarInt(packet.revision);
            buf.writeUtf(packet.json, PhonePage.MAX_JSON_LENGTH);
        }, buf -> new Update(buf.readUtf(36), buf.readVarInt(), buf.readUtf(PhonePage.MAX_JSON_LENGTH)));
        @Override public Type<Update> type() { return TYPE; }
    }

    public record Home(long request) implements CustomPacketPayload {
        public static final Type<Home> TYPE = new Type<>(BigMinecraftAddons.id("phone/home_v1"));
        static final StreamCodec<FriendlyByteBuf, Home> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeVarLong(packet.request), buf -> new Home(buf.readVarLong()));
        @Override public Type<Home> type() { return TYPE; }
    }

    public record Unavailable(long request) implements CustomPacketPayload {
        public static final Type<Unavailable> TYPE = new Type<>(BigMinecraftAddons.id("phone/unavailable_v1"));
        static final StreamCodec<FriendlyByteBuf, Unavailable> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeVarLong(packet.request), buf -> new Unavailable(buf.readVarLong()));
        @Override public Type<Unavailable> type() { return TYPE; }
    }

    public record Legacy() implements CustomPacketPayload {
        public static final Type<Legacy> TYPE = new Type<>(BigMinecraftAddons.id("phone/legacy_v1"));
        static final StreamCodec<FriendlyByteBuf, Legacy> CODEC = StreamCodec.of((buf, packet) -> {}, buf -> new Legacy());
        @Override public Type<Legacy> type() { return TYPE; }
    }

    public record LegacyV2(String origin) implements CustomPacketPayload {
        public static final Type<LegacyV2> TYPE = new Type<>(BigMinecraftAddons.id("phone/legacy_v2"));
        static final StreamCodec<FriendlyByteBuf, LegacyV2> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeUtf(packet.origin, 36), buf -> new LegacyV2(buf.readUtf(36)));
        @Override public Type<LegacyV2> type() { return TYPE; }
    }

    public record Journey(String origin) implements CustomPacketPayload {
        public static final Type<Journey> TYPE = new Type<>(BigMinecraftAddons.id("phone/journey_v1"));
        static final StreamCodec<FriendlyByteBuf, Journey> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeUtf(packet.origin, 36), buf -> new Journey(buf.readUtf(36)));
        @Override public Type<Journey> type() { return TYPE; }
    }

    /** Negotiated by registration, without sending an extra packet. */
    public record GridCapability() implements CustomPacketPayload {
        public static final Type<GridCapability> TYPE = new Type<>(BigMinecraftAddons.id("phone/grid_v1"));
        static final StreamCodec<FriendlyByteBuf, GridCapability> CODEC = StreamCodec.of(
                (buf, packet) -> {}, buf -> new GridCapability());
        @Override public Type<GridCapability> type() { return TYPE; }
    }

    /** Advertises support for localizing Minecraft text components inside phone pages. */
    public record ComponentCapability() implements CustomPacketPayload {
        public static final Type<ComponentCapability> TYPE = new Type<>(BigMinecraftAddons.id("phone/component_v2"));
        static final StreamCodec<FriendlyByteBuf, ComponentCapability> CODEC = StreamCodec.of(
                (buf, packet) -> {}, buf -> new ComponentCapability());
        @Override public Type<ComponentCapability> type() { return TYPE; }
    }
}
