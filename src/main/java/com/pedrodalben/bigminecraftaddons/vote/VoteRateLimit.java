package com.pedrodalben.bigminecraftaddons.vote;

import java.net.InetAddress;
import java.util.LinkedHashMap;
import java.util.Map;

/** Limits the cost of untrusted connections before any challenge or packet decoding. */
final class VoteRateLimit {
    private static final int MAX_PEERS = 512;
    private static final int GLOBAL_BURST = 64;
    private static final int GLOBAL_RATE = 32;
    private static final int PEER_BURST = 24;
    private static final int PEER_RATE = 12;

    private final Bucket global;
    private final Map<InetAddress, Bucket> peers = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<InetAddress, Bucket> eldest) {
            return size() > MAX_PEERS;
        }
    };

    VoteRateLimit(long now) {
        global = new Bucket(GLOBAL_BURST, GLOBAL_RATE, now);
    }

    // Called only by the acceptor. The peer is the TCP peer, not an address in the vote.
    boolean allow(InetAddress peer, long now) {
        if (!global.available(now)) return false;
        var source = peers.computeIfAbsent(peer, key -> new Bucket(PEER_BURST, PEER_RATE, now));
        if (!source.available(now)) return false;
        global.credits--;
        source.credits--;
        return true;
    }

    private static final class Bucket {
        final int burst;
        final int refillPerSecond;
        double credits;
        long updated;

        Bucket(int burst, int refillPerSecond, long now) {
            this.burst = burst;
            this.refillPerSecond = refillPerSecond;
            credits = burst;
            updated = now;
        }

        boolean available(long now) {
            credits = Math.min(burst, credits + (now - updated) * (refillPerSecond / 1_000_000_000.0));
            updated = now;
            return credits >= 1;
        }
    }
}
