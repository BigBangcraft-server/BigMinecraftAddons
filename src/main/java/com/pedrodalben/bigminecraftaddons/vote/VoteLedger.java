package com.pedrodalben.bigminecraftaddons.vote;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class VoteLedger implements AutoCloseable {
    enum Outcome { ACCEPTED, DUPLICATE, UNLINKED, EXPIRED }
    record Vote(String service, String name, UUID uuid, long timestamp, String eventId) {}
    record Entry(UUID receipt, String site, long timestamp, long next, String eventId, VoteConfig.Prize prize,
                 boolean settled) {
        Entry {
            java.util.Objects.requireNonNull(receipt);
            java.util.Objects.requireNonNull(site);
            java.util.Objects.requireNonNull(prize);
            if (timestamp <= 0 || next <= timestamp) throw new IllegalArgumentException("Janela inválida");
        }

        Entry settledCopy() {
            return new Entry(receipt, site, timestamp, next, eventId, prize, true);
        }
    }
    record Account(List<Entry> entries, long lastJoinNotice) {
        Account {
            entries = List.copyOf(entries);
        }

        static final Account EMPTY = new Account(List.of(), 0);
    }
    private record NameLink(UUID uuid, long since, boolean disputed) {}
    private record Identities(Map<String, NameLink> names, Map<String, String> currentNames) {}

    private static final Gson JSON = new Gson();
    private static final long MAX_AGE = Duration.ofHours(48).toMillis();
    private static final long CLOCK_SKEW = Duration.ofMinutes(2).toMillis();
    private static final long JOIN_NOTICE_INTERVAL = Duration.ofMinutes(20).toMillis();
    private final Path data;
    private final Clock clock;
    private final FileChannel channel;
    private final FileLock lock;
    private final Map<UUID, Account> accounts = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Account> oldest) {
            return size() > 512;
        }
    };
    private Identities identities;
    private boolean failed;

    VoteLedger(Path data, Clock clock) throws IOException {
        this.data = data;
        this.clock = clock;
        VoteFiles.createDirectory(data);
        VoteFiles.createDirectory(data.resolve("players"));
        channel = FileChannel.open(data.resolve("writer.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = channel.tryLock();
            if (lock == null) throw new IOException("O registro de votação já está em uso");
            identities = read(data.resolve("identities.json"), Identities.class,
                    new Identities(Map.of(), Map.of()));
        } catch (IOException | RuntimeException error) {
            channel.close();
            throw error;
        }
    }

    synchronized boolean bind(UUID uuid, String username) throws IOException {
        ensureHealthy();
        String name = VoteConfig.normalize(username);
        String account = uuid.toString();
        String previous = identities.currentNames().get(account);
        NameLink known = identities.names().get(name);
        if (name.equals(previous) && known != null) return owns(known, uuid);
        var names = new HashMap<>(identities.names());
        boolean hasOwnership = known == null || owns(known, uuid);
        names.put(name, new NameLink(known == null ? uuid : known.uuid(), clock.millis() / 1000 * 1000, !hasOwnership));
        var current = new HashMap<>(identities.currentNames());
        current.put(account, name);
        var changed = new Identities(names, current);
        write(data.resolve("identities.json"), changed);
        identities = changed;
        return hasOwnership;
    }

    Outcome accept(VoteConfig.Site site, Vote vote, java.util.function.Supplier<VoteConfig.Prize> draw)
            throws IOException {
        return accept(site, vote, draw, uuid -> {});
    }

    synchronized Outcome accept(VoteConfig.Site site, Vote vote, java.util.function.Supplier<VoteConfig.Prize> draw,
                                java.util.function.Consumer<UUID> confirmed) throws IOException {
        ensureHealthy();
        long timestamp = vote.timestamp();
        long now = clock.millis();
        if (timestamp < now - MAX_AGE || timestamp > now + CLOCK_SKEW) return Outcome.EXPIRED;
        String name = VoteConfig.normalize(vote.name());
        NameLink link = identities.names().get(name);
        if (link == null || link.disputed()
                || !name.equals(identities.currentNames().get(link.uuid().toString()))
                || vote.uuid() != null && !vote.uuid().equals(link.uuid())
                || timestamp < link.since()) return Outcome.UNLINKED;
        var current = account(link.uuid());
        for (Entry item : current.entries()) {
            if (!item.site().equals(site.id())) continue;
            if (timestamp < item.next() || timestamp <= item.timestamp()
                    || vote.eventId() != null && vote.eventId().equals(item.eventId())) return Outcome.DUPLICATE;
        }
        var votes = new ArrayList<>(current.entries());
        votes.add(new Entry(UUID.randomUUID(), site.id(), timestamp, site.next(timestamp), vote.eventId(), draw.get(), false));
        update(link.uuid(), new Account(votes, current.lastJoinNotice()));
        confirmed.accept(link.uuid());
        return Outcome.ACCEPTED;
    }

    synchronized boolean recordMinecraftMp(UUID uuid, String username, String rawId,
                                           java.util.function.Supplier<VoteConfig.Prize> draw) throws IOException {
        ensureHealthy();
        String name = VoteConfig.normalize(username);
        NameLink link = identities.names().get(name);
        if (link == null || !owns(link, uuid) || !name.equals(identities.currentNames().get(uuid.toString())))
            return false;
        Account current = account(uuid);
        String event = "369045/" + name + "/" + rawId;
        long now = clock.millis();
        if (current.entries().stream().anyMatch(entry -> entry.site().equals("minecraftmp")
                && (event.equals(entry.eventId()) || now < entry.next()))) return false;
        var entries = new ArrayList<>(current.entries());
        entries.add(new Entry(UUID.randomUUID(), "minecraftmp", now, now + Duration.ofHours(24).toMillis(),
                event, draw.get(), false));
        update(uuid, new Account(entries, current.lastJoinNotice()));
        return true;
    }

    synchronized Account account(UUID uuid) throws IOException {
        ensureHealthy();
        Account cached = accounts.get(uuid);
        if (cached != null) return cached;
        Account loaded = read(playerFile(data, uuid), Account.class, Account.EMPTY);
        accounts.put(uuid, loaded);
        return loaded;
    }

    synchronized boolean markJoinNotice(UUID uuid, long now) throws IOException {
        var current = account(uuid);
        if (current.lastJoinNotice() > now - JOIN_NOTICE_INTERVAL) return false;
        update(uuid, new Account(current.entries(), now));
        return true;
    }

    synchronized void settle(UUID uuid, UUID receipt) throws IOException {
        var current = account(uuid);
        var entries = new ArrayList<>(current.entries());
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if (!entry.receipt().equals(receipt) || entry.settled()) continue;
            entries.set(i, entry.settledCopy());
            update(uuid, new Account(entries, current.lastJoinNotice()));
            return;
        }
    }

    static Account storedAccount(Path data, UUID uuid) throws IOException {
        return readRecord(playerFile(data, uuid), Account.class, Account.EMPTY);
    }

    private void update(UUID uuid, Account account) throws IOException {
        write(playerFile(data, uuid), account);
        accounts.put(uuid, account);
    }

    private static Path playerFile(Path data, UUID uuid) {
        return data.resolve("players").resolve(uuid + ".json");
    }

    private static boolean owns(NameLink link, UUID uuid) {
        return !link.disputed() && link.uuid().equals(uuid);
    }

    private <T> T read(Path path, Class<T> type, T fallback) throws IOException {
        try {
            return readRecord(path, type, fallback);
        } catch (IOException error) {
            failed = true;
            throw error;
        }
    }

    private static <T> T readRecord(Path path, Class<T> type, T fallback) throws IOException {
        if (Files.notExists(path)) return fallback;
        try (var reader = Files.newBufferedReader(path)) {
            T parsed = JSON.fromJson(reader, type);
            if (parsed == null) throw new IOException("Registro vazio");
            return parsed;
        } catch (IOException | RuntimeException error) {
            throw new IOException("Não foi possível ler o registro de votação", error);
        }
    }

    private void write(Path path, Object record) throws IOException {
        try {
            VoteFiles.replace(path, temporary -> Files.writeString(temporary, JSON.toJson(record)));
        } catch (IOException | RuntimeException error) {
            failed = true;
            throw new IOException("Não foi possível persistir o registro de votação", error);
        }
    }

    private void ensureHealthy() throws IOException {
        if (failed) throw new IOException("Registro de votação indisponível");
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            lock.release();
        } finally {
            channel.close();
        }
    }
}
