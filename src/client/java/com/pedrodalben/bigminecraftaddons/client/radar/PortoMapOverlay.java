package com.pedrodalben.bigminecraftaddons.client.radar;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.mission.MissionClient;
import com.pedrodalben.bigminecraftaddons.client.mission.MissionTrail;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import com.pedrodalben.bigminecraftaddons.mission.PortoMapRoute;
import java.util.ArrayList;
import java.util.List;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.Displayable;
import journeymap.api.v2.client.display.MarkerOverlay;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygon;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.client.model.TextProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.slf4j.LoggerFactory;

/** Fullscreen-only street route and landmark labels. Shares the ! authoritative destination. */
final class PortoMapOverlay {
    private final IClientAPI api;
    private final List<Displayable> labels = new ArrayList<>();
    private final List<Displayable> lines = new ArrayList<>();
    private List<MissionPackets.Place> places = List.of();
    private List<BlockPos> path = List.of();
    private long nextCheck;
    private double scale;
    private boolean failed;
    private long retryAt;
    private net.minecraft.client.multiplayer.ClientLevel world;

    PortoMapOverlay(IClientAPI api) { this.api = api; }

    void tick(Minecraft client) {
        if (world != client.level) { clear(); world = client.level; }
        var guide = MissionClient.mapGuide();
        if (guide == null || client.level == null || client.level.dimension() != Level.OVERWORLD) {
            clear(); return;
        }
        if (System.nanoTime() < retryAt) return;
        var focus = MissionTrail.focus();
        var route = focus != null && guide.objective().equals("porto_p03") && guide.objective().equals(focus.id())
                && !guide.route().isEmpty() && guide.route().getLast().distSqr(focus.pos()) <= 4
                ? guide.route() : List.<BlockPos>of();
        long now = System.nanoTime();
        boolean refresh = now >= nextCheck;
        if (refresh) nextCheck = now + 2_000_000_000L;
        double guiScale = client.getWindow().getGuiScale();
        if (!places.equals(guide.places()) || scale != guiScale || refresh && labels.stream().anyMatch(label -> !api.exists(label))) {
            remove(labels); places = guide.places(); scale = guiScale;
            try {
                for (var place : places) {
                    int[] pixels = new int[9 * 9];
                    for (int y = 2; y < 7; y++) for (int x = 2; x < 7; x++) pixels[y * 9 + x] = 0xffe8c37a;
                    var marker = new MarkerOverlay(BigMinecraftAddons.MOD_ID, place.pos(),
                            new RadarIcons.Sprite(pixels, 9, 9, 4.5, 4.5, 9).marker(guiScale));
                    marker.setDimension(Level.OVERWORLD).setActiveUIs(Context.UI.Fullscreen)
                            .setTitle(place.name()).setLabel(place.name()).setDisplayOrder(20)
                            .setTextProperties(new TextProperties().setActiveUIs(Context.UI.Fullscreen)
                                    .setColor(0xfff0cf).setBackgroundColor(0x151c29).setBackgroundOpacity(.85f)
                                    .setFontShadow(true).setOffsetY(place.id().equals("f01") ? 14 : -12).setMinZoom(0));
                    show(marker, labels);
                }
            } catch (Exception error) { error(error); remove(labels); places = List.of(); }
        }
        if (!path.equals(route) || refresh && lines.stream().anyMatch(line -> !api.exists(line))) {
            remove(lines); path = route;
            try {
                for (var strip : PortoMapRoute.strips(path)) {
                    var a = strip.northWest(); var b = strip.southEast();
                    var polygon = new MapPolygon(a, new BlockPos(b.getX(), a.getY(), a.getZ()), b,
                            new BlockPos(a.getX(), b.getY(), b.getZ()));
                    var line = new PolygonOverlay(BigMinecraftAddons.MOD_ID, Level.OVERWORLD,
                            new ShapeProperties().setFillColor(0x39caff).setFillOpacity(.9f)
                                    .setStrokeColor(0x1177ba).setStrokeOpacity(.9f).setStrokeWidth(1), polygon);
                    line.setActiveUIs(Context.UI.Fullscreen).setDisplayOrder(5).setTitle("Caminho até o Centro Pokémon");
                    show(line, lines);
                }
            } catch (Exception error) { error(error); remove(lines); path = List.of(); }
        }
    }

    private void show(Displayable overlay, List<Displayable> group) throws Exception {
        // Track even if show throws after partially registering the overlay.
        group.add(overlay); api.show(overlay);
    }
    private void remove(List<Displayable> group) { group.forEach(api::remove); group.clear(); }
    void clear() { remove(lines); remove(labels); places = List.of(); path = List.of(); }
    private void error(Exception error) {
        if (!failed) LoggerFactory.getLogger("PortoMap").warn("Não foi possível desenhar o guia do Porto", error);
        failed = true;
        retryAt = System.nanoTime() + 5_000_000_000L;
    }
}
