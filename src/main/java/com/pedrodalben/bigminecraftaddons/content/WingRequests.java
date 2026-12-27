package com.pedrodalben.bigminecraftaddons.content;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.concurrent.TimeUnit;

/** Server-thread only. The identity is the play handler, never a player ID from a packet. */
final class WingRequests<C> {
    private final IdentityHashMap<C, Long> starts = new IdentityHashMap<>();
    void offer(C connection, long nanos) { starts.put(connection,nanos); }
    void disconnect(C connection) { starts.remove(connection); }
    void clear() { starts.clear(); }

    byte[] claim(C connection, byte[] digest, WingRelease.Verified release, long nanos, long seconds) {
        Long start = starts.remove(connection);
        if (start == null || release == null || nanos-start >= TimeUnit.SECONDS.toNanos(10)
                || !release.offer().current(seconds) || !Arrays.equals(digest,release.offer().totalHash())) return null;
        // Single chunk tagged 1. The signed header always starts with 'B'.
        byte[] file = release.file();
        byte[] response = Arrays.copyOfRange(file,WingRelease.HEADER-1,file.length);
        response[0] = 1;
        return response;
    }
}
