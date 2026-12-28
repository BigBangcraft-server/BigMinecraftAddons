package com.pedrodalben.bigminecraftaddons.item;

import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;

final class MysteryLoot {
    // Permanent meaning of mystery_roll 0..3, including boxes stored before this release.
    static final MysteryLoot LEGACY = new MysteryLoot(List.of(
            new Entry("cobblemon:great_ball", 6, 50),
            new Entry("cobblemon:ultra_ball", 4, 30),
            new Entry("minecraft:emerald", 3, 15),
            new Entry("bigminecraftaddons:raid_key_2", 1, 5)));
    record Entry(String item, int count, int weight) {}
    final List<Entry> entries;
    final int total;

    private MysteryLoot(List<Entry> entries) {
        this.entries = List.copyOf(entries);
        int sum = 0;
        for (Entry entry : entries) sum = Math.addExact(sum, entry.weight);
        total = sum;
    }

    Entry draw(RandomSource random) {
        return pick(random.nextInt(total));
    }
    // If the reward is exactly representable by an old index, keep the old on-disk format.
    static int legacyIndex(Entry entry) {
        for (int i = 0; i < LEGACY.entries.size(); i++) {
            var old = LEGACY.entries.get(i);
            if (old.count == entry.count && old.item.equals(entry.item)) return i;
        }
        return -1;
    }

    Entry pick(int roll) {
        if (roll < 0 || roll >= total) throw new IllegalArgumentException("Sorteio fora da tabela");
        for (var entry : entries) {
            if (roll < entry.weight) return entry;
            roll -= entry.weight;
        }
        throw new IllegalStateException();
    }

    static int limit(ResourceLocation id) {
        if (!BuiltInRegistries.ITEM.containsKey(id)) return 0;
        var item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? 0 : item.getDefaultMaxStackSize();
    }

    static MysteryLoot read(Path file, boolean startup) throws IOException {
        if (startup && Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, defaults(), StandardOpenOption.CREATE_NEW);
        }
        if (Files.size(file) > 65536) throw new IOException("limite de 64 KiB");
        return parse(Files.readString(file), MysteryLoot::limit);
    }

    static String defaults() {
        return new GsonBuilder().setPrettyPrinting().create().toJson(LEGACY.entries) + "\n";
    }

    static MysteryLoot parse(String json, ToIntFunction<ResourceLocation> limit) throws IOException {
        var entries = new ArrayList<Entry>();
        try (var in = new JsonReader(new StringReader(json))) {
            in.beginArray();
            while (in.hasNext()) {
                in.beginObject();
                var fields = new HashSet<String>();
                String item = null;
                int count = 0, weight = 0;
                while (in.hasNext()) {
                    String field = in.nextName();
                    if (!fields.add(field)) throw invalid(in, "campo duplicado");
                    switch (field) {
                        case "item" -> {
                            if (in.peek() != JsonToken.STRING) throw invalid(in, "esperado namespace:item");
                            item = in.nextString();
                        }
                        case "count" -> count = positive(in);
                        case "weight" -> weight = positive(in);
                        default -> throw invalid(in, "campo desconhecido");
                    }
                }
                if (item == null || count == 0 || weight == 0) throw invalid(in, "exigidos item, count e weight");
                var id = ResourceLocation.tryParse(item);
                if (id == null || !id.toString().equals(item)) throw invalid(in, "ID inválido " + item);
                int max = limit.applyAsInt(id);
                if (max < 1) throw invalid(in, "item ausente ou ar " + item);
                if (count > max) throw invalid(in, "count acima de " + max + " para " + item);
                entries.add(new Entry(item, count, weight));
                in.endObject();
            }
            in.endArray();
            if (entries.isEmpty() || in.peek() != JsonToken.END_DOCUMENT) throw invalid(in, "esperada lista não vazia");
        }
        try {
            return new MysteryLoot(entries);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Soma de weight acima de 2147483647");
        }
    }

    private static int positive(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NUMBER) {
            String value = in.nextString();
            if (value.matches("[1-9][0-9]{0,9}") && Long.parseLong(value) <= Integer.MAX_VALUE)
                return Integer.parseInt(value);
        }
        throw invalid(in, "esperado inteiro positivo até 2147483647");
    }

    private static IllegalArgumentException invalid(JsonReader in, String message) {
        return new IllegalArgumentException(in.getPath() + " — " + message);
    }
}
