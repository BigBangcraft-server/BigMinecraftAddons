package com.pedrodalben.bigminecraftaddons.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/** Player-local display preferences. A pin cannot grant progress or claim a reward. */
public record ObjectivePins(List<Pin> pins, boolean visible, boolean hideInBattle,
                            String corner, int width, int opacity) {
    public static final int MAX_PINS = 3;
    private static final String DEFAULT_CORNER = "middle_right";
    private static final int DEFAULT_WIDTH = 132;
    private static final Codec<String> CORNER = Codec.STRING.validate(value -> switch (value) {
        case "top_left", "top_right", "bottom_left", "bottom_right", DEFAULT_CORNER -> DataResult.success(value);
        default -> DataResult.error(() -> "Invalid HUD corner");
    });
    public static final ObjectivePins DEFAULT = new ObjectivePins(List.of(), true, true, DEFAULT_CORNER, DEFAULT_WIDTH, 80);
    public static final Codec<ObjectivePins> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Pin.CODEC.listOf(0, MAX_PINS).validate(values -> new HashSet<>(values).size() == values.size()
                    ? DataResult.success(values) : DataResult.error(() -> "Duplicate objective pins"))
                    .optionalFieldOf("pins", List.of()).forGetter(ObjectivePins::pins),
            Codec.BOOL.optionalFieldOf("visible", true).forGetter(ObjectivePins::visible),
            Codec.BOOL.optionalFieldOf("hide_in_battle", true).forGetter(ObjectivePins::hideInBattle),
            CORNER.optionalFieldOf("corner", DEFAULT_CORNER).forGetter(ObjectivePins::corner),
            Codec.intRange(110, 220).optionalFieldOf("width", DEFAULT_WIDTH).forGetter(ObjectivePins::width),
            Codec.intRange(15, 100).optionalFieldOf("opacity", 80).forGetter(ObjectivePins::opacity)
    ).apply(instance, ObjectivePins::new));

    public record Pin(String id, Optional<Long> day) {
        static final Codec<Pin> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.validate(id -> id.matches("[a-z0-9_-]{1," + MissionDefinition.MAX_ID_LENGTH + "}")
                        ? DataResult.success(id) : DataResult.error(() -> "Invalid mission ID"))
                        .fieldOf("id").forGetter(Pin::id),
                Codec.LONG.optionalFieldOf("day").forGetter(Pin::day)
        ).apply(instance, Pin::new));

        public static Pin of(MissionPackets.Entry entry, long day) {
            return new Pin(entry.id(), entry.daily() ? Optional.of(day) : Optional.empty());
        }
    }

    public ObjectivePins {
        pins = List.copyOf(pins);
    }

    public ObjectivePins toggle(Pin pin) {
        var next = new ArrayList<>(pins);
        if (!next.remove(pin)) {
            if (next.size() >= MAX_PINS) return this;
            next.add(pin);
        }
        return replace(next);
    }

    public ObjectivePins withVisibility(boolean visible) {
        return new ObjectivePins(pins, visible, hideInBattle, corner, width, opacity);
    }

    public ObjectivePins retain(MissionPackets.Board board, boolean expired) {
        var active = board.missions().stream()
                .filter(entry -> !entry.claimed() && !entry.reading() && (!entry.daily() || !expired))
                .map(entry -> Pin.of(entry, board.day()))
                .collect(java.util.stream.Collectors.toSet());
        var retained = pins.stream().filter(active::contains).toList();
        return retained.equals(pins) ? this : replace(retained);
    }

    private ObjectivePins replace(List<Pin> next) {
        return new ObjectivePins(next, visible, hideInBattle, corner, width, opacity);
    }
}
