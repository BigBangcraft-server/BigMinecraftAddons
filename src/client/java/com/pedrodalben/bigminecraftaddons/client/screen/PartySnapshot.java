package com.pedrodalben.bigminecraftaddons.client.screen;

import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;

record PartySnapshot(List<Optional<Member>> slots, int freeSlots) {
    static PartySnapshot read() {
        var storage = CobblemonClient.INSTANCE.getStorage();
        var party = storage.getParty();
        if (!storage.getPartyStores().containsKey(party.getUuid())) {
            return new PartySnapshot(List.of(), 0);
        }
        var slots = new ArrayList<Optional<Member>>(party.getSlots().size());
        int free = 0;
        for (Pokemon pokemon : party.getSlots()) {
            if (pokemon == null) {
                slots.add(Optional.empty());
                free++;
            } else {
                slots.add(Optional.of(new Member(pokemon.getDisplayName(false), pokemon.getLevel(),
                        pokemon.getCaughtBall().item())));
            }
        }
        return new PartySnapshot(slots, free);
    }

    Component summary() {
        int capacity = slots.size();
        return MenuFiles.text("team_summary", capacity - freeSlots, capacity, freeSlots);
    }

    record Member(Component name, int level, ItemLike ball) {}
}
