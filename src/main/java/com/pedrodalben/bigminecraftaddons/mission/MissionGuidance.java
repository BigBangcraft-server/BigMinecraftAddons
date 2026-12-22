package com.pedrodalben.bigminecraftaddons.mission;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Prêmios lists all pending items, even before the first visit to Hoje (contracts tutorial). */
public final class MissionGuidance {
    private MissionGuidance() {}

    public static final String CLAIM = "/jornada → Prêmios → Resgatar";
    public static final String STORED = "/jornada → Prêmios → Retirar";
    private static final Pattern OLD_CLAIM = Pattern.compile(
            "(?:(?:B|Celular) → (?:Diárias|Hoje|Jornada|Pokémon|Desafios|Prêmios)|/jornada → Hoje) → Resgatar");
    private static final Pattern OLD_REWARD = Pattern.compile("Resgate em (?:(?:B|Celular) → Prêmios|Prêmios|B)\\.");

    private static final Pattern PRESENTATION_ROUTE = Pattern.compile(
            "/jornada → (?:Prêmios(?: → (?:Resgatar|Retirar))?|Hoje|Desafios)");

    public static String presentRoutes(String text, String claim, String stored, String campaign) {
        return PRESENTATION_ROUTE.matcher(text).replaceAll(match -> Matcher.quoteReplacement(switch (match.group()) {
            case STORED -> stored;
            case "/jornada → Hoje" -> campaign.equals("/jornada") ? campaign : campaign + " → Hoje";
            case "/jornada → Desafios" -> campaign.equals("/jornada") ? campaign : campaign + " → Desafios";
            default -> claim;
        }));
    }

    public static boolean automatic(String id, boolean daily) {
        return !daily && (PortoJourney.victory(id) || PortoJourney.visit(id));
    }

    public static String claim(String id, boolean daily) {
        return automatic(id, daily) ? STORED : CLAIM;
    }

    public static String completion(String title, boolean daily, boolean league) {
        return (daily ? "Diária concluída • " : "Objetivo concluído • ") + title + "\n"
                + (league ? "Após a Liga, use " : "") + CLAIM;
    }

    public static String hint(MissionPackets.Entry entry) {
        return hint(entry.id(), entry.daily(), entry.hint());
    }

    static String hint(String id, boolean daily, String text) {
        String hint = directions(text);
        return automatic(id, daily) ? hint.replace(CLAIM, STORED) : hint;
    }

    // The board has a byte budget. Expand short catalog hints and old saved daily snapshots
    // only for display. Never rewrite player data, the wire field or unrelated key bindings.
    static String legacyHint(String text) {
        var hint = OLD_CLAIM.matcher(text).replaceAll("/jornada → Prêmios")
                .replace("Resgate em B.", "Use /jornada.")
                .replace("B → Prêmios", "/jornada → Prêmios");
        // The legacy catalog can already be close to the board's payload limit.
        return hint.getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                <= text.getBytes(java.nio.charset.StandardCharsets.UTF_8).length ? hint : text;
    }

    static String directions(String text) {
        String hint = OLD_CLAIM.matcher(text).replaceAll(CLAIM)
                .replace("Abra Resgate em", "Resgate em")
                .replace("Entre na raid e Resgate em", "Entre na raid. Resgate em")
                .replace("para acompanhar cada meta e clicar em §aResgatar§f quando terminar.",
                        "para acompanhar cada meta. Ao terminar, use §a" + CLAIM + "§f.");
        return OLD_REWARD.matcher(hint).replaceAll("Use " + CLAIM + ".")
                .replace(", Use /jornada", ", use /jornada")
                .replace("Resgate em Hoje", "Use " + CLAIM)
                .replace("Resgate em Prêmios antes", "Use " + CLAIM + " antes")
                .replace("Resgate em Prêmios ao sair", "Use " + CLAIM + " ao sair")
                .replace("Vá a Desafios → Resgatar", "Use " + CLAIM)
                .replace("B → Diárias", "/jornada → Hoje")
                .replace("B → Hoje", "/jornada → Hoje")
                .replace("Celular → Hoje", "/jornada → Hoje")
                .replace("B → Desafios.", "/jornada → Desafios.")
                .replace("Celular → Desafios.", "/jornada → Desafios.")
                .replace("B → Prêmios", "/jornada → Prêmios")
                .replace("Celular → Prêmios", "/jornada → Prêmios")
                .replace("a Central com B", "/jornada")
                .replace("B → Jornada", "/jornada");
    }
}
