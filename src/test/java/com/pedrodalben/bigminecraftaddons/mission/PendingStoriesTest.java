package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.List;
import org.junit.jupiter.api.Test;

class PendingStoriesTest {
    @Test
    void persistsTheOrderedQueueAndAcknowledgesOnlyItsCurrentStory() {
        var first = PendingStories.add(List.of(), "rota_04");
        assertSame(first, PendingStories.add(first, "rota_04"));
        var both = PendingStories.add(first, "rota_15");
        assertSame(both, PendingStories.acknowledge(both, "rota_15"));

        var saved = Codec.STRING.listOf().encodeStart(JsonOps.INSTANCE, both).getOrThrow();
        var restored = Codec.STRING.listOf().parse(JsonOps.INSTANCE, JsonParser.parseString(saved.toString())).getOrThrow();
        assertEquals(List.of("rota_04", "rota_15"), restored);
        var next = PendingStories.acknowledge(restored, "rota_04");
        assertEquals(List.of("rota_15"), next);
        assertEquals(List.of(), PendingStories.acknowledge(next, "rota_15"));
    }
}
