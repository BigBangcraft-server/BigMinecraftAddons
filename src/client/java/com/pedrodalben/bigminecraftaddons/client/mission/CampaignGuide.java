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

    public static Entry objective(Board board) {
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
            if (!story(e) && e.lock().isEmpty()) continue;
            var pin = ObjectivePins.Pin.of(e, board.day());
            if (retained.pins().contains(pin)) retained = retained.toggle(pin);
        }
        return retained;
    }

    List<Entry> visible(Board board, List<Entry> manualPins) {
        if (!supported(board)) return manualPins;
        var auto = objective(board);
        var id = auto == null ? "" : auto.id();
        if (!current.equals(id)) {
            current = id;
            paused = false;
            manual = "";
        }
        var entries = new ArrayList<Entry>();
        if (auto != null && !paused) entries.add(auto);
        entries.addAll(manualPins);
        return List.copyOf(entries);
    }

    void toggleStory() { paused = !paused; manual = ""; }
    void prefer(String id) { manual = id; }

    Entry target(List<Entry> entries) {
        // Normal automatic progression resumes as soon as a manually tracked objective completes.
        for (var e : entries) if (e.id().equals(manual) && pending(e)) return e;
        manual = "";
        for (var e : entries) if (story(e)) return pending(e) ? e : null;
        return null;
    }
}
