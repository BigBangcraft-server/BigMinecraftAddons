package com.pedrodalben.bigminecraftaddons.phone;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;

/** Bounded page strings can carry a Minecraft component for client-side translation. */
public final class PhoneText {
    private static final String PREFIX = "\u0002bma:";
    private static final String COMPRESSED = "\u0002bmaz:";
    private static final int MAX_COMPONENT_BYTES = 8192;

    private PhoneText() {}

    public static String encode(Component component, HolderLookup.Provider registries) {
        String json = Component.Serializer.toJson(component, registries);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_COMPONENT_BYTES) throw new IllegalArgumentException("component too large");
        String plain = PREFIX + json;
        try {
            var compressed = new ByteArrayOutputStream();
            try (var deflater = new DeflaterOutputStream(compressed)) {
                deflater.write(bytes);
            }
            String packed = COMPRESSED + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed.toByteArray());
            return packed.length() < plain.length() ? packed : plain;
        } catch (IOException error) {
            throw new IllegalArgumentException("component could not be encoded", error);
        }
    }

    public static String display(String text, HolderLookup.Provider registries) {
        if ((!text.startsWith(PREFIX) && !text.startsWith(COMPRESSED)) || registries == null) return text;
        try {
            String json;
            if (text.startsWith(COMPRESSED)) {
                byte[] compressed = Base64.getUrlDecoder().decode(text.substring(COMPRESSED.length()));
                try (var inflater = new InflaterInputStream(new ByteArrayInputStream(compressed))) {
                    byte[] bytes = inflater.readNBytes(MAX_COMPONENT_BYTES + 1);
                    if (bytes.length > MAX_COMPONENT_BYTES) return text;
                    json = new String(bytes, StandardCharsets.UTF_8);
                }
            } else {
                json = text.substring(PREFIX.length());
            }
            Component parsed = Component.Serializer.fromJson(json, registries);
            return parsed == null ? text : parsed.getString();
        } catch (RuntimeException | IOException invalid) {
            return text;
        }
    }
}
