package com.pedrodalben.bigminecraftaddons.effects;

/** One per connection, using server ticks. Never defer a capture. */
final class EffectTiming {
    private int arrivalUntil, nextArrival, nextCapture;
    void arrived(int now) {
        if (now >= nextArrival) {
            arrivalUntil = now + 40;
            nextArrival = now + 60;
        }
    }
    boolean consumeArrival(int now) {
        if (now >= arrivalUntil) return false;
        arrivalUntil = 0;
        return true;
    }
    boolean capture(int now) {
        if (now < nextCapture) return false;
        nextCapture = now + 30;
        return true;
    }
}
