package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PhonePageTest {
    @Test void roundTripsServerAuthoredValuesAndButtons() {
        var page = new PhonePage("Banco", PhonePage.Orientation.PORTRAIT, List.of(
                PhonePage.Element.value("balance", "Saldo", "100.25", "minecraft:gold_ingot"),
                PhonePage.Element.button("history", "Histórico", "minecraft:book")));
        assertEquals(page, PhonePage.fromJson(page.toJson()));
    }

    @Test void rejectsDuplicateIdentifiersAndOversizedContent() {
        var button = PhonePage.Element.button("history", "Histórico", "");
        assertThrows(IllegalArgumentException.class, () -> new PhonePage("Banco", PhonePage.Orientation.PORTRAIT, List.of(button, button)));
        assertThrows(IllegalArgumentException.class, () -> PhonePage.fromJson("x".repeat(PhonePage.MAX_JSON_LENGTH + 1)));
        assertThrows(IllegalArgumentException.class, () -> PhonePage.Element.button("../../command", "bad", ""));
    }

    @Test void rejectsMalformedOrIncompletePayloads() {
        assertThrows(IllegalArgumentException.class, () -> PhonePage.fromJson("{"));
        assertThrows(IllegalArgumentException.class, () -> PhonePage.fromJson("{\"title\":\"Banco\"}"));
    }

    @Test void validatesThemeAndKeepsOlderPagesCompatible() {
        var old = PhonePage.fromJson("{\"title\":\"Banco\",\"orientation\":\"portrait\",\"elements\":[]}");
        assertEquals(PhonePage.Theme.defaults(), old.theme());
        var theme = new PhonePage.Theme("#aBc123", null, null, "#00ffff", null, null, null,
                "example:textures/gui/wallpaper.png");
        var page = new PhonePage("Tema", PhonePage.Orientation.PORTRAIT, List.of(), theme);
        assertEquals(page, PhonePage.fromJson(page.toJson()));
        assertThrows(IllegalArgumentException.class, () -> new PhonePage.Theme("red", null, null, null, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new PhonePage.Theme(null, null, null, null, null, null, null,
                "example:../../outside.png"));
    }

    @Test void gridCellsPreserveOrderAndRequireSupportedColumnCount() {
        var cells = List.of(PhonePage.Element.gridCell("a1", "Capturar", "1/3", "minecraft:compass"),
                PhonePage.Element.gridCell("a2", "Minerar", "2/2", "minecraft:lime_dye"));
        var page = new PhonePage("Bingo", PhonePage.Orientation.PORTRAIT, cells, PhonePage.Theme.defaults(), 2);
        assertEquals(page, PhonePage.fromJson(page.toJson()));
        assertEquals("a2", PhonePage.fromJson(page.toJson()).elements().get(1).id());
        assertThrows(IllegalArgumentException.class,
                () -> new PhonePage("Bingo", PhonePage.Orientation.PORTRAIT, cells));
        assertThrows(IllegalArgumentException.class,
                () -> new PhonePage("Bingo", PhonePage.Orientation.PORTRAIT, cells, PhonePage.Theme.defaults(), 6));
    }

    @Test void pokemonPortraitsCanCarryAValidatedAction() {
        var portrait = PhonePage.Element.pokemonButton("favorite", "Favorito", "cobblemon:eevee");
        var page = new PhonePage("Home", PhonePage.Orientation.PORTRAIT, List.of(portrait));
        assertTrue(PhonePage.fromJson(page.toJson()).elements().getFirst().hasAction());
        assertFalse(PhonePage.Element.pokemon("favorite", "Favorito", "").hasAction());
        assertThrows(IllegalArgumentException.class,
                () -> new PhonePage.Element("value", PhonePage.Kind.VALUE, "Saldo", "0", "", true));
    }
}
