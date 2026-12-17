package com.pedrodalben.bigminecraftaddons.group;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.cobblemon.mod.common.Cobblemon;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.pedrodalben.bigminecraftaddons.menu.ServerPage;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.raid.RaidKeyItem;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TrainerGroups {
    private static final int PAGE_SIZE = 27;
    private static TrainerGroups active;
    private final MinecraftServer server;
    private final GroupDirectory directory = new GroupDirectory();
    private final Map<UUID, Integer> nextAction = new HashMap<>();
    private final boolean raids = FabricLoader.getInstance().isModLoaded("cobblemonraiddens");

    private TrainerGroups(MinecraftServer server) {
        this.server = server;
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (Modules.GROUPS.enabled()) active = new TrainerGroups(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) active = null;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((connection, server) -> {
            if (active != null && active.server == server) {
                UUID player = connection.player.getUUID();
                active.directory.leave(player);
                active.nextAction.remove(player);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var base = Commands.literal("grupos").executes(context -> {
                if (!Modules.GROUPS.available(context.getSource())) return 0;
                if (active == null) return 0;
                active.open(context.getSource().getPlayerOrException(), 0);
                return 1;
            });
            var capacity = Commands.argument("vagas", IntegerArgumentType.integer(2, 8)).executes(context -> {
                if (active == null) return 0;
                var player = context.getSource().getPlayerOrException();
                var requirements = new GroupDirectory.Requirements(GroupDirectory.Activity.RAID,
                        IntegerArgumentType.getInteger(context, "vagas"),
                        IntegerArgumentType.getInteger(context, "nivel"),
                        IntegerArgumentType.getInteger(context, "estrelas"));
                active.create(player, requirements);
                return 1;
            });
            var level = Commands.argument("nivel", IntegerArgumentType.integer(0, 100)).then(capacity);
            var stars = Commands.argument("estrelas", IntegerArgumentType.integer(1, 7)).then(level);
            dispatcher.register(base.then(Commands.literal("raid").then(stars))
                    .then(Commands.literal("convidar").then(Commands.argument("jogador", EntityArgument.player())
                            .executes(context -> {
                                if (active == null) return 0;
                                var leader = context.getSource().getPlayerOrException();
                                return active.invite(leader, EntityArgument.getPlayer(context, "jogador"));
                            })))
                    .then(Commands.literal("convites").executes(context -> {
                        if (active == null) return 0;
                        active.invitation(context.getSource().getPlayerOrException());
                        return 1;
                    })));
        });
    }

    private void open(ServerPlayer player, int index) {
        var viewer = player.getUUID();
        var now = Instant.now();
        var listings = directory.list(now);
        var own = directory.groupOf(viewer, now);
        var requested = directory.requested(viewer);
        var page = new ServerPage(player, "group_directory", text("title"), () -> true);
        if (own != null) {
            page.card(0, new ItemStack(Items.COMPASS), text("my_group"), () -> listing(player, own.id(), index));
        } else {
            page.card(0, new ItemStack(Items.WRITABLE_BOOK), text("create"), () -> types(player));
        }
        if (requested != null) {
            page.card(4, new ItemStack(Items.RED_DYE), text("withdraw"), () -> {
                directory.withdraw(viewer);
                open(player, index);
            });
        }
        if (directory.invitation(viewer, now) != null) {
            page.card(8, new ItemStack(Items.WRITTEN_BOOK), text("invitation"), () -> invitation(player));
        }
        int max = Math.max(0, (listings.size() - 1) / PAGE_SIZE);
        int current = Math.clamp(index, 0, max);
        for (int i = current * PAGE_SIZE; i < Math.min((current + 1) * PAGE_SIZE, listings.size()); i++) {
            var listing = listings.get(i);
            page.card(9 + i % PAGE_SIZE, icon(listing.requirements().activity()), title(listing),
                    () -> listing(player, listing.id(), current), text("leader", name(listing.leader())),
                    text("members", listing.members().size(), listing.requirements().capacity()));
        }
        if (max > 0) {
            page.paginate(current, current > 0 ? () -> open(player, current - 1) : null,
                    current < max ? () -> open(player, current + 1) : null);
        }
        page.phone().open();
    }

    private int invite(ServerPlayer leader, ServerPlayer recipient) {
        if (!mayAct(leader)) return 0;
        var leaderId = leader.getUUID();
        var recipientId = recipient.getUUID();
        var now = Instant.now();
        var outcome = directory.invite(leaderId, recipientId, now, rule -> eligible(recipient, rule));
        if (outcome != GroupDirectory.Outcome.OK) {
            showOutcome(leader, outcome);
            return 0;
        }
        var group = directory.groupOf(leaderId, now);
        TrainerInbox.post(recipient, "group", "invite/" + group.id(),
                "Convite de " + name(leaderId) + " • abra Grupos ou use /grupos convites.");
        leader.sendSystemMessage(text("invited", name(recipientId)));
        return 1;
    }

    private void invitation(ServerPlayer recipient) {
        var id = recipient.getUUID();
        var invited = directory.invitation(id, Instant.now());
        if (invited == null) {
            recipient.sendSystemMessage(text("no_invitation"));
            open(recipient, 0);
            return;
        }
        var page = new ServerPage(recipient, "group_invitation", text("invitation"), () -> true);
        page.card(4, icon(invited.requirements().activity()), title(invited), null, text("leader", name(invited.leader())));
        page.card(19, new ItemStack(Items.LIME_DYE), text("accept_invitation"), () -> answer(recipient, invited.id(), true));
        page.card(23, new ItemStack(Items.RED_DYE), text("decline_invitation"), () -> answer(recipient, invited.id(), false));
        page.back(() -> open(recipient, 0)).phone().open();
    }

    private void answer(ServerPlayer recipient, UUID listingId, boolean accept) {
        if (!mayAct(recipient)) return;
        var outcome = directory.answerInvitation(recipient.getUUID(), listingId, accept, Instant.now(),
                rule -> eligible(recipient, rule));
        showOutcome(recipient, outcome);
        if (outcome == GroupDirectory.Outcome.OK && accept) listing(recipient, listingId, 0);
        else open(recipient, 0);
    }

    private void types(ServerPlayer player) {
        var page = new ServerPage(player, "group_types", text("create"), () -> true);
        int slot = 10;
        for (var activity : GroupDirectory.Activity.values()) {
            if (activity == GroupDirectory.Activity.RAID && !raids) continue;
            page.card(slot++, icon(activity), label(activity), activity == GroupDirectory.Activity.RAID
                    ? () -> tiers(player) : () -> create(player, new GroupDirectory.Requirements(
                            activity, activity == GroupDirectory.Activity.TRADE ? 2 : 4, 0, 0)));
        }
        page.back(() -> open(player, 0)).phone().open();
    }

    private void tiers(ServerPlayer player) {
        var page = new ServerPage(player, "group_tiers", text("key_tier"), () -> raids);
        for (int tier = 1; tier <= 7; tier++) {
            int selected = tier;
            page.card(9 + tier, new ItemStack(RaidKeyItem.forTier(tier)), text("raid", tier),
                    () -> create(player, new GroupDirectory.Requirements(GroupDirectory.Activity.RAID, 4, 0, selected)),
                    text("key_required", tier));
        }
        page.back(() -> types(player)).phone().open();
    }

    private void create(ServerPlayer player, GroupDirectory.Requirements requirements) {
        if (!mayAct(player)) return;
        var outcome = directory.create(player.getUUID(), requirements, Instant.now(), rule -> eligible(player, rule));
        showOutcome(player, outcome);
        var listing = directory.groupOf(player.getUUID(), Instant.now());
        if (listing != null) listing(player, listing.id(), 0);
        else open(player, 0);
    }

    private void listing(ServerPlayer viewer, UUID id, int index) {
        var group = directory.listing(id, Instant.now());
        if (group == null) {
            showOutcome(viewer, GroupDirectory.Outcome.UNAVAILABLE);
            open(viewer, index);
            return;
        }
        var viewerId = viewer.getUUID();
        boolean leader = viewerId.equals(group.leader());
        boolean member = group.members().contains(viewerId);
        boolean applied = group.applicants().contains(viewerId);
        var page = new ServerPage(viewer, "group_details", title(group), () -> true);
        page.card(4, icon(group.requirements().activity()), title(group), null,
                text("leader", name(group.leader())), text("members", group.members().size(), group.requirements().capacity()),
                group.requirements().minLevel() > 0 ? text("level_required", group.requirements().minLevel()) : Component.empty(),
                group.requirements().raidTier() > 0 ? text("key_required", group.requirements().raidTier()) : Component.empty());
        if (member) {
            var names = group.members().stream().map(this::name).toList();
            page.card(19, new ItemStack(Items.PLAYER_HEAD), text("roster"), null, Component.literal(String.join(" • ", names)));
            page.card(21, new ItemStack(Items.RED_DYE), text(leader ? "close_group" : "leave"),
                    () -> confirmLeave(viewer, id, index));
        } else if (applied) {
            page.card(19, new ItemStack(Items.RED_DYE), text("withdraw"), () -> {
                directory.withdraw(viewerId);
                listing(viewer, id, index);
            });
        } else {
            page.card(19, new ItemStack(Items.LIME_DYE), text("apply"), () -> {
                if (!mayAct(viewer)) return;
                var outcome = directory.apply(viewerId, id, Instant.now(), rule -> eligible(viewer, rule));
                if (outcome == GroupDirectory.Outcome.OK) {
                    var host = server.getPlayerList().getPlayer(group.leader());
                    if (host != null) TrainerInbox.post(host, "group", id + "/" + viewerId, name(viewerId));
                }
                showOutcome(viewer, outcome);
                listing(viewer, id, index);
            });
        }
        if (leader) {
            page.card(23, new ItemStack(Items.PAPER), text("applications", group.applicants().size()),
                    () -> applicants(viewer, id, index));
        }
        page.back(() -> open(viewer, index)).phone().open();
    }

    private void applicants(ServerPlayer leader, UUID id, int index) {
        var group = directory.listing(id, Instant.now());
        if (group == null || !group.leader().equals(leader.getUUID())) {
            open(leader, index);
            return;
        }
        var page = new ServerPage(leader, "group_applicants", text("applications", group.applicants().size()),
                () -> remainsLeader(leader, id));
        int slot = 9;
        for (var applicant : group.applicants()) {
            page.card(slot++, new ItemStack(Items.PLAYER_HEAD), Component.literal(name(applicant)),
                    () -> application(leader, id, applicant, index));
        }
        page.back(() -> listing(leader, id, index)).phone().open();
    }

    private void application(ServerPlayer leader, UUID groupId, UUID applicantId, int index) {
        var group = directory.listing(groupId, Instant.now());
        if (group == null || !group.leader().equals(leader.getUUID()) || !group.applicants().contains(applicantId)) {
            applicants(leader, groupId, index);
            return;
        }
        var page = new ServerPage(leader, "group_application", Component.literal(name(applicantId)),
                () -> remainsLeader(leader, groupId));
        page.card(19, new ItemStack(Items.LIME_DYE), text("accept"), () -> resolve(leader, groupId, applicantId, index, true));
        page.card(21, new ItemStack(Items.RED_DYE), text("reject"), () -> resolve(leader, groupId, applicantId, index, false));
        page.back(() -> applicants(leader, groupId, index)).phone().open();
    }

    private void resolve(ServerPlayer leader, UUID groupId, UUID applicantId, int index, boolean accept) {
        if (!mayAct(leader)) return;
        var applicant = server.getPlayerList().getPlayer(applicantId);
        var outcome = directory.resolve(leader.getUUID(), groupId, applicantId, accept, Instant.now(),
                rule -> applicant != null && eligible(applicant, rule));
        if (outcome == GroupDirectory.Outcome.OK && applicant != null) {
            var message = text(accept ? "accepted" : "rejected", name(leader.getUUID()));
            TrainerInbox.post(applicant, "group", groupId + "/" + leader.getUUID(), message.getString());
        }
        showOutcome(leader, outcome);
        applicants(leader, groupId, index);
    }

    private void confirmLeave(ServerPlayer viewer, UUID groupId, int index) {
        var own = directory.groupOf(viewer.getUUID(), Instant.now());
        if (own == null || !own.id().equals(groupId)) {
            open(viewer, index);
            return;
        }
        boolean leader = own.leader().equals(viewer.getUUID());
        var page = new ServerPage(viewer, "group_leave", text(leader ? "close_group" : "leave"), () -> true);
        page.card(19, new ItemStack(Items.RED_DYE), text("confirm"), () -> {
            var current = directory.groupOf(viewer.getUUID(), Instant.now());
            if (current != null && current.id().equals(groupId)) directory.leave(viewer.getUUID());
            open(viewer, index);
        });
        page.back(() -> listing(viewer, groupId, index)).phone().open();
    }

    private boolean remainsLeader(ServerPlayer viewer, UUID groupId) {
        return directory.isLeader(viewer.getUUID(), groupId, Instant.now());
    }

    private boolean mayAct(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return false;
        int tick = server.getTickCount();
        var id = player.getUUID();
        if (tick - nextAction.getOrDefault(id, tick) < 0) return false;
        nextAction.put(id, tick + 10);
        return true;
    }

    private boolean eligible(ServerPlayer player, GroupDirectory.Requirements requirements) {
        if (player.isSpectator()) return false;
        if (requirements.activity() == GroupDirectory.Activity.RAID) {
            if (!raids) return false;
            var key = RaidKeyItem.forTier(requirements.raidTier());
            if (!player.getOffhandItem().is(key) && player.getInventory().items.stream().noneMatch(stack -> stack.is(key))) {
                return false;
            }
        }
        if (requirements.minLevel() == 0) return true;
        for (var pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon.getLevel() >= requirements.minLevel()) return true;
        }
        return false;
    }

    private String name(UUID id) {
        var player = server.getPlayerList().getPlayer(id);
        return player == null ? "…" : player.getGameProfile().getName();
    }

    private static Component title(GroupDirectory.View listing) {
        return listing.requirements().activity() == GroupDirectory.Activity.RAID
                ? text("raid", listing.requirements().raidTier()) : label(listing.requirements().activity());
    }

    private static Component label(GroupDirectory.Activity activity) {
        return text(activity.name().toLowerCase(Locale.ROOT));
    }

    private static ItemStack icon(GroupDirectory.Activity activity) {
        return new ItemStack(switch (activity) {
            case RAID -> Items.AMETHYST_SHARD;
            case EXPLORE -> Items.COMPASS;
            case HUNT -> Items.SPYGLASS;
            case FRIENDLY_BATTLE -> Items.IRON_SWORD;
            case TRADE -> Items.EMERALD;
            case COOPERATIVE_EVENT -> Items.BELL;
        });
    }

    private static void showOutcome(ServerPlayer player, GroupDirectory.Outcome outcome) {
        if (outcome != GroupDirectory.Outcome.OK) player.sendSystemMessage(text(outcome.name().toLowerCase(Locale.ROOT)));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.groups." + key, args);
    }
}
