package com.pedrodalben.bigminecraftaddons.wardrobe;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FittingRoomTest {
    private static final Map<String,String> SLOTS = Map.of(
        "head_rally", "head", "head_gala", "head", "mochila_raio", "mochila",
        "effects_raio", "effects_trail", "effects_brasa", "effects_aura");

    @Test void unownedOrForgedSelectionNeverEquips() {
        var room = FittingRoom.refresh(SLOTS, Set.of("wing_01", "head_fake"), Map.of("head", "head_gala"), "head_rally");
        assertTrue(room.owned().isEmpty());
        assertTrue(room.worn().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FittingRoom(SLOTS, Set.of(), Map.of("head","head_gala")));
    }

    @Test void exclusiveSlotsAndRemoval() {
        var room = FittingRoom.refresh(SLOTS, SLOTS.keySet(), Map.of(), "head_gala");
        for (var item : new String[]{"head_rally","mochila_raio","effects_raio","effects_brasa"})
            room = FittingRoom.refresh(SLOTS, SLOTS.keySet(), room.worn(), item);
        assertEquals(4, room.worn().size());
        assertEquals("head_rally", room.worn().get("head"));
        var removed = FittingRoom.refresh(SLOTS, SLOTS.keySet(), room.worn(), "head_rally");
        assertFalse(removed.worn().containsKey("head"));
        assertEquals(3, removed.worn().size());
    }

    @Test void refreshDropsRevokedReceiptAndWrongSlot() {
        var old = Map.of("head", "head_gala", "mochila", "effects_raio", "effects_aura", "effects_brasa");
        var room = FittingRoom.refresh(SLOTS, Set.of("effects_raio", "effects_brasa"), old, "");
        assertEquals(Map.of("effects_aura","effects_brasa"), room.worn());
        assertThrows(UnsupportedOperationException.class, () -> room.worn().clear());
    }

    @Test void savedPreferencesRequireCurrentReceiptsOnEveryRestore() {
        var saved = Map.of("head", "head_rally", "mochila", "mochila_raio");
        var verified = FittingRoom.refresh(SLOTS, Set.of("head_rally"), saved, "");
        assertEquals(Map.of("head", "head_rally"), verified.worn());
        assertTrue(FittingRoom.refresh(SLOTS, Set.of(), saved, "").worn().isEmpty());
        assertTrue(FittingRoom.refresh(SLOTS, SLOTS.keySet(), Map.of(), "").worn().isEmpty());
    }

    @Test void previewDoesNotChangePublicAppearanceOrExposeOtherSlots() {
        var id = java.util.UUID.randomUUID();
        var before = Map.of("head", "head_gala", "effects_aura", "effects_brasa");
        var room = FittingRoom.refresh(SLOTS, Set.copyOf(before.values()), before, "mochila_raio");
        assertEquals(new AppearanceFrame(id, "head_gala", ""), AppearanceFrame.from(id, room.worn()));
        assertEquals(AppearanceFrame.from(id, before), AppearanceFrame.from(id, room.worn()));
    }
}
