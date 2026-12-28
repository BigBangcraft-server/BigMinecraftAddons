package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class PhoneTemplatesTest {
    @Test void portoServicesHaveExplanationsAndWorkingDestinations() throws Exception {
        try (var stream = getClass().getResourceAsStream("/porto/phone.json")) {
            assertNotNull(stream);
            var templates = PhoneTemplates.parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            var home = templates.get("bigminecraftaddons:home");
            var buttons = home.elements().stream().filter(e -> e.kind() == PhonePage.Kind.BUTTON).toList();
            assertEquals(16, buttons.size());
            assertEquals("skills", buttons.stream().filter(b -> b.id().equals("skills")).findFirst().orElseThrow().command());
            assertTrue(buttons.stream().anyMatch(e -> e.id().equals("shop")));
            assertTrue(buttons.stream().anyMatch(e -> e.id().equals("pokemarket")));
            assertFalse(buttons.stream().anyMatch(e -> e.id().equals("choose_favorite")));
            for (var button : buttons) {
                if (button.id().equals("skills")) continue; // Opens the guide and progress directly.
                var page = templates.get(button.page());
                assertNotNull(page, button.id());
                assertTrue(page.elements().stream().anyMatch(e -> e.kind() == PhonePage.Kind.TEXT && !e.value().isBlank()), button.id());
                assertTrue(page.elements().stream().anyMatch(e -> e.id().equals("open") && (e.command() != null || e.action() != null)), button.id());
            }
            assertEquals("warp dungeon", templates.get("bigminecraftaddons:info_dungeon").elements().stream()
                    .filter(e -> e.id().equals("travel")).findFirst().orElseThrow().command());
        }
    }

    @Test void bundledTemplateLoadsOnServer() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/bigminecraftaddons/phone/default.json")) {
            assertNotNull(stream);
            var templates = PhoneTemplates.parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("Celular do Treinador", templates.get("bigminecraftaddons:home").title());
        }
    }

    @Test void rejectsUnknownPageTargetsAndCommandsWithNewlines() {
        String template = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"PORTRAIT",
              "elements":[{"id":"go","kind":"BUTTON","label":"Go",%s}]}]}
            """;
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(template.formatted("\"page\":\"missing:page\"")));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(template.formatted("\"command\":\"spawn\\nstop\"")));
    }

    @Test void rejectsMissingFields() {
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse("{\"schema\":1,\"pages\":[{\"id\":\"bigminecraftaddons:home\"}]}"));
    }

    @Test void validatesServerTheme() {
        String template = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "theme":{"shell":"%s","wallpaper":"server:textures/gui/wallpaper.png"},"elements":[]}]}
            """;
        var theme = PhoneTemplates.parse(template.formatted("#FF0022")).get("bigminecraftaddons:home").theme();
        assertEquals("#FF0022", theme.shell());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(template.formatted("vermelho")));
    }

    @Test void readsGlobalThemeWithDefaultsForMissingFields() {
        String file = """
            {"schema":1,"theme":{"shell":"#123456"},"pages":[{"id":"bigminecraftaddons:home",
              "title":"Home","orientation":"portrait","elements":[]}]}
            """;
        var snapshot = PhoneTemplates.parseSnapshot(file);
        assertEquals("#123456", snapshot.theme().shell());
        assertEquals(PhonePage.Theme.defaults().accent(), snapshot.theme().accent());
        assertNull(snapshot.pages().get("bigminecraftaddons:home").theme());
    }

    @Test void serverCanConfigureGridWithoutLosingCellOrder() {
        String template = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Bingo","orientation":"portrait",
              "gridColumns":2,"elements":[
                {"id":"a1","kind":"grid_cell","label":"Capturar","value":"1/3","icon":"minecraft:compass"},
                {"id":"a2","kind":"grid_cell","label":"Minerar","value":"2/2","icon":"minecraft:lime_dye"}]}]}
            """;
        var page = PhoneTemplates.parse(template).get("bigminecraftaddons:home");
        assertEquals(2, page.gridColumns());
        assertEquals("a2", page.elements().get(1).id());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(template.replace("\"gridColumns\":2", "\"gridColumns\":0")));
    }

    @Test void pokemonCanBindAValueAndOneServerAction() {
        String file = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "elements":[{"id":"favorite","kind":"pokemon","label":"Favorito",
              "binding":"bigminecraftaddons:favorite","action":"bigminecraftaddons:choose_favorite"}]}]}
            """;
        assertEquals("bigminecraftaddons:choose_favorite",
                PhoneTemplates.parse(file).get("bigminecraftaddons:home").elements().getFirst().action());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace(
                "\"action\":\"bigminecraftaddons:choose_favorite\"",
                "\"action\":\"bigminecraftaddons:choose_favorite\",\"command\":\"perfil\"")));
    }

    @Test void dashboardLayoutIsExplicitAndUnknownLayoutsAreRejected() {
        String file = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home",
            "orientation":"portrait","layout":"dashboard","elements":[]}]}
            """;
        assertEquals(PhonePage.Layout.DASHBOARD, PhoneTemplates.parse(file).get("bigminecraftaddons:home").layout());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace("dashboard", "unknown")));
    }

    @Test void pagesInSeparateFilesResolveTogetherAndRejectAmbiguousOrBrokenSnapshots() {
        String home = """
            {"schema":1,"theme":{"shell":"#AA1122"},"pages":[{"id":"bigminecraftaddons:home",
              "title":"Home","orientation":"portrait","elements":[
                {"id":"shop","kind":"button","label":"Loja","page":"shop:catalog"}]}]}
            """;
        String shop = """
            {"schema":1,"pages":[{"id":"shop:catalog","title":"Loja","orientation":"portrait",
              "elements":[{"id":"back","kind":"button","label":"Voltar","page":"bigminecraftaddons:home"}]}]}
            """;
        var main = new PhoneTemplates.Source("phone.json", home);
        var extra = new PhoneTemplates.Source("phone/pages/shop/catalog.json", shop);
        var snapshot = PhoneTemplates.parseSources(List.of(main, extra));
        assertEquals(2, snapshot.pages().size());
        assertEquals("#AA1122", snapshot.theme().shell());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parseSources(List.of(main)));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parseSources(List.of(main, extra, extra)));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parseSources(List.of(main,
                new PhoneTemplates.Source("broken.json", shop.replace("bigminecraftaddons:home", "missing:page")))));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parseSources(List.of(main,
                new PhoneTemplates.Source("wrong-theme.json", shop.replace("\"schema\":1", "\"schema\":1,\"theme\":{}")))));
    }

    @Test void conditionalComponentsRequireAValidServerConditionIdentifier() {
        String file = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "elements":[{"id":"admin","kind":"button","label":"Admin",
                "page":"bigminecraftaddons:home","visibleWhen":"bigminecraftaddons:operator"}]}]}
            """;
        assertEquals("bigminecraftaddons:operator", PhoneTemplates.parse(file)
                .get("bigminecraftaddons:home").elements().getFirst().visibleWhen());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace(
                "bigminecraftaddons:operator", "missing_namespace")));
    }

    @Test void pagesCanDeclareAValidatedAccessCondition() {
        String file = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "accessWhen":"bigminecraftaddons:operator","elements":[]}]}
            """;
        assertEquals("bigminecraftaddons:operator", PhoneTemplates.parse(file)
                .get("bigminecraftaddons:home").accessWhen());
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace(
                "bigminecraftaddons:operator", "missing_namespace")));
    }

    @Test void rejectsMisspelledPropertiesAndCoercedTypes() {
        String file = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "elements":[{"id":"admin","kind":"button","label":"Admin",
                "page":"bigminecraftaddons:home","visibleWhen":"bigminecraftaddons:operator"}]}]}
            """;
        var typo = assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace("visibleWhen", "visbleWhen")));
        assertTrue(typo.getMessage().contains("visbleWhen"));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace("\"label\":\"Admin\"", "\"label\":42")));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace("\"orientation\":\"portrait\"",
                "\"orientation\":\"portrait\",\"gridColumns\":2.5")));
        assertThrows(IllegalArgumentException.class, () -> PhoneTemplates.parse(file.replace("\"schema\":1", "\"schema\":\"1\"")));
    }
}
