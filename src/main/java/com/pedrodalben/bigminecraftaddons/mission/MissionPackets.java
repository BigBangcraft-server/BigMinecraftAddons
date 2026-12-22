package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class MissionPackets {
    private MissionPackets() {}

    static void register() {
        PayloadTypeRegistry.playC2S().register(TrailSelection.TYPE, TrailSelection.CODEC);
        PayloadTypeRegistry.playS2C().register(TrailFocus.TYPE, TrailFocus.CODEC);
        PayloadTypeRegistry.playS2C().register(MapGuide.TYPE, MapGuide.CODEC);
        PayloadTypeRegistry.playC2S().register(Watch.TYPE, Watch.CODEC);
        PayloadTypeRegistry.playC2S().register(Claim.TYPE, Claim.CODEC);
        PayloadTypeRegistry.playC2S().register(HudWatch.TYPE, HudWatch.CODEC);
        PayloadTypeRegistry.playS2C().register(Trail.TYPE, Trail.CODEC);
        PayloadTypeRegistry.playS2C().register(Board.TYPE, Board.CODEC);
        PayloadTypeRegistry.playS2C().register(ServerStatus.TYPE, ServerStatus.CODEC);
        PayloadTypeRegistry.playS2C().register(Feedback.TYPE, Feedback.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenJourney.TYPE, StreamCodec.unit(new OpenJourney()));
    }

    /** Registering this receiver advertises support independently of phone page versions. */
    public record Feedback(String claimRoute, String storedRoute, String campaignRoute) implements CustomPacketPayload {
        public static final Type<Feedback> TYPE = new Type<>(BigMinecraftAddons.id("missions/feedback_v1"));
        static final StreamCodec<FriendlyByteBuf, Feedback> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(240), Feedback::claimRoute,
                ByteBufCodecs.stringUtf8(240), Feedback::storedRoute,
                ByteBufCodecs.stringUtf8(240), Feedback::campaignRoute, Feedback::new);
        @Override public Type<Feedback> type() { return TYPE; }
    }

    public record OpenJourney() implements CustomPacketPayload {
        public static final Type<OpenJourney> TYPE = new Type<>(BigMinecraftAddons.id("missions/open_journey_v1"));
        @Override public Type<OpenJourney> type() { return TYPE; }
    }

    /** Empty id clears the player's current selection, including a paused automatic objective. */
    public record TrailSelection(String id) implements CustomPacketPayload {
        public static final Type<TrailSelection> TYPE = new Type<>(BigMinecraftAddons.id("missions/trail_selection_v1"));
        static final StreamCodec<FriendlyByteBuf, TrailSelection> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(MissionDefinition.MAX_ID_LENGTH), TrailSelection::id, TrailSelection::new);
        @Override public Type<TrailSelection> type() { return TYPE; }
    }

    public record TrailFocus(String id, Optional<BlockPos> pos) implements CustomPacketPayload {
        public static final Type<TrailFocus> TYPE = new Type<>(BigMinecraftAddons.id("missions/trail_focus_v1"));
        static final StreamCodec<FriendlyByteBuf, TrailFocus> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(MissionDefinition.MAX_ID_LENGTH), TrailFocus::id,
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC), TrailFocus::pos, TrailFocus::new);
        @Override public Type<TrailFocus> type() { return TYPE; }
    }

    public record Place(String id, String name, BlockPos pos) {
        static final StreamCodec<FriendlyByteBuf, Place> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(48), Place::id,
                ByteBufCodecs.stringUtf8(80), Place::name, BlockPos.STREAM_CODEC, Place::pos, Place::new);
    }

    /** Optional additive packet. Older clients keep the existing trail and ! protocol. */
    public record MapGuide(String objective, List<BlockPos> route, List<Place> places) implements CustomPacketPayload {
        public static final MapGuide EMPTY = new MapGuide("", List.of(), List.of());
        public static final Type<MapGuide> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "missions/map_guide_v1"));
        static final StreamCodec<FriendlyByteBuf, MapGuide> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(48), MapGuide::objective,
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(1100)), MapGuide::route,
                Place.CODEC.apply(ByteBufCodecs.list(16)), MapGuide::places, MapGuide::new);
        public MapGuide {
            route = List.copyOf(route);
            places = List.copyOf(places);
            if (route.size() > 1100 || places.size() > 16) throw new IllegalArgumentException("Mapa excede o limite");
        }
        @Override public Type<MapGuide> type() { return TYPE; }
    }

    public record ServerStatus(String title, int online, int capacity) implements CustomPacketPayload {
        public static final Type<ServerStatus> TYPE = new Type<>(BigMinecraftAddons.id("missions/server_status_v1"));
        static final StreamCodec<FriendlyByteBuf, ServerStatus> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(120), ServerStatus::title,
                ByteBufCodecs.VAR_INT, ServerStatus::online,
                ByteBufCodecs.VAR_INT, ServerStatus::capacity, ServerStatus::new);

        @Override
        public Type<ServerStatus> type() {
            return TYPE;
        }
    }

    /** Optional server-driven route. Board v3 carries the expanded Porto catalog. */
    public record Trail(boolean cardUnlocked, String status, String objective) implements CustomPacketPayload {
        public static final Type<Trail> TYPE = new Type<>(BigMinecraftAddons.id("missions/trail_v1"));
        static final StreamCodec<FriendlyByteBuf, Trail> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeBoolean(value.cardUnlocked);
            buf.writeUtf(value.status, 180);
            buf.writeUtf(value.objective, 48);
        }, buf -> new Trail(buf.readBoolean(), buf.readUtf(180), buf.readUtf(48)));
        @Override public Type<Trail> type() { return TYPE; }
    }

    public record Watch(boolean enabled) implements CustomPacketPayload {
        public static final Type<Watch> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "missions/watch_v2"));
        static final StreamCodec<FriendlyByteBuf, Watch> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Watch::enabled, Watch::new);

        @Override
        public Type<Watch> type() {
            return TYPE;
        }
    }

    public record HudWatch(boolean enabled) implements CustomPacketPayload {
        public static final Type<HudWatch> TYPE = new Type<>(BigMinecraftAddons.id("missions/hud_watch_v1"));
        static final StreamCodec<FriendlyByteBuf, HudWatch> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, HudWatch::enabled, HudWatch::new);

        @Override
        public Type<HudWatch> type() {
            return TYPE;
        }
    }

    public record Claim(String id, boolean daily, long day, int revision) implements CustomPacketPayload {
        public static final Type<Claim> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "missions/claim_v2"));
        static final StreamCodec<FriendlyByteBuf, Claim> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUtf(value.id, MissionDefinition.MAX_ID_LENGTH);
            buf.writeBoolean(value.daily);
            buf.writeLong(value.day);
            buf.writeVarInt(value.revision);
        }, buf -> new Claim(buf.readUtf(MissionDefinition.MAX_ID_LENGTH), buf.readBoolean(), buf.readLong(), buf.readVarInt()));

        @Override
        public Type<Claim> type() {
            return TYPE;
        }
    }

    public static final String LEAGUE_PROFILE = "Liga em curso • ";

    public record Board(
            int revision, long day, long millisUntilReset, String resetTime, Notice notice, String profile, List<Entry> missions
    ) implements CustomPacketPayload {
        public static final Type<Board> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BigMinecraftAddons.MOD_ID, "missions/board_v3"));
        private static final StreamCodec<FriendlyByteBuf, List<Entry>> ENTRIES = ByteBufCodecs.collection(
                ArrayList::new, Entry.CODEC, MissionConfig.MAX_FIXED + MissionConfig.DAILY_COUNT);
        static final StreamCodec<FriendlyByteBuf, Board> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeVarInt(value.revision);
            buf.writeLong(value.day);
            buf.writeVarLong(value.millisUntilReset);
            buf.writeUtf(value.resetTime, 90);
            buf.writeEnum(value.notice);
            buf.writeUtf(value.profile, 180);
            ENTRIES.encode(buf, value.missions);
        }, buf -> new Board(buf.readVarInt(), buf.readLong(), buf.readVarLong(), buf.readUtf(90),
                buf.readEnum(Notice.class), buf.readUtf(180), List.copyOf(ENTRIES.decode(buf))));

        @Override
        public Type<Board> type() {
            return TYPE;
        }
    }

    public record Entry(String id, boolean daily, String title, int goal, int progress, ResourceLocation rewardItem,
                        int rewardCount, boolean claimed, String group, String hint, String lock) {
        static final StreamCodec<FriendlyByteBuf, Entry> CODEC = StreamCodec.of((buf, value) -> {
            buf.writeUtf(value.id, MissionDefinition.MAX_ID_LENGTH);
            buf.writeBoolean(value.daily);
            buf.writeUtf(value.title, MissionDefinition.MAX_TITLE_LENGTH);
            buf.writeVarInt(value.goal);
            buf.writeVarInt(value.progress);
            buf.writeResourceLocation(value.rewardItem);
            buf.writeVarInt(value.rewardCount);
            buf.writeBoolean(value.claimed);
            buf.writeUtf(value.group, MissionDefinition.MAX_ID_LENGTH);
            buf.writeUtf(value.hint, 240);
            buf.writeUtf(value.lock, 2200);
        }, buf -> new Entry(buf.readUtf(MissionDefinition.MAX_ID_LENGTH), buf.readBoolean(),
                buf.readUtf(MissionDefinition.MAX_TITLE_LENGTH), buf.readVarInt(), buf.readVarInt(),
                buf.readResourceLocation(), buf.readVarInt(), buf.readBoolean(),
                buf.readUtf(MissionDefinition.MAX_ID_LENGTH), buf.readUtf(240), buf.readUtf(2200)));

        // The 54-step route only needs the current directions. Locked entries show their
        // prerequisite instead, and completed stages show their claim action. Keep the
        // five League instructions available because a rematch can follow a defeat.
        public Entry {
            if (id.startsWith("rota_") && !id.startsWith("rota_5") && (!lock.isEmpty() || progress >= goal)) hint = "";
        }

        public boolean canClaim() {
            return !claimed && lock.isEmpty() && (reading() || progress >= goal);
        }

        public boolean reading() {
            return rewardCount == 0;
        }
    }

    public enum Notice {
        NONE, CLAIMED, READ, EXPEDITION, FULL_INVENTORY, INCOMPLETE, ALREADY_CLAIMED, CHANGED, UNAVAILABLE
    }
}
