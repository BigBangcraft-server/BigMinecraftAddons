package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class ObjectivePinsTest {
    @Test
    void limitAppliesEvenWithoutTheUiAndExistingPinsCanBeRemoved() {
        var first = ObjectivePins.Pin.of(mission("first", false, false), 0);
        var second = ObjectivePins.Pin.of(mission("second", false, false), 0);
        var third = ObjectivePins.Pin.of(mission("third", false, false), 0);
        var fourth = ObjectivePins.Pin.of(mission("fourth", false, false), 0);
        var full = ObjectivePins.DEFAULT.toggle(first).toggle(second).toggle(third);
        assertSame(full, full.toggle(fourth));
        assertEquals(List.of(second, third, fourth), full.toggle(first).toggle(fourth).pins());
    }

    @Test
    void expiredAndClaimedPinsArePrunedEvenWhenIdsRepeatOnTheNextDay() {
        var fixed = mission("story", false, false);
        var daily = mission("win", true, false);
        var pins = ObjectivePins.DEFAULT.toggle(ObjectivePins.Pin.of(fixed, 20))
                .toggle(ObjectivePins.Pin.of(daily, 20));
        assertSame(pins, pins.retain(board(20, fixed, daily), false));
        assertEquals(List.of(ObjectivePins.Pin.of(fixed, 20)), pins.retain(board(20, fixed, daily), true).pins());
        assertTrue(pins.retain(board(21, mission("story", false, true), daily), false).pins().isEmpty());
    }

    @Test
    void localFileRejectsInvalidPinsAndDisplayBounds() {
        for (String json : List.of(
                "{\"pins\":[{\"id\":\"../file\"}]}",
                "{\"pins\":[{\"id\":\"a\"},{\"id\":\"a\"}]}",
                "{\"pins\":[{\"id\":\"a\"},{\"id\":\"b\"},{\"id\":\"c\"},{\"id\":\"d\"}]}",
                "{\"opacity\":500}", "{\"width\":0}", "{\"corner\":\"center\"}")) {
            assertTrue(ObjectivePins.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error().isPresent(), json);
        }
    }

    private static MissionPackets.Entry mission(String id, boolean daily, boolean claimed) {
        return new MissionPackets.Entry(id, daily, id, 1, 0, ResourceLocation.withDefaultNamespace("paper"),
                1, claimed, "", "", "");
    }

    private static MissionPackets.Board board(long day, MissionPackets.Entry... entries) {
        return new MissionPackets.Board(1, day, 60_000, "", MissionPackets.Notice.NONE, "", List.of(entries));
    }
}
