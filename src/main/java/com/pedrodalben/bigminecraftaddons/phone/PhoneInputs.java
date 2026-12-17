package com.pedrodalben.bigminecraftaddons.phone;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Restricts submitted fields to the currently visible, server-authored inputs. */
final class PhoneInputs {
    static final int MAX_JSON_LENGTH = 8192;
    private PhoneInputs() {}

    static Map<String, String> parse(String json, PhonePage page) {
        if (json == null || json.length() > MAX_JSON_LENGTH) throw new IllegalArgumentException("invalid inputs");
        Set<String> permitted = page.elements().stream().filter(element -> element.kind() == PhonePage.Kind.INPUT)
                .map(PhonePage.Element::id).collect(Collectors.toUnmodifiableSet());
        try {
            JsonObject object = JsonParser.parseString(json).getAsJsonObject();
            if (object.size() > permitted.size()) throw new IllegalArgumentException("too many inputs");
            var values = new HashMap<String, String>();
            for (var entry : object.entrySet()) {
                if (!permitted.contains(entry.getKey()) || !entry.getValue().isJsonPrimitive()
                        || !entry.getValue().getAsJsonPrimitive().isString()) throw new IllegalArgumentException("invalid input");
                String value = entry.getValue().getAsString();
                if (value.length() > 64 || value.chars().anyMatch(Character::isISOControl)) {
                    throw new IllegalArgumentException("invalid input value");
                }
                values.put(entry.getKey(), value);
            }
            return Map.copyOf(values);
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("invalid inputs", error);
        }
    }
}
