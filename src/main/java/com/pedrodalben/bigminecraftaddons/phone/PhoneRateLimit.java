package com.pedrodalben.bigminecraftaddons.phone;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Limits requests per connection, including when a player repeatedly opens new pages. */
final class PhoneRateLimit<T> {
    private static final int REQUESTS_PER_SECOND = 12;
    private static final long WINDOW = TimeUnit.SECONDS.toNanos(1);
    private final Map<T, Window> windows = new IdentityHashMap<>();

    private static final class Window {
        long start;
        int count;
        Window(long start) { this.start = start; }
    }

    boolean allow(T connection, long now) {
        var window = windows.computeIfAbsent(connection, ignored -> new Window(now));
        if (now - window.start >= WINDOW || now - window.start < 0) {
            window.start = now;
            window.count = 0;
        }
        if (window.count >= REQUESTS_PER_SECOND) return false;
        window.count++;
        return true;
    }

    void remove(T connection) { windows.remove(connection); }
    void clear() { windows.clear(); }
}
