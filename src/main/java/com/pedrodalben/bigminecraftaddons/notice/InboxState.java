package com.pedrodalben.bigminecraftaddons.notice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.StringRepresentable;

record InboxState(List<Notice> items, Map<Category, Delivery> preferences) {
    static final int MAX_ITEMS = 40;
    static final InboxState EMPTY = new InboxState(List.of(), Map.of());
    static final Codec<InboxState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Notice.CODEC.listOf(0, MAX_ITEMS).optionalFieldOf("items", List.of()).forGetter(InboxState::items),
            Codec.unboundedMap(StringRepresentable.fromEnum(Category::values),
                            StringRepresentable.fromEnum(Delivery::values))
                    .optionalFieldOf("preferences", Map.of()).forGetter(InboxState::preferences)
    ).apply(instance, InboxState::new));

    InboxState {
        items = List.copyOf(items);
        preferences = Map.copyOf(preferences);
    }

    enum Category implements StringRepresentable {
        MISSION, REWARD, MARKET, GROUP, EVENT, GYM, ACHIEVEMENT, TOURNAMENT;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum Delivery implements StringRepresentable {
        SILENT, ACTION_BAR, OFF;

        @Override public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        Delivery next() {
            return switch (this) {
                case SILENT -> ACTION_BAR;
                case ACTION_BAR -> OFF;
                case OFF -> SILENT;
            };
        }
    }

    record Notice(String id, Category category, long createdAt, String text, boolean read) {
        private static final java.util.regex.Pattern ID_PATTERN = java.util.regex.Pattern.compile("[a-zA-Z0-9_:/.-]{1,120}");
        private static final Codec<String> ID = Codec.STRING.validate(value ->
                validId(value) ? DataResult.success(value) : DataResult.error(() -> "Invalid notice ID"));

        private static boolean validId(String id) {
            return id != null && ID_PATTERN.matcher(id).matches();
        }
        private static final Codec<String> TEXT = Codec.STRING.validate(value ->
                !value.isBlank() && value.length() <= 200 && value.chars().noneMatch(Character::isISOControl)
                        ? DataResult.success(value) : DataResult.error(() -> "Invalid notice text"));

        static final Codec<Notice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ID.fieldOf("id").forGetter(Notice::id),
                StringRepresentable.fromEnum(Category::values).fieldOf("category").forGetter(Notice::category),
                Codec.LONG.fieldOf("created_at").forGetter(Notice::createdAt),
                TEXT.fieldOf("text").forGetter(Notice::text),
                Codec.BOOL.optionalFieldOf("read", false).forGetter(Notice::read)
        ).apply(instance, Notice::new));

        static Notice of(String id, Category category, long createdAt, String text) {
            if (!validId(id) || category == null || text == null) return null;
            StringBuilder literal = new StringBuilder();
            text.codePoints().filter(code -> !Character.isISOControl(code)).limit(200).forEach(literal::appendCodePoint);
            String normalized = literal.toString();
            if (normalized.length() > 200) normalized = normalized.substring(0, 200);
            if (!normalized.isEmpty() && Character.isHighSurrogate(normalized.charAt(normalized.length() - 1))) {
                normalized = normalized.substring(0, normalized.length() - 1);
            }
            return normalized.isBlank() ? null : new Notice(id, category, createdAt, normalized, false);
        }

        Notice seen() {
            return read ? this : new Notice(id, category, createdAt, text, true);
        }
    }

    Delivery delivery(Category category) {
        return preferences.getOrDefault(category, Delivery.SILENT);
    }

    InboxState set(Category category, Delivery delivery) {
        var next = new EnumMap<Category, Delivery>(Category.class);
        next.putAll(preferences);
        next.put(category, delivery);
        return new InboxState(items, next);
    }

    InboxState post(Notice notice) {
        if (notice == null || delivery(notice.category()) == Delivery.OFF
                || items.stream().anyMatch(existing -> existing.category() == notice.category()
                        && existing.id().equals(notice.id()))) return this;
        var next = new ArrayList<Notice>(Math.min(items.size() + 1, MAX_ITEMS));
        next.add(notice);
        next.addAll(items.subList(0, Math.min(MAX_ITEMS - 1, items.size())));
        return new InboxState(next, preferences);
    }

    InboxState mark(Category category, String id) {
        var next = items.stream().map(item -> item.category() == category && item.id().equals(id) ? item.seen() : item).toList();
        return next.equals(items) ? this : new InboxState(next, preferences);
    }
}
