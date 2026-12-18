package com.pedrodalben.bigminecraftaddons.mission;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RctDialogueTest {
    @Test
    void coversAllRctSituationsWithServerOwnedBubbleText() throws Exception {
        try (var stream = getClass().getResourceAsStream("/rctmod/dialogs/trainers/default.json")) {
            var json = JsonParser.parseReader(new InputStreamReader(
                    java.util.Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(Set.of("low_level_cap", "missing_pokemon", "missing_required_series",
                    "missing_required_trainer", "missing_required_trainer_champ", "missing_required_trainer_e4",
                    "missing_required_trainer_leader", "missing_required_trainer_light_of_ruin",
                    "missing_required_trainer_rival", "missing_required_trainer_team_galactic",
                    "missing_required_trainer_team_rocket", "missing_required_trainer_team_shadow",
                    "on_battle_lost", "on_battle_start", "on_battle_won", "on_cooldown", "over_level_cap",
                    "player_busy", "trainer_busy", "trainer_lost", "trainer_won", "unknown_reason", "wrong_series"),
                    json.keySet());
            json.asMap().forEach((key, value) -> {
                assertFalse(value.getAsJsonArray().isEmpty(), key);
                value.getAsJsonArray().forEach(line -> {
                    var object = line.getAsJsonObject();
                    // RCT 0.19.2 calls getTranslatable() even when the entry is a literal.
                    assertEquals(Set.of("translatable"), object.keySet(), key);
                    var text = object.get("translatable").getAsString();
                    assertFalse(text.isBlank(), key);
                    assertTrue(text.length() <= 200 && !text.contains("%"), key);
                    assertEquals(text, net.minecraft.network.chat.Component.translatable(text).getString(), key);
                });
            });
        }
    }
}
