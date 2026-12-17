package com.pedrodalben.bigminecraftaddons.client.screen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VipPresentationTest {
    private static final String PAGE = """
            {"schema":1,"title":"Central VIP","icon":"minecraft:book","theme":"classic","accent":"#ABCDEF",
             "groups":[{"heading":"Planos","columns":3,"slots":[11,10,9]}],
             "labels":{"back":"Voltar","central":"Início","close":"Fechar"}}""";

    @Test void showsServerOrderAndTextAsLiterals() {
        var view = VipPresentation.parse(PAGE);
        assertEquals(java.util.List.of(11,10,9), view.groups().getFirst().slots());
        assertEquals("Início", view.labels().get("central"));
        assertEquals(0xFFABCDEF, view.accent());
    }

    @Test void onlyAcceptsKnownBoundedPresentationFields() {
        for (String invalid : new String[] {
                PAGE.replace("11,10,9","11,11,9"), PAGE.replace("11,10,9","54"),
                PAGE.replace("\"columns\":3", "\"columns\":5"), PAGE.replace("\"schema\":1", "\"schema\":2"),
                PAGE.replace("\"Planos\"", "{\"translate\":\"x\"}"), PAGE.replace("Planos", "§e"),
                PAGE.replace("Planos", "a".repeat(8192)), PAGE.replace("classic","custom"),
                PAGE.replace("\"slots\"", "\"command\":\"example\",\"slots\""),
                PAGE.replace("\"slots\"", "\"url\":\"example\",\"slots\"") })
            assertThrows(RuntimeException.class, () -> VipPresentation.parse(invalid));
    }

    @Test void tabDoesNotCarryActionOrResourcePath() {
        var tab = "{\"label\":\"VIPs\",\"index\":1,\"icon\":\"minecraft:book\"}";
        assertEquals(1, VipPresentation.tab(tab).index());
        assertThrows(RuntimeException.class, () -> VipPresentation.tab(tab.replace(":1",":32")));
        assertThrows(RuntimeException.class, () -> VipPresentation.tab(tab.replace("minecraft:book","file:///tmp")));
        assertThrows(RuntimeException.class, () -> VipPresentation.tab(tab.replace("index","command")));
    }

    @Test void backAndPageControlsMustMatchTheProtectedView() {
        var view = new com.google.gson.JsonObject();
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verifyNavigation(view,53,false));
        view.addProperty("back",53);
        view.addProperty("pagination",false);
        VipPresentation.verifyNavigation(view,53,false);
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verifyNavigation(view,20,false));
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verifyNavigation(view,53,true));
    }

    @Test void privateButtonAndPaymentDataRequireTheSamePageTitleAndLayout() throws Exception {
        String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(("easyvip:pix\nPagamento Pix\n" + PAGE).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        VipPresentation.verify("easyvip:pix","Pagamento Pix",PAGE,digest);
        String trainer = PAGE.replace("classic", "trainer");
        assertEquals("trainer", VipPresentation.parse(trainer).theme());
        assertThrows(IllegalArgumentException.class,
                () -> VipPresentation.verify("easyvip:pix", "Pagamento Pix", trainer, digest));
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verify("easyvip:link","Pagamento Pix",PAGE,digest));
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verify("easyvip:pix","Alterado",PAGE,digest));
        assertThrows(IllegalArgumentException.class, () -> VipPresentation.verify("easyvip:pix","Pagamento Pix",PAGE + " ",digest));
    }
}
