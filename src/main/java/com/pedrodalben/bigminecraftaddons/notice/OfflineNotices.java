package com.pedrodalben.bigminecraftaddons.notice;

import com.mojang.serialization.Codec;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

final class OfflineNotices extends SavedData {
    private static final int MAX_RECIPIENTS = 10_000;
    private static final long TTL = Duration.ofDays(30).toMillis();
    private static final Codec<Map<String, InboxState>> CODEC = Codec.unboundedMap(Codec.STRING, InboxState.CODEC);
    private static final Factory<OfflineNotices> FACTORY = new Factory<>(OfflineNotices::new, OfflineNotices::load, null);

    private final Map<String, InboxState> recipients = new HashMap<>();

    static OfflineNotices get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "bigminecraftaddons_offline_notices");
    }

    void queue(UUID recipient, InboxState.Notice notice, long now) {
        if (notice == null) return;
        String id = recipient.toString();
        if (recipients.size() >= MAX_RECIPIENTS && !recipients.containsKey(id)) {
            if (recipients.values().removeIf(state -> state.items().stream().noneMatch(item -> live(item, now)))) setDirty();
            if (recipients.size() >= MAX_RECIPIENTS) return;
        }
        var current = recipients.getOrDefault(id, InboxState.EMPTY);
        var next = current.post(notice);
        if (current == next) return;
        recipients.put(id, next);
        setDirty();
    }

    InboxState deliver(UUID player, InboxState inbox, long now) {
        var queued = recipients.remove(player.toString());
        if (queued == null) return inbox;
        setDirty();
        var current = inbox;
        for (var notice : queued.items().reversed()) if (live(notice, now)) current = current.post(notice);
        return current;
    }

    private static boolean live(InboxState.Notice notice, long now) {
        return notice.createdAt() <= now && notice.createdAt() >= now - TTL;
    }

    static OfflineNotices load(CompoundTag tag, HolderLookup.Provider lookup) {
        var storage = new OfflineNotices();
        if (tag.contains("recipients")) storage.recipients.putAll(CODEC.parse(NbtOps.INSTANCE, tag.get("recipients")).getOrThrow());
        return storage;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("recipients", CODEC.encodeStart(NbtOps.INSTANCE, recipients).getOrThrow());
        return tag;
    }
}
