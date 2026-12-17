package com.pedrodalben.bigminecraftaddons.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Missing optional providers do not make a valid template invalid, but must be discoverable. */
final class PhoneDiagnostics {
    private PhoneDiagnostics() {}

    static List<String> missing(PhoneTemplates.Snapshot snapshot, Set<String> values, Set<String> actions,
                                Set<String> formActions, Set<String> conditions, Predicate<String> commands) {
        var result = new ArrayList<String>();
        for (var page : snapshot.pages().values().stream().sorted(java.util.Comparator.comparing(PhoneTemplates.Template::id)).toList()) {
            if (page.accessWhen() != null && !conditions.contains(page.accessWhen())) {
                result.add(page.id() + ": condição de acesso não registrada: " + page.accessWhen());
            }
            for (var entry : page.elements()) {
                String context = page.id() + "/" + entry.id() + ": ";
                if (entry.binding() != null && !values.contains(entry.binding())) {
                    result.add(context + "fonte não registrada: " + entry.binding());
                }
                if (entry.action() != null && !actions.contains(entry.action()) && !formActions.contains(entry.action())) {
                    result.add(context + "ação não registrada: " + entry.action());
                }
                if (entry.visibleWhen() != null && !conditions.contains(entry.visibleWhen())) {
                    result.add(context + "condição não registrada: " + entry.visibleWhen());
                }
                if (entry.command() != null) {
                    String command = entry.command().strip();
                    if (command.startsWith("/")) command = command.substring(1);
                    String root = command.split("\\s+", 2)[0];
                    if (!commands.test(root)) result.add(context + "comando indisponível: " + root);
                }
            }
        }
        return List.copyOf(result);
    }
}
