package com.pedrodalben.bigminecraftaddons.client.mission;

import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Board;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Entry;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import java.util.ArrayList;
import java.util.List;

/** Derives one campaign slot from the authoritative board. Never persist this slot as a manual pin. */
public final class CampaignGuide {
    private String current = "";
    private boolean paused;
    private String manual = "";
    private String fieldChoice = "";

    public static boolean done(Board board, String id) {
        return board.missions().stream().anyMatch(e -> !e.daily() && e.id().equals(id)
                && (e.claimed() || e.progress() >= e.goal()));
    }

    public static boolean licensed(Board board) { return done(board,"licenca_porto"); }

    public static String chapter(Board board) {
        if (done(board,"rota_54")) return "Depois da Liga";
        if (done(board,"rota_49")) return "A Liga";
        if (done(board,"rota_34")) return "Guardiões das Ruínas";
        if (done(board,"insignia_sombrio")) return "Seu ginásio";
        if (done(board,"rota_18")) return "De volta aos líderes";
        if (licensed(board)) return "Estradas abertas";
        return done(board,"treino_lago") ? "Duas insígnias" : "Primeiros passos";
    }

    public static boolean story(Entry entry) {
        return !entry.daily() && !entry.id().startsWith("preparo_") && (entry.group().equals("intro") || entry.group().equals("league")
                || entry.id().equals("revanche_final"));
    }

    public static boolean pending(Entry entry) {
        return !entry.claimed() && !entry.reading() && entry.lock().isEmpty() && entry.progress() < entry.goal();
    }

    public static boolean onboard(Entry entry) {
        return entry.group().equals("intro") && switch (entry.id()) {
            case "visita_inicial", "boas_vindas", "parceiro" -> true;
            default -> entry.id().startsWith("porto_");
        };
    }

    public static boolean managedByCard(Board board, Entry entry) {
        return licensed(board) && !entry.daily()
                && com.pedrodalben.bigminecraftaddons.mission.PortoJourney.victory(entry.id());
    }

    public static Entry objective(Board board) {
        var trail = MissionClient.trail();
        return objective(board, trail == null ? "" : trail.objective());
    }

    // First-clear receipts stay permanent. A failed League run may point back to
    // an opponent who was already defeated and rewarded in a previous attempt.
    static Entry objective(Board board, String attempt) {
        if (licensed(board)) return null;
        if (attempt.matches("rota_5[0-4]")) {
            for (var e : board.missions()) {
                if (e.id().equals(attempt) && story(e) && e.progress() >= e.goal()) {
                    return new Entry(e.id(),false,"Revanche · "+e.title(),e.goal(),0,e.rewardItem(),
                            e.rewardCount(),false,e.group(),"Vença novamente para avançar na tentativa atual. A recompensa da primeira vitória não se repete.","");
                }
            }
        }
        // A full inventory leaves the introductory handout available for manual collection.
        for (var entry : board.missions()) {
            if (story(entry) && (pending(entry) || onboard(entry) && entry.canClaim())) return entry;
        }
        return null;
    }

    public static boolean supported(Board board) {
        return board.missions().stream().anyMatch(e -> e.id().equals("porto_p01") && story(e));
    }

    static ObjectivePins clean(ObjectivePins pins, Board board, boolean expired) {
        var retained = pins.retain(board, expired);
        if (retained.pins().isEmpty() || !supported(board)) return retained;
        for (var e : board.missions()) {
            boolean visit=com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(e.id());
            if (!managedByCard(board,e) && e.lock().isEmpty()
                    && (story(e) ? licensed(board) && pending(e) : !visit || pending(e))) continue;
            var pin = ObjectivePins.Pin.of(e, board.day());
            if (retained.pins().contains(pin)) retained = retained.toggle(pin);
        }
        return retained;
    }

    static boolean fieldVisit(Entry e) {
        return !e.daily() && pending(e) && (e.id().equals("porto_safari") || e.id().equals("porto_dungeon"));
    }

    void chooseField(String id) { fieldChoice=id; manual=""; paused=false; }

    List<Entry> visible(Board board, List<Entry> manualPins) {
        if (!supported(board)) return manualPins;
        var auto = objective(board);
        if (auto!=null && fieldVisit(auto) && !fieldChoice.isEmpty()) {
            auto=board.missions().stream().filter(e->fieldVisit(e) && fieldChoice.equals(e.id())).findFirst().orElse(auto);
        } else fieldChoice="";
        var id = auto == null ? "" : auto.id();
        if (!current.equals(id)) {
            current = id;
            paused = false;
        }
        var entries = new ArrayList<Entry>();
        if (auto != null && !paused && !licensed(board)) entries.add(auto);
        entries.addAll(manualPins);
        return List.copyOf(entries);
    }

    void toggleStory() { paused = !paused; manual = ""; }
    void prefer(String id) { manual = id; }

    Entry target(List<Entry> entries) {
        // A manually chosen destination survives changes to the campaign.
        for (var e : entries) if (e.id().equals(manual) && pending(e)) return e;
        manual = "";
        for (var e : entries) if (story(e)) return pending(e) ? e : null;
        // Removing the preferred manual pin restores the most recent remaining pin.
        return entries.stream().filter(CampaignGuide::pending).reduce((a, b) -> b).orElse(null);
    }
}
