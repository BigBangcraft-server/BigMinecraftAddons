package com.pedrodalben.bigminecraftaddons.vote;

import com.google.common.net.InetAddresses;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.EOFException;
import java.io.IOException;
import java.io.StringReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NuVotifier v2 only. A socket handles one challenge, one frame and one response. */
final class VoteReceiver implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger("bigminecraftaddons/vote");
    private static final int MAGIC = 0x733a;
    private static final int MAX_FRAME = 4096;
    private static final int DEADLINE_MS = 5000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final byte[] OK = "{\"status\":\"ok\"}\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ERROR = "{\"status\":\"error\",\"cause\":\"vote rejected\"}\n"
            .getBytes(StandardCharsets.US_ASCII);

    private final ServerSocket listener;
    private final Semaphore slots = new Semaphore(8);
    private final VoteRateLimit rateLimit = new VoteRateLimit(System.nanoTime());
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final java.util.concurrent.ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, VoteConfig.Site> services = new HashMap<>();
    private final VoteConfig config;
    private final VoteLedger ledger;
    private final java.util.function.BiConsumer<UUID, VoteConfig.Site> confirmed;
    private final Thread acceptor;
    private volatile boolean closed;
    private boolean notifiedFailure;

    VoteReceiver(VoteConfig config, VoteLedger ledger) throws IOException {
        this(config, ledger, (uuid, site) -> {});
    }

    VoteReceiver(VoteConfig config, VoteLedger ledger,
                 java.util.function.BiConsumer<UUID, VoteConfig.Site> confirmed) throws IOException {
        if (config.listen() == null) throw new IllegalArgumentException("Recepção de votos desativada");
        listener = new ServerSocket();
        this.config = config;
        this.ledger = ledger;
        this.confirmed = confirmed;
        for (var site : config.sites().values()) {
            services.put(site.service(), site);
            for (String alias : site.testServices()) services.put(alias, site);
        }
        try {
            listener.bind(config.listen(), 32);
        } catch (IOException | RuntimeException error) {
            listener.close();
            workers.close();
            throw error;
        }
        acceptor = Thread.ofPlatform().name("BigMonCraft vote receiver").daemon().start(this::listen);
    }

    int port() {
        return listener.getLocalPort();
    }

    private void listen() {
        while (!closed) {
            try {
                Socket socket = listener.accept();
                if (!rateLimit.allow(socket.getInetAddress(), System.nanoTime()) || !slots.tryAcquire()) {
                    socket.close();
                    continue;
                }
                sockets.add(socket);
                try {
                    workers.execute(() -> receive(socket));
                } catch (RejectedExecutionException stopped) {
                    finish(socket);
                }
            } catch (IOException error) {
                if (!closed) LOG.error("O recebimento de votos foi interrompido.", error);
                return;
            }
        }
    }

    private void receive(Socket socket) {
        try {
            byte[] nonce = new byte[24];
            RANDOM.nextBytes(nonce);
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(nonce);
            long deadline = System.nanoTime() + DEADLINE_MS * 1_000_000L;
            socket.getOutputStream().write(("VOTIFIER 2 " + challenge + "\n").getBytes(StandardCharsets.US_ASCII));
            var header = ByteBuffer.wrap(read(socket, 4, deadline));
            if (Short.toUnsignedInt(header.getShort()) != MAGIC) return;
            int length = Short.toUnsignedInt(header.getShort());
            if (length == 0 || length > MAX_FRAME) return;
            byte[] frame = read(socket, length, deadline);
            byte[] reply;
            try {
                reply = process(frame, challenge);
            } catch (GeneralSecurityException | IllegalArgumentException | IllegalStateException | IOException invalid) {
                reply = ERROR;
            }
            socket.getOutputStream().write(reply);
        } catch (IOException disconnected) {
            // Expiry, partial frames and disconnected peers have no application side effects.
        } finally {
            finish(socket);
        }
    }

    private byte[] process(byte[] frame, String challenge) throws IOException, GeneralSecurityException {
        String json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(frame)).toString();
        var envelope = fields(json);
        String payload = required(envelope, "payload", JsonToken.STRING);
        String signature = required(envelope, "signature", JsonToken.STRING);
        var fields = fields(payload);
        String service = required(fields, "serviceName", JsonToken.STRING);
        var site = services.get(service);
        if (site == null) return ERROR;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(site.token(), "HmacSHA256"));
        byte[] expected = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        byte[] actual = Base64.getDecoder().decode(signature);
        if (!MessageDigest.isEqual(expected, actual)
                || !challenge.equals(required(fields, "challenge", JsonToken.STRING))) return ERROR;

        String username = required(fields, "username", JsonToken.STRING);
        var test = fields.get("test");
        if (test != null && test.kind() != JsonToken.BOOLEAN) return ERROR;
        if (!service.equals(site.service()) || site.testNames().contains(VoteConfig.normalize(username))
                || test != null && Boolean.parseBoolean(test.text())) return OK;
        if (site.requiresSignedTestFlag() && test == null) return ERROR;
        if (!username.matches("[A-Za-z0-9_]{3,16}")) return ERROR;
        String address = required(fields, "address", JsonToken.STRING);
        if (!InetAddresses.isInetAddress(address)) return ERROR;
        long timestamp = timestamp(fields.get("timestamp"));
        UUID uuid = null;
        if (fields.containsKey("uuid")) {
            String value = required(fields, "uuid", JsonToken.STRING);
            uuid = UUID.fromString(value);
            if (!uuid.toString().equalsIgnoreCase(value)) return ERROR;
        }
        String eventId = null;
        if (fields.containsKey("voteId")) {
            eventId = required(fields, "voteId", JsonToken.STRING);
            if (!eventId.matches("[A-Za-z0-9_.:-]{1,96}")) return ERROR;
        }
        try {
            ledger.accept(site, new VoteLedger.Vote(service, username, uuid, timestamp, eventId), config::draw,
                    account -> confirmed.accept(account, site));
            return OK;
        } catch (IOException error) {
            logWriteFailure(error);
            return ERROR;
        }
    }

    private synchronized void logWriteFailure(IOException error) {
        if (!notifiedFailure) LOG.error("Não foi possível confirmar votos no registro. Verifique o armazenamento.", error);
        notifiedFailure = true;
    }

    private record Value(JsonToken kind, String text) {}

    private static Map<String, Value> fields(String json) throws IOException {
        var values = new HashMap<String, Value>();
        try (var in = new JsonReader(new StringReader(json))) {
            in.beginObject();
            while (in.hasNext()) {
                String key = in.nextName();
                JsonToken kind = in.peek();
                String value = switch (kind) {
                    case NUMBER, STRING -> in.nextString();
                    case BOOLEAN -> Boolean.toString(in.nextBoolean());
                    case NULL -> {
                        in.nextNull();
                        yield "";
                    }
                    default -> throw new IOException("Campo inesperado");
                };
                if (values.putIfAbsent(key, new Value(kind, value)) != null) throw new IOException("Campo duplicado");
            }
            in.endObject();
            if (in.peek() != JsonToken.END_DOCUMENT) throw new IOException("Dados depois do JSON");
        }
        return values;
    }

    private static String required(Map<String, Value> fields, String field, JsonToken kind) throws IOException {
        Value value = fields.get(field);
        if (value == null || value.kind() != kind) throw new IOException("Campo inválido");
        return value.text();
    }

    private static long timestamp(Value value) throws IOException {
        if (value == null || value.kind() != JsonToken.NUMBER && value.kind() != JsonToken.STRING
                || !value.text().matches("[0-9]{10}|[0-9]{13}")) throw new IOException("Horário inválido");
        long timestamp = Long.parseLong(value.text());
        return value.text().length() == 10 ? timestamp * 1000 : timestamp;
    }

    private static byte[] read(Socket socket, int length, long deadline) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) throw new EOFException();
            socket.setSoTimeout((int) Math.max(1, remaining / 1_000_000));
            int count = socket.getInputStream().read(data, offset, length - offset);
            if (count < 0) throw new EOFException();
            offset += count;
        }
        return data;
    }

    private void finish(Socket socket) {
        sockets.remove(socket);
        slots.release();
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    @Override
    public void close() throws IOException {
        closed = true;
        try {
            listener.close();
            try {
                acceptor.join(1000);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        } finally {
            for (Socket socket : sockets) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            workers.close();
        }
    }
}
