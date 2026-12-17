package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.DeflaterOutputStream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class PhoneTextTest {
    @Test void roundTripsTranslatableComponentsAndArguments() {
        var component = Component.translatableWithFallback("phone.test.missing", "Olá, %s", Component.literal("Treinador"));
        String encoded = PhoneText.encode(component, RegistryAccess.EMPTY);
        var page = new PhonePage(encoded, PhonePage.Orientation.PORTRAIT, java.util.List.of());
        assertEquals("Olá, Treinador", PhoneText.display(PhonePage.fromJson(page.toJson()).title(), RegistryAccess.EMPTY));
    }

    @Test void keepsOrdinaryOrMalformedTextSafe() {
        assertEquals("Saldo", PhoneText.display("Saldo", RegistryAccess.EMPTY));
        String malformed = "\u0002bma:{";
        assertEquals(malformed, PhoneText.display(malformed, RegistryAccess.EMPTY));
        String malformedCompressed = "\u0002bmaz:invalid";
        assertEquals(malformedCompressed, PhoneText.display(malformedCompressed, RegistryAccess.EMPTY));
    }

    @Test void compressesLongDescriptionsWithoutLosingTheirContents() {
        var component = Component.empty();
        for (int i = 0; i < 8; i++) component.append(Component.literal("Progresso da recompensa • "));
        String encoded = PhoneText.encode(component, RegistryAccess.EMPTY);
        var element = PhonePage.Element.value("reward", "Recompensa", encoded, "minecraft:book");
        assertEquals(component.getString(), PhoneText.display(element.value(), RegistryAccess.EMPTY));
    }

    @Test void rejectsCompressedComponentsThatExpandPastTheLimit() throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var deflater = new DeflaterOutputStream(bytes)) {
            deflater.write("x".repeat(8193).getBytes(StandardCharsets.UTF_8));
        }
        String oversized = "\u0002bmaz:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
        assertEquals(oversized, PhoneText.display(oversized, RegistryAccess.EMPTY));
    }
}
