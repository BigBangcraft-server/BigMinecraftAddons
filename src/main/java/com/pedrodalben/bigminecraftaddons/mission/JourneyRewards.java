package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.phone.PhoneConfig;
import com.pedrodalben.bigminecraftaddons.phone.PhoneMenus;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneText;
import com.pedrodalben.bigminecraftaddons.vote.Votes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class JourneyRewards {
    private static final int PER_PAGE = 4;

    private JourneyRewards() {}

    public static boolean supports(ServerPlayer player) {
        return PhoneConfig.journeyReady(player) && ServerPlayNetworking.canSend(player, MissionPackets.Feedback.TYPE);
    }

    static String route(boolean stored) {
        return "/jornada → " + PhoneConfig.journeyRewardsLabel() + " → "
                + PhoneConfig.journeyTexts().reward(stored ? "stored" : "claim");
    }

    public static void sync(ServerPlayer player) {
        if (supports(player)) ServerPlayNetworking.send(player, new MissionPackets.Feedback(
                route(false), route(true), PhoneConfig.journeyCampaignRoute(player)));
    }

    public static String orient(ServerPlayer player, String text) {
        return supports(player) ? MissionGuidance.presentRoutes(MissionGuidance.directions(text),
                route(false), route(true), PhoneConfig.journeyCampaignRoute(player)) : text;
    }

    static void send(ServerPlayer player, String key, Map<String, String> values, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(PhoneConfig.journeyTexts().notice(key, values)).withStyle(color));
    }

    static void result(ServerPlayer player, MissionPackets.Notice result) {
        send(player, "claim_" + result.name().toLowerCase(Locale.ROOT), Map.of(),
                result == MissionPackets.Notice.CLAIMED || result == MissionPackets.Notice.READ
                        ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
    }

    public static int availableRaidRewardTier(ServerPlayer player) {
        return DailyRaidKeys.maxTier(player);
    }

    public static void open(ServerPlayer player) {
        open(player, 0);
    }

    private static void open(ServerPlayer player, int index) {
        if (!supports(player)) return;
        var board = Missions.rewardBoard(player);
        if (board == null) {
            result(player, MissionPackets.Notice.UNAVAILABLE);
            return;
        }
        var entries = board.missions().stream().filter(JourneyRewards::visible)
                .sorted(Comparator.comparing(MissionPackets.Entry::claimed)).toList();
        int last = Math.max(0, (entries.size() - 1) / PER_PAGE);
        int page = Math.clamp(index, 0, last);
        var rows = entries.stream().skip((long) page * PER_PAGE).limit(PER_PAGE).toList();

        var actions = new LinkedHashMap<String, Runnable>();
        actions.put("back", () -> PhoneConfig.openJourney(player));
        actions.put("raid_keys", () -> DailyRaidKeys.open(player, board));
        if (Votes.available(player)) actions.put("votes", () -> Votes.openFromJourney(player));
        if (page > 0) actions.put("previous", () -> open(player, page - 1));
        if (page < last) actions.put("next", () -> open(player, page + 1));
        for (int i = 0; i < rows.size(); i++) {
            var entry = rows.get(i);
            if (entry.claimed()) continue;
            actions.put("claim_" + i, () -> {
                Missions.claimPhoneReward(player, new MissionPackets.Claim(entry.id(), entry.daily(), board.day(), board.revision()));
                open(player, page);
            });
        }

        if (!PhoneMenus.openDynamic(player, () -> render(player, board, rows, page, last), actions,
                () -> supports(player) && player.isAlive() && !player.isSpectator())) {
            result(player, MissionPackets.Notice.UNAVAILABLE);
        }
    }

    private static boolean visible(MissionPackets.Entry entry) {
        return !entry.reading() && (entry.canClaim() || entry.claimed());
    }

    private static String identity(MissionPackets.Entry entry) {
        return (entry.daily() ? "daily/" : "fixed/") + entry.id();
    }

    // The callbacks capture IDs, cycle and catalog revision from the page the player opened.
    // Refresh only those rows. Never move a new mission under an existing claim button.
    private static PhonePage render(ServerPlayer player, MissionPackets.Board opened, List<MissionPackets.Entry> rows,
                                    int page, int last) {
        var copy = PhoneConfig.journeyTexts();
        var out = new ArrayList<PhonePage.Element>();
        out.add(PhonePage.Element.button("back", copy.reward("back"), "minecraft:arrow"));
        var live = Missions.rewardBoard(player);
        if (live == null || live.revision() != opened.revision() || live.day() != opened.day()) {
            out.add(PhonePage.Element.text("unavailable", copy.reward("unavailable"), ""));
            return page(out);
        }

        if (Votes.available(player)) out.add(PhonePage.Element.button("votes", "Votação e prêmios", "minecraft:nether_star"));
        out.add(PhonePage.Element.text("reset", "", copy.reward("reset", Map.of("horario", live.resetTime()))));
        boolean blocked = Missions.rewardClaimBlocked(player);
        var offer = Missions.raidOffer(player, opened);
        if (offer != null) {
            out.add(PhonePage.Element.text("raid_progress", "Chaves de raid", offer.progress()));
            if (!blocked && offer.available()) out.add(PhonePage.Element.button("raid_keys",
                    "Escolher chave de raid", "bigminecraftaddons:raid_key_1"));
        }
        if (blocked) out.add(PhonePage.Element.text("blocked", "", copy.reward("blocked")));
        if (rows.isEmpty()) out.add(PhonePage.Element.text("empty", "", copy.reward("empty")));
        if (last > 0) {
            out.add(PhonePage.Element.text("page", "", copy.reward("page", Map.of(
                    "atual", Integer.toString(page + 1), "total", Integer.toString(last + 1)))));
            if (page > 0) out.add(PhonePage.Element.button("previous", copy.reward("previous"), "minecraft:arrow"));
            if (page < last) out.add(PhonePage.Element.button("next", copy.reward("next"), "minecraft:arrow"));
        }

        var current = live.missions().stream().filter(JourneyRewards::visible)
                .collect(Collectors.toMap(JourneyRewards::identity, Function.identity()));
        Boolean history = null;
        for (int i = 0; i < rows.size(); i++) {
            var original = rows.get(i);
            var entry = current.get(identity(original));
            if (entry == null || original.claimed() && !entry.claimed()) continue;
            if (history == null || history != original.claimed()) {
                history = original.claimed();
                out.add(PhonePage.Element.text(history ? "history" : "pending", copy.reward(history ? "history" : "pending"), ""));
            }
            var type = copy.reward(entry.daily() ? "daily" : "fixed");
            var summary = Component.literal(entry.title() + " • " + entry.rewardCount() + " × ")
                    .append(BuiltInRegistries.ITEM.get(entry.rewardItem()).getDescription());
            String value = PhoneText.encode(summary, player.registryAccess());
            if (value.length() > 240) value = entry.title() + " • " + entry.rewardCount() + "×";
            out.add(PhonePage.Element.value("reward_" + i,
                    entry.claimed() ? type + " • " + copy.reward("received") : type, value, entry.rewardItem().toString()));
            if (!blocked && !original.claimed() && entry.canClaim()) {
                out.add(PhonePage.Element.button("claim_" + i,
                        copy.reward(MissionGuidance.automatic(entry.id(), entry.daily()) ? "stored" : "claim"),
                        "minecraft:chest"));
            }
        }
        return page(out);
    }

    private static PhonePage page(List<PhonePage.Element> elements) {
        return new PhonePage(PhoneConfig.journeyRewardsLabel(), PhonePage.Orientation.PORTRAIT,
                elements, PhoneConfig.theme());
    }
}
