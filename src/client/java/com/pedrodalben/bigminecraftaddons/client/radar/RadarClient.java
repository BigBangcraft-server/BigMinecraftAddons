package com.pedrodalben.bigminecraftaddons.client.radar;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.pedrodalben.bigminecraftaddons.radar.RadarFrame;
import com.pedrodalben.bigminecraftaddons.radar.RadarPolicy;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** No JourneyMap types here, so the addon also runs on clients without a map. */
public final class RadarClient implements ClientModInitializer {
    private static RadarFrame frame;

    @Override public void onInitializeClient() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> frame = null);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> frame = null);
        ClientPlayNetworking.registerGlobalReceiver(RadarFrame.TYPE, (data, context) -> frame = data);
    }

    static RadarPolicy.Signal signal(PokemonEntity entity) {
        // Older servers only have the built-in Cobblemon Pokédex sync.
        if (frame != null) {
            var permitted = frame.signal(entity.getUUID());
            if (permitted != RadarPolicy.Signal.SPECIES) return permitted;
        }
        var dex = CobblemonClient.INSTANCE.getClientPokedexData();
        var species = entity.getPokemon().getSpecies().getResourceIdentifier();
        return dex == null ? RadarPolicy.Signal.UNKNOWN : RadarPolicy.byDex(dex.getHighestKnowledgeForSpecies(species));
    }
}
