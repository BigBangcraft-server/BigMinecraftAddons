package com.pedrodalben.bigminecraftaddons.client.screen;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VipDisplayPolicyTest {
    @Test void repliesCarryOnlyTheOpaqueButtonAndOptionalSealedContact() {
        var button = java.util.UUID.randomUUID().toString();
        assertEquals(button, VipDisplayPolicy.reply(button, ""));
        assertEquals(button + ":sealed", VipDisplayPolicy.reply(button, "sealed"));
    }

    @Test void zoomIsAnIntegerMultipleOfTheBitmap() {
        assertEquals(640,VipDisplayPolicy.zoomPixels(1280,720));
        assertEquals(1024,VipDisplayPolicy.zoomPixels(1920,1080));
        assertEquals(256,VipDisplayPolicy.zoomPixels(320,480));
    }

    @Test void onlyOpensOfficialDestinations() {
        String link="https://www.mercadopago.com.br/checkout/v1/redirect?pref_id=123-abc";
        assertEquals(link, VipDisplayPolicy.checkedUrl(link).toString());
        assertDoesNotThrow(() -> VipDisplayPolicy.checkedUrl("https://bigbangcraft.com.br/termos-de-uso"));
        for (String invalid : List.of(link.replace("https","http"), link+"#fragment",link+"&next=elsewhere",
                link.replace(".br/",".br.example/"), link.replace(".br/",".br:443/"),
                link.replace("www.","other@www."), "https://bigbangcraft.com.br/termos-de-uso?next=x",
                "file:///tmp/a","https://bigbangcraft.com.br/admin"))
            assertThrows(IllegalArgumentException.class, () -> VipDisplayPolicy.checkedUrl(invalid));
    }
}
