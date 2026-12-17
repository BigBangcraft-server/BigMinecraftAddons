package com.pedrodalben.bigminecraftaddons.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Converts optional integration data without silently dropping cards or action IDs. */
final class PhoneCards {
    private PhoneCards() {}

    static PhonePage page(String title, List<Map<String, String>> cards, Set<String> actions) {
        return page(title, cards, actions, PhonePage.Theme.defaults());
    }

    static PhonePage page(String title, List<Map<String, String>> cards, Set<String> actions, PhonePage.Theme theme) {
        Objects.requireNonNull(cards);
        Objects.requireNonNull(actions);
        var elements = new ArrayList<PhonePage.Element>();
        for (var card : cards) {
            String id = Objects.requireNonNull(card.get("id"));
            String label = Objects.requireNonNull(card.get("label"));
            String description = card.getOrDefault("description", "");
            String icon = card.getOrDefault("icon", "");
            var kind = actions.contains(id) ? PhonePage.Kind.BUTTON : PhonePage.Kind.VALUE;
            elements.add(new PhonePage.Element(id, kind, label, description, icon));
        }
        var page = new PhonePage(title, PhonePage.Orientation.PORTRAIT, elements, theme);
        var displayedActions = new java.util.HashSet<String>();
        for (var element : elements) {
            if (element.kind() == PhonePage.Kind.BUTTON) displayedActions.add(element.id());
        }
        if (!displayedActions.equals(actions)) throw new IllegalArgumentException("action has no card");
        return page;
    }
}
