package com.pedrodalben.bigminecraftaddons.client.radar;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud;
import com.pedrodalben.bigminecraftaddons.radar.RadarPolicy.Signal;
import com.pedrodalben.bigminecraftaddons.client.mission.MissionTrail;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.MarkerOverlay;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ClientEventRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

@JourneyMapPlugin(apiVersion = "2.0.0")
public final class JourneyRadar implements IClientPlugin {
    // JourneyMap can refresh contacts several seconds apart. Never enumerate the world ourselves.
    private static final long CONTACT_TTL = 4_500_000_000L;
    private final Map<UUID, Contact> contacts = new ConcurrentHashMap<>();
    private RadarIcons icons;
    private IClientAPI api;
    private PortoMapOverlay porto;
    private boolean reportedError;

    @Override public String getModId() { return BigMinecraftAddons.MOD_ID; }

    @Override public void initialize(IClientAPI api) {
        this.api = api;
        porto = new PortoMapOverlay(api);
        ObjectiveHud.setMinimapVisibility(api::minimapEnabled);
        ClientEventRegistry.ENTITY_RADAR_UPDATE_EVENT.subscribe(getModId(), event -> {
            var wrapped = event.getWrappedEntity();
            if (!(wrapped.getEntityRef().get() instanceof PokemonEntity pokemon)) return;
            boolean blocked = event.isCancelled() || wrapped.isDisabled() || wrapped.isInvisible();
            // Replacing only the texture would still leak species names on hover and via Insert.
            wrapped.setDisable(true);
            if (event.isCancellable()) event.cancel();
            var client = Minecraft.getInstance();
            client.execute(() -> {
                if (pokemon.level() != client.level || pokemon.isRemoved()) return;
                var id = pokemon.getUUID();
                if (blocked) {
                    var previous = contacts.remove(id);
                    if (previous != null) previous.hide();
                } else {
                    var contact = contacts.computeIfAbsent(id, ignored -> new Contact());
                    contact.entity = pokemon;
                    contact.lastSeen = System.nanoTime();
                }
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override public ResourceLocation getFabricId() { return BigMinecraftAddons.id("radar/icons"); }
                    @Override public void onResourceManagerReload(ResourceManager manager) {
                        clear();
                        icons = null;
                        reportedError = false;
                    }
                });
    }

    private MissionTrail.Focus tracked;
    private MarkerOverlay destination;
    private long nextCheck;
    @SuppressWarnings("deprecation")
    private void updateGoal(MissionTrail.Focus goal) {
        long now=System.nanoTime();
        if (java.util.Objects.equals(tracked,goal)) {
            if (goal==null || now<nextCheck) return;
            nextCheck=now+2_000_000_000L;
            if (destination!=null && api.exists(destination)) return;
        }
        nextCheck=now+2_000_000_000L;
        if (destination!=null) api.remove(destination);
        destination=null;
        tracked=goal;
        if (goal==null) return;
        int[] pixels=new int[24*24];
        for(int y=0;y<24;y++) for(int x=0;x<24;x++) {
            int d=Math.abs(x-11)+Math.abs(y-11);
            if (d<=11) pixels[y*24+x]=d>=10?0xff191928:0xff39caff;
            if (x>=10 && x<=12 && (y>=5 && y<=12 || y>=15 && y<=17)) pixels[y*24+x]=0xff191928;
        }
        var sprite=new RadarIcons.Sprite(pixels,24,24,12,12,16);
        var marker=new MarkerOverlay(getModId(),goal.pos(),sprite.marker(Minecraft.getInstance().getWindow().getGuiScale()));
        marker.setDimension(net.minecraft.world.level.Level.OVERWORLD)
                .setActiveUIs(Context.UI.Minimap,Context.UI.Fullscreen).setTitle(goal.title()).setDisplayOrder(40);
        try { api.show(marker); destination=marker; }
        catch(Exception ex) {
            if (!reportedError) LoggerFactory.getLogger("MissionTrail").warn("Marcador indisponível",ex);
            reportedError=true;
        }
    }

    private void clear() {
        if (porto != null) porto.clear();
        updateGoal(null);
        // JourneyMap may synchronously publish another radar update while an overlay is removed.
        var previous = java.util.List.copyOf(contacts.values());
        contacts.clear();
        previous.forEach(Contact::hide);
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            clear();
            return;
        }
        updateGoal(MissionTrail.focus());
        porto.tick(client);
        var now = System.nanoTime();
        double scale = client.getWindow().getGuiScale();
        // Drawing or hiding a marker can reenter the JourneyMap event callback on this thread.
        // Iterate a snapshot rather than mutating a live HashMap iterator from the callback.
        for (var entry : java.util.List.copyOf(contacts.entrySet())) {
            var contact = entry.getValue();
            if (contacts.get(entry.getKey()) != contact) continue;
            var pokemon = contact.entity;
            if (pokemon.isRemoved() || pokemon.level() != client.level || now - contact.lastSeen > CONTACT_TTL
                    || pokemon.isInvisibleTo(client.player)) {
                contacts.remove(entry.getKey(), contact);
                contact.hide();
                continue;
            }
            var signal = RadarClient.signal(pokemon);
            if (signal == Signal.HIDDEN) {
                contact.hide();
                continue;
            }
            var sprite = RadarIcons.UNKNOWN;
            if (signal == Signal.SPECIES) {
                var species = pokemon.getPokemon().getSpecies();
                if (species.getResourceIdentifier().getNamespace().equals("cobblemon")) {
                    if (icons == null) icons = new RadarIcons(client.getResourceManager());
                    sprite = icons.get(species.getNationalPokedexNumber());
                }
            }
            contact.draw(sprite, scale);
        }
    }

    private final class Contact {
        private PokemonEntity entity;
        private long lastSeen;
        private MarkerOverlay marker;
        private RadarIcons.Sprite icon;
        private double scale;

        void hide() {
            if (marker != null) api.remove(marker);
            marker = null;
        }

        // The bundled API still takes Context.UI in setActiveUIs.
        @SuppressWarnings("deprecation")
        void draw(RadarIcons.Sprite sprite, double guiScale) {
            var position = entity.blockPosition();
            if (marker != null && icon == sprite && scale == guiScale) {
                if (!position.equals(marker.getPoint())) marker.setPoint(position);
                return;
            }
            hide();
            var next = new MarkerOverlay(getModId(), position, sprite.marker(guiScale));
            next.setDimension(entity.level().dimension()).setActiveUIs(Context.UI.Minimap, Context.UI.Fullscreen);
            try {
                api.show(next);
                marker = next;
                scale = guiScale;
                icon = sprite;
            } catch (Exception ex) {
                if (!reportedError) {
                    reportedError = true;
                    LoggerFactory.getLogger("bigminecraftaddons/radar").warn("Cannot display radar overlay", ex);
                }
                lastSeen = 0;
            }
        }
    }
}
