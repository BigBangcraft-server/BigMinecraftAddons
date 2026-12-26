package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** The dungeon's rare 6/7-star drops stay outside the repeatable daily pool. */
final class DailyRaidKeys {
    private static final List<Integer> CAPS = List.of(10, 20, 35, 45, 75);
    static final int MAX_TIER = CAPS.size();

    record Offer(MissionState.DailyBoard board, int limit) {
        boolean available() {
            return board.raidKeys().size() < board.earned(limit);
        }

        String progress() {
            String goal = limit == 2 ? "1ª e 3ª diárias" : "1ª diária";
            return goal + " • " + board.completed() + "/3 feitas • " + board.raidKeys().size() + "/" + limit + " retiradas";
        }
    }

    static int unlocked(int cap) {
        if (cap > 100) return 0;
        return (int) CAPS.stream().filter(level -> level <= cap).count();
    }

    static int maxTier(ServerPlayer player) {
        var loader = FabricLoader.getInstance();
        if (!loader.isModLoaded("rctmod") || !loader.isModLoaded("cobblemonraiddens")
                || !loader.isModLoaded("asymmetricbattles")) return 0;
        try {
            var type = Class.forName("com.gitlab.srcmc.rctmod.api.data.sync.PlayerState");
            Object state = type.getMethod("get", Player.class).invoke(null, player);
            if (state == null || (boolean) type.getMethod("isLoading").invoke(state)
                    || !"bigmoncraft".equals(type.getMethod("getCurrentSeries").invoke(state))) return 0;
            return unlocked((int) type.getMethod("getLevelCap").invoke(state));
        } catch (ReflectiveOperationException | LinkageError error) {
            return 0;
        }
    }

    static void open(ServerPlayer player, MissionPackets.Board opened) {
        var offer = Missions.raidOffer(player, opened);
        if (offer == null || !offer.available()) {
            JourneyRewards.open(player);
            return;
        }
        int ordinal = offer.board.raidKeys().size();
        var actions = new LinkedHashMap<String, Runnable>();
        actions.put("back", () -> JourneyRewards.open(player));
        for (int i = 1; i <= MAX_TIER; i++) {
            int tier = i;
            actions.put("tier_" + tier, () -> {
                JourneyRewards.result(player, Missions.claimRaidKey(player, opened, ordinal, tier));
                JourneyRewards.open(player);
            });
        }
        PhoneMenus.openDynamic(player, () -> {
            var out = new ArrayList<PhonePage.Element>();
            out.add(PhonePage.Element.button("back", "Voltar aos prêmios", "minecraft:arrow"));
            var current = Missions.raidOffer(player, opened);
            if (current == null || !current.available() || current.board.raidKeys().size() != ordinal
                    || Missions.rewardClaimBlocked(player)) {
                out.add(PhonePage.Element.text("expired", "", "Volte aos prêmios para atualizar."));
            } else {
                int max = maxTier(player);
                out.add(PhonePage.Element.text("help", "", max == 0 ? "Limite ou raids indisponíveis. Tente mais tarde."
                        : "Escolha uma chave até meia-noite de Brasília. Use no cristal de mesmas estrelas."));
                for (int i = 1; i <= max; i++) {
                    out.add(PhonePage.Element.button("tier_" + i, "Retirar 1 chave de " + i + "★",
                            "bigminecraftaddons:raid_key_" + i));
                }
                if (max > 0 && max < MAX_TIER) out.add(PhonePage.Element.text("next", "",
                        "Libere " + (max + 1) + "★ com limite de treino " + CAPS.get(max) + "."));
            }
            return new PhonePage("Chave de raid", PhonePage.Orientation.PORTRAIT, out, PhoneConfig.theme());
        }, actions, () -> JourneyRewards.supports(player) && player.isAlive() && !player.isSpectator());
    }
}
