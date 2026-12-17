package com.pedrodalben.bigminecraftaddons.event;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.google.gson.JsonParser;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.season.SeasonProgression;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.temporal.TemporalAdjusters;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.LoggerFactory;

public final class EventCalendar {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final int PAGE_SIZE = 27;
    private static final int MAX_EVENTS = 128;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons").resolve("events.json");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.ROOT)
            .withZone(ZoneId.of("America/Sao_Paulo"));
    private static EventCalendar active;

    private final MinecraftServer server;
    private final CalendarStorage storage;
    private final PriorityQueue<CalendarEvent> starts = new PriorityQueue<>(Comparator.comparing(CalendarEvent::start));
    private List<CalendarEvent> events = List.of();
    private Map<String, CalendarEvent> byId = Map.of();

    private EventCalendar(MinecraftServer server) {
        this.server = server;
        storage = server.overworld().getDataStorage().computeIfAbsent(CalendarStorage.FACTORY, "bigminecraftaddons_calendar");
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!Modules.EVENTS.enabled()) return;
            active = new EventCalendar(server);
            try {
                active.load();
            } catch (RuntimeException | IOException failure) {
                LoggerFactory.getLogger("bigminecraftaddons/calendar").warn("Could not load event configuration", failure);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) active = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (active != null && active.server == server && server.getTickCount() % 20 == 0) active.announce();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("eventos").executes(context -> {
                if (!Modules.EVENTS.available(context.getSource())) return 0;
                if (active == null) return 0;
                active.open(context.getSource().getPlayerOrException(), View.UPCOMING, 0);
                return 1;
            }));
            dispatcher.register(Commands.literal("bmaevents").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("reload").executes(context -> {
                        try {
                            if (active == null) return 0;
                            active.load();
                            context.getSource().sendSuccess(() -> text("reload"), false);
                            return 1;
                        } catch (IOException | RuntimeException failure) {
                            context.getSource().sendFailure(Component.literal(failure.getMessage()));
                            return 0;
                        }
                    }))
                    .then(Commands.literal("resultado").then(Commands.argument("evento", StringArgumentType.word())
                            .then(Commands.argument("vencedores", GameProfileArgument.gameProfile()).executes(context -> {
                                if (active == null) return 0;
                                String id = StringArgumentType.getString(context, "evento");
                                var profiles = GameProfileArgument.getGameProfiles(context, "vencedores");
                                var names = profiles.stream().map(com.mojang.authlib.GameProfile::getName).toList();
                                if (active.recordWinners(id, names)) {
                                    context.getSource().sendSuccess(() -> text("recorded"), false);
                                    return 1;
                                }
                                context.getSource().sendFailure(text("result_denied"));
                                return 0;
                            })))));
        });
    }

    private void load() throws IOException {
        if (Files.notExists(FILE)) {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, "{\"events\":[]}\n", java.nio.file.StandardOpenOption.CREATE_NEW);
        }
        if (Files.size(FILE) > 128 * 1024) throw new IOException("Events configuration exceeds 128 KiB");
        var parsed = CalendarEvent.CODEC.listOf(0, MAX_EVENTS).fieldOf("events").codec().validate(entries -> {
            var ids = new HashSet<String>();
            for (var event : entries) {
                if (event.name().isBlank() || !ids.add(event.id())) {
                    return DataResult.error(() -> "Missing event name or duplicate ID: " + event.id());
                }
                if (event.destination().isPresent() && server.getLevel(ResourceKey.create(
                        Registries.DIMENSION, event.destination().orElseThrow().dimension())) == null) {
                    return DataResult.error(() -> "Unknown destination dimension for " + event.id());
                }
            }
            return DataResult.success(entries);
        }).parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(FILE))).getOrThrow(IllegalArgumentException::new);
        events = parsed.stream().sorted(Comparator.comparing(CalendarEvent::start)).toList();
        byId = events.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(CalendarEvent::id, event -> event));
        Instant now = Instant.now();
        starts.clear();
        events.stream().filter(event -> event.phase(now) != CalendarEvent.Phase.ENDED).forEach(starts::add);
    }

    private void announce() {
        if (starts.isEmpty()) return;
        Instant now = Instant.now();
        while (!starts.isEmpty() && !now.isBefore(starts.peek().start())) {
            announce(starts.remove(), now);
        }
    }

    public static void communityGoalReached(MinecraftServer server, String id) {
        var service = active;
        if (service == null || service.server != server || !server.isSameThread()) return;
        Instant now = Instant.now();
        for (var event : service.events) {
            if (event.communityGoal().filter(id::equals).isPresent()) service.announce(event, now);
        }
    }

    private void announce(CalendarEvent event, Instant now) {
        var record = storage.record(event);
        var next = record.announce(event, now, unlocked(event));
        if (next == record) return;
        for (var registered : record.registrations()) {
            TrainerInbox.postTo(server, registered, "event", event.occurrence(), event.name());
        }
        storage.update(event, next, events);
    }

    private enum View { UPCOMING, WEEK, HISTORY }

    private void open(ServerPlayer player, View view, int index) {
        Instant now = Instant.now();
        var monday = now.atZone(ZONE).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant weekStart = monday.atStartOfDay(ZONE).toInstant();
        Instant weekEnd = monday.plusWeeks(1).atStartOfDay(ZONE).toInstant();
        var entries = events.stream().filter(event -> switch (view) {
            case UPCOMING -> event.phase(now) != CalendarEvent.Phase.ENDED;
            case WEEK -> event.overlaps(weekStart, weekEnd);
            case HISTORY -> event.phase(now) == CalendarEvent.Phase.ENDED;
        }).toList();
        if (view == View.HISTORY) entries = entries.reversed();
        int max = Math.max(0, (entries.size() - 1) / PAGE_SIZE);
        int pageIndex = Math.clamp(index, 0, max);
        var loaded = events;
        String title = switch (view) {
            case UPCOMING -> "title";
            case WEEK -> "week";
            case HISTORY -> "history";
        };
        var page = new ServerPage(player, "event_calendar", text(title), () -> events == loaded);
        page.card(0, new ItemStack(Items.CLOCK), text("refresh"), () -> open(player, view, pageIndex));
        if (view == View.UPCOMING) {
            page.card(4, new ItemStack(Items.BOOK), text("history"), () -> open(player, View.HISTORY, 0));
            page.card(8, new ItemStack(Items.MAP), text("week"), () -> open(player, View.WEEK, 0));
        } else {
            page.back(() -> open(player, View.UPCOMING, 0));
        }
        int first = pageIndex * PAGE_SIZE;
        for (int i = first; i < Math.min(first + PAGE_SIZE, entries.size()); i++) {
            var event = entries.get(i);
            var state = event.phase(now);
            int slot = 9 + i - first;
            page.card(slot, new ItemStack(switch (state) {
                case ACTIVE -> Items.LIME_DYE;
                case UPCOMING -> Items.CLOCK;
                case ENDED -> Items.PAPER;
            }), Component.literal(event.name()), () -> detail(player, event, view, pageIndex),
                    text(state.name().toLowerCase(Locale.ROOT)),
                    text("schedule", DATE.format(event.start()), DATE.format(event.end())));
            if (state != CalendarEvent.Phase.ENDED) {
                page.deadline(slot, state == CalendarEvent.Phase.UPCOMING ? event.start() : event.end());
            }
        }
        if (max > 0) {
            page.paginate(pageIndex, pageIndex > 0 ? () -> open(player, view, pageIndex - 1) : null,
                    pageIndex < max ? () -> open(player, view, pageIndex + 1) : null);
        }
        page.phone().open();
    }

    private void detail(ServerPlayer player, CalendarEvent event, View view, int index) {
        if (byId.get(event.id()) != event) return;
        var now = Instant.now();
        var record = storage.record(event);
        var phase = event.phase(now);
        var page = new ServerPage(player, "event_details", Component.literal(event.name()),
                () -> byId.get(event.id()) == event);
        page.card(4, new ItemStack(Items.CLOCK), text(phase.name().toLowerCase(Locale.ROOT)), null,
                Component.literal(event.description()), text("schedule", DATE.format(event.start()), DATE.format(event.end())));
        if (phase != CalendarEvent.Phase.ENDED) {
            page.deadline(4, phase == CalendarEvent.Phase.UPCOMING ? event.start() : event.end());
        }
        if (phase == CalendarEvent.Phase.UPCOMING) {
            boolean registered = record.registrations().contains(player.getUUID());
            boolean open = event.capacity() == 0;
            String action = open ? (registered ? "unfollow" : "follow") : (registered ? "leave" : "register");
            page.card(19, new ItemStack(registered ? Items.RED_DYE : Items.LIME_DYE),
                    text(action), () -> {
                        var current = storage.record(event);
                        var next = current.toggle(event, Instant.now(), player.getUUID());
                        if (next != current) storage.update(event, next, events);
                        else player.sendSystemMessage(text("registration_denied"));
                        detail(player, event, view, index);
                    }, open ? text("follow_hint") : text("places", record.registrations().size(), event.capacity()));
        }
        if (!unlocked(event)) {
            page.card(21, new ItemStack(Items.BARRIER), text("community_locked"), null);
        } else if (event.admitsTravel(now, record.registrations().contains(player.getUUID()))) {
            page.card(21, new ItemStack(Items.ENDER_PEARL), text("travel"), () -> {
                if (travel(player, event)) {
                    PhoneMenus.dismiss(player);
                    player.closeContainer();
                } else player.sendSystemMessage(text("travel_denied"));
            });
        }
        if (!record.winners().isEmpty()) {
            page.card(23, new ItemStack(Items.GOLD_INGOT), text("winners"), null,
                    Component.literal(String.join(" • ", record.winners())));
        }
        page.back(() -> open(player, view, index)).phone().open();
    }

    private boolean unlocked(CalendarEvent event) {
        return event.communityGoal().map(id -> SeasonProgression.communityGoalReached(server, id)).orElse(true);
    }

    private boolean travel(ServerPlayer player, CalendarEvent event) {
        boolean registered = storage.record(event).registrations().contains(player.getUUID());
        if (!event.admitsTravel(Instant.now(), registered) || !unlocked(event) || !Missions.permanentInventoryAvailable(player)
                || player.isSpectator() || !player.isAlive()
                || BattleRegistry.getBattleByParticipatingPlayer(player) != null) return false;
        var target = event.destination().orElseThrow();
        var level = server.getLevel(ResourceKey.create(Registries.DIMENSION, target.dimension()));
        var pos = new BlockPos(target.x(), target.y(), target.z());
        if (level == null || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)
                || level.isOutsideBuildHeight(pos.above()) || level.isOutsideBuildHeight(pos.below())) return false;
        var feet = level.getBlockState(pos);
        var eyes = level.getBlockState(pos.above());
        var floor = level.getBlockState(pos.below());
        if (!feet.isAir() || !eyes.isAir() || !floor.isFaceSturdy(level, pos.below(), Direction.UP)
                || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)) return false;
        return player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, java.util.Set.of(),
                player.getYRot(), player.getXRot());
    }

    private boolean recordWinners(String id, List<String> names) {
        var event = byId.get(id);
        if (event == null) return false;
        var record = storage.record(event);
        var next = record.winners(event, Instant.now(), names);
        if (next == record) return false;
        storage.update(event, next, events);
        for (var recipient : record.registrations()) {
            TrainerInbox.postTo(server, recipient, "tournament", event.occurrence(),
                    event.name() + " • " + String.join(" • ", next.winners()));
        }
        return true;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.calendar." + key, args);
    }

    private static final class CalendarStorage extends SavedData {
        private static final Factory<CalendarStorage> FACTORY = new Factory<>(CalendarStorage::new, CalendarStorage::load, null);
        private static final Codec<Map<String, EventRecord>> CODEC = Codec.unboundedMap(Codec.STRING, EventRecord.CODEC);
        private final Map<String, EventRecord> records = new HashMap<>();

        private static CalendarStorage load(CompoundTag tag, HolderLookup.Provider lookup) {
            var storage = new CalendarStorage();
            if (tag.contains("events")) storage.records.putAll(CODEC.parse(NbtOps.INSTANCE, tag.get("events")).getOrThrow());
            return storage;
        }

        EventRecord record(CalendarEvent event) {
            return records.getOrDefault(event.occurrence(), EventRecord.EMPTY);
        }

        void update(CalendarEvent event, EventRecord record, List<CalendarEvent> configuredEvents) {
            records.put(event.occurrence(), record);
            var configured = configuredEvents.stream().map(CalendarEvent::occurrence)
                    .collect(java.util.stream.Collectors.toSet());
            if (records.size() > MAX_EVENTS * 2) {
                records.keySet().stream().filter(key -> !configured.contains(key))
                        .min(Comparator.comparingLong(CalendarStorage::occurrenceTime))
                        .ifPresent(records::remove);
            }
            setDirty();
        }

        private static long occurrenceTime(String key) {
            try {
                return Long.parseLong(key.substring(key.lastIndexOf('/') + 1));
            } catch (NumberFormatException malformed) {
                return Long.MIN_VALUE;
            }
        }

        @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.put("events", CODEC.encodeStart(NbtOps.INSTANCE, records).getOrThrow());
            return tag;
        }
    }
}
