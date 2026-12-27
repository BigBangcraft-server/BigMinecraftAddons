package com.pedrodalben.bigminecraftaddons.content;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.concurrent.TimeUnit;

/** Server-thread only. The identity is the play handler, never an ID from a packet. */
final class WingRequests<C> {
    private static final long SECOND = TimeUnit.SECONDS.toNanos(1);
    private final IdentityHashMap<C,Long> starts = new IdentityHashMap<>(), recent = new IdentityHashMap<>();
    private int budget;
    private long window;
    void prune(long nanos) {
        starts.values().removeIf(t -> nanos-t >= 10*SECOND);
        recent.values().removeIf(t -> nanos-t >= 20*SECOND);
    }
    boolean begin(C connection,long nanos) {
        if (recent.size() >= 64 || recent.containsKey(connection)) return false;
        if (nanos-window >= SECOND || nanos-window < 0) { budget = 0; window = nanos; }
        if (budget >= 8) return false;
        budget++;
        recent.put(connection,nanos);
        return true;
    }
    boolean authorized(C connection,long nanos) {
        Long start = recent.get(connection);
        return start != null && nanos-start < 10*SECOND;
    }
    void offer(C connection,long nanos) { starts.put(connection,nanos); }
    void disconnect(C connection) { starts.remove(connection); recent.remove(connection); }
    void clear() { starts.clear(); recent.clear(); }

    byte[] claim(C connection, byte[] digest, WingRelease.Verified release, long nanos, long seconds) {
        Long start = starts.remove(connection);
        if (start == null || release == null || nanos-start >= 10*SECOND
                || !release.offer().current(seconds) || !Arrays.equals(digest,release.offer().totalHash())) return null;
        byte[] file = release.file();
        byte[] response = Arrays.copyOfRange(file,WingRelease.HEADER-1,file.length);
        response[0] = 1;
        return response;
    }
}
