package com.pedrodalben.bigminecraftaddons.radar;

import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Restrictions are temporary, server-wide and independent of the permanent Pokédex. */
public final class RadarPolicy {
    public enum Signal { HIDDEN, UNKNOWN, SPECIES }

    private final Map<ResourceLocation, Long> blocked = new HashMap<>();
    private long allUntil;

    public static Signal byDex(PokedexEntryProgress progress) {
        return progress == PokedexEntryProgress.SEEN || progress == PokedexEntryProgress.OWNED
                ? Signal.SPECIES : Signal.UNKNOWN;
    }

    Signal resolve(ResourceLocation species, PokedexEntryProgress progress, long now) {
        if (now < allUntil || now < blocked.getOrDefault(species, 0L)) return Signal.HIDDEN;
        return byDex(progress);
    }

    void hide(ResourceLocation species, long until) {
        blocked.merge(species, until, Math::max);
    }

    void hideAll(long until) {
        allUntil = Math.max(until, allUntil);
    }

    void restore(ResourceLocation species) {
        blocked.remove(species);
    }

    void reset() {
        blocked.clear();
        allUntil = 0;
    }

    void expire(long now) {
        blocked.values().removeIf(expiry -> expiry <= now);
    }

    String status(long now) {
        expire(now);
        return "JourneyMap • " + (now < allUntil ? "bloqueio geral" : "Pokédex")
                + " • espécies ocultas " + blocked.keySet();
    }
}
