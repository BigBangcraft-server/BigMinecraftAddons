package com.pedrodalben.bigminecraftaddons.mission;

import com.pedrodalben.bigminecraftaddons.Modules;
import com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles;
import com.pedrodalben.bigminecraftaddons.notice.TrainerInbox;
import com.pedrodalben.bigminecraftaddons.season.SeasonProgression;
import com.pedrodalben.bigminecraftaddons.item.FieldTools;
import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import static com.pedrodalben.bigminecraftaddons.mission.MissionDefinition.Kind;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Missions {
    private static final Logger LOGGER = LoggerFactory.getLogger(BigMinecraftAddons.MOD_ID + "/missions");
    private static final DateTimeFormatter RESET_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm XXX", Locale.ROOT);
    private static final AttachmentType<MissionState> PROGRESS = AttachmentRegistry.create(
            BigMinecraftAddons.id("mission_progress"), builder -> builder.persistent(MissionState.CODEC).copyOnDeath());
    // Saved with the player's mission receipts, including disconnects during an active League attempt.
    private static final AttachmentType<List<String>> RESERVED = AttachmentRegistry.create(
            BigMinecraftAddons.id("league_rewards"), builder ->
                    builder.persistent(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<List<String>> COMPLETED_MISSIONS = AttachmentRegistry.create(
            BigMinecraftAddons.id("completed_mission_dialogues"), builder ->
                    builder.persistent(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<List<String>> PENDING_STORIES = AttachmentRegistry.create(
            BigMinecraftAddons.id("pending_stories"), builder ->
                    builder.persistent(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<Boolean> EXPLORER_HANDOFF_SEEN = AttachmentRegistry.create(
            BigMinecraftAddons.id("explorer_handoff_seen"), builder ->
                    builder.persistent(com.mojang.serialization.Codec.BOOL).copyOnDeath());
    private static final AttachmentType<List<String>> EXPEDITION_COMPLETIONS = AttachmentRegistry.create(
            BigMinecraftAddons.id("expedition_completions"), builder ->
                    builder.persistent(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath());
    // The receipt bit prevents double claims. Remember the actual amount when the amulet changes a prize.
    private static final AttachmentType<Map<String,Integer>> BONUSES = AttachmentRegistry.create(
            BigMinecraftAddons.id("mission_bonuses"), builder -> builder.persistent(
                    com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,
                    com.mojang.serialization.Codec.INT)).copyOnDeath());
    private static volatile Missions active;

    private final MinecraftServer server;
    private final Set<UUID> viewers = new HashSet<>();
    private final Set<UUID> hudViewers = new HashSet<>();
    private final Map<UUID, Integer> nextSync = new HashMap<>();
    private final Map<UUID, Integer> nextInspection = new HashMap<>();
    private final Map<UUID, Integer> nextClaim = new HashMap<>();
    private final Map<UUID, MissionPackets.Notice> pending = new HashMap<>();
    private final ServerMissionTrail missionTrail = new ServerMissionTrail();
    private final Map<UUID, String> trailRetries = new HashMap<>();
    private final Map<UUID, Integer> nextJourneyOpen = new HashMap<>();
    private final Map<UUID, Integer> completionRetry = new HashMap<>();
    private final Map<UUID, StoryTimer> stories = new HashMap<>();
    private static final class StoryTimer {
        final String id;
        final int queuedAt;
        int retryAt;
        StoryTimer(String id, int tick) { this.id = id; this.queuedAt = tick; this.retryAt = tick + 40; }
    }
    private MissionCatalog catalog;
    private MissionCycle cachedCycle;
    private MissionPackets.ServerStatus lastStatus;
    private int revision;

    private Missions(MinecraftServer server) {
        this.server = server;
    }

    public static void init() {
        MissionPackets.register();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            active = new Missions(server);
            active.loadOnStart();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (active != null && active.server == server) {
                active = null;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (active != null && active.server == server) {
                active.flush();
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> JourneyRewards.sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (active != null && active.server == server) {
                UUID id = handler.player.getUUID();
                active.viewers.remove(id);
                active.hudViewers.remove(id);
                active.pending.remove(id);
                active.completionRetry.remove(id);
                active.nextSync.remove(id);
                active.nextInspection.remove(id);
                active.nextClaim.remove(id);
                active.nextJourneyOpen.remove(id);
                active.missionTrail.remove(id);
                active.trailRetries.remove(id);
                active.stories.remove(id);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(MissionPackets.OpenJourney.TYPE, (payload, context) -> {
            var service = missionService(context.player());
            var player = context.player();
            if (service == null || !JourneyRewards.supports(player) || !player.isAlive() || player.isSpectator()) return;
            var id = player.getUUID();
            int tick = service.server.getTickCount();
            if (tick - service.nextJourneyOpen.getOrDefault(id, tick) < 0) return;
            service.nextJourneyOpen.put(id, tick + 10);
            com.pedrodalben.bigminecraftaddons.phone.PhoneConfig.openJourney(player);
        });
        ServerPlayNetworking.registerGlobalReceiver(MissionPackets.Watch.TYPE, (payload, context) -> {
            if (active != null && active.server == context.server()) {
                active.watch(context.player(), payload.enabled());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(MissionPackets.HudWatch.TYPE, (payload, context) -> {
            if (Modules.HUD.enabled() && active != null && active.server == context.server()) {
                active.watchHud(context.player(), payload.enabled());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(MissionPackets.TrailSelection.TYPE, (payload, context) -> {
            if (active != null && active.server == context.server()) {
                active.missionTrail.select(context.player(), payload.id());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(MissionPackets.Claim.TYPE, (payload, context) -> {
            if (active != null && active.server == context.server()) active.requestClaim(context.player(), payload);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("bmamissions").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("marco")
                                .then(Commands.argument("jogador", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .executes(context -> {
                                                    var player = EntityArgument.getPlayer(context, "jogador");
                                                    String id = StringArgumentType.getString(context, "id");
                                                    if (recordMilestone(player, id)) return 1;
                                                    context.getSource().sendFailure(Component.literal(
                                                            "Marco desconhecido, bloqueado ou já registrado: " + id));
                                                    return 0;
                                                }))))
                        .then(Commands.literal("reloaddialogos").executes(context -> {
                            try {
                                DialogueTexts.reload();
                                context.getSource().sendSuccess(() -> Component.literal("Diálogos recarregados."), false);
                                return 1;
                            } catch (IOException error) {
                                context.getSource().sendFailure(Component.literal("Diálogos inválidos: " + error.getMessage()));
                                return 0;
                            }
                        }))
                        .then(Commands.literal("reloadtrail").executes(context -> {
                            var service = active;
                            if (service == null || service.server != context.getSource().getServer()) return 0;
                            try {
                                service.missionTrail.reload();
                                context.getSource().sendSuccess(() -> Component.literal("Malha do Porto recarregada."), false);
                                return 1;
                            } catch (IOException error) {
                                context.getSource().sendFailure(Component.literal("Malha do Porto inválida: " + error.getMessage()));
                                return 0;
                            }
                        }))
                        .then(Commands.literal("reload").executes(context -> {
                            try {
                                Missions service = active;
                                if (service == null || service.server != context.getSource().getServer()) {
                                    context.getSource().sendFailure(Component.translatable(
                                            "screen.bigminecraftaddons.missions.unavailable"));
                                    return 0;
                                }
                                service.replaceConfig(MissionConfig.load());
                                context.getSource().sendSuccess(() -> Component.translatable(
                                        "commands.bigminecraftaddons.missions.reload"), false);
                                return 1;
                            } catch (IOException error) {
                                context.getSource().sendFailure(Component.translatable(
                                        "commands.bigminecraftaddons.missions.reload_error", error.getMessage()));
                                return 0;
                            }
                        }))));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("orientacao")
                        .then(Commands.literal("central").executes(c -> orientation(c.getSource().getPlayerOrException(),"central","")))
                        .then(Commands.literal("jornada").executes(c -> orientation(c.getSource().getPlayerOrException(),"jornada","")))
                        .then(Commands.literal("fixar").then(Commands.argument("id",StringArgumentType.word())
                                .executes(c -> orientation(c.getSource().getPlayerOrException(),"fixar",StringArgumentType.getString(c,"id")))))));
        CobblemonEvents.POKEMON_CAPTURED.subscribe(event -> {
            Missions service = active;
            if (service != null && event.getPlayer().getServer() == service.server) {
                service.server.execute(() -> service.capture(event.getPlayer(), event.getPokemon()));
            }
        });
        CobblemonEvents.BATTLE_VICTORY.subscribe(event -> {
            Missions service = active;
            if (service != null && !event.getWasWildCapture()) {
                service.server.execute(() -> service.victory(event));
            }
        });
        CobblemonEvents.EVOLUTION_COMPLETE.subscribe(event ->
                observe(event.getPokemon().getOwnerPlayer(), Kind.EVOLVE));
        CobblemonEvents.LEVEL_UP_EVENT.subscribe(event -> {
            if (event.getNewLevel() > event.getOldLevel()) observe(event.getPokemon().getOwnerPlayer(), Kind.LEVEL_UP);
        });
        CobblemonEvents.HATCH_EGG_POST.subscribe(event -> observe(event.getPlayer(), Kind.HATCH));
        CobblemonEvents.BOBBER_SPAWN_POKEMON_POST.subscribe(event -> {
            if (event.getBobber().getOwner() instanceof ServerPlayer player) observe(player, Kind.FISH);
        });
        CobblemonEvents.MEGA_EVOLUTION.subscribe(event -> {
            if (event.getPokemon().getActor() instanceof PlayerBattleActor actor) {
                observe(actor.getEntity(), Kind.MEGA);
            }
        });
        CobblemonEvents.TRADE_EVENT_POST.subscribe(event -> {
            var service = active;
            if (service == null) return;
            var first = event.getTradeParticipant1().getUuid();
            var second = event.getTradeParticipant2().getUuid();
            if (!first.equals(second)) service.server.execute(() -> {
                observe(service.server.getPlayerList().getPlayer(first), Kind.TRADE);
                observe(service.server.getPlayerList().getPlayer(second), Kind.TRADE);
            });
        });
    }

    private static void observe(ServerPlayer player, Kind kind) {
        Missions service = active;
        if (player != null && service != null && player.getServer() == service.server) {
            service.server.execute(() -> service.advance(player, kind, mission -> true));
        }
    }

    public static void admittedToRaid(ServerPlayer player) {
        observe(player, Kind.RAID_ENTER);
    }

    public static void wonPaidRaid(ServerPlayer player) {
        observe(player, Kind.RAID_WIN);
    }

    /** Only call after a verified server-side result. A retry is a no-op. */
    public static boolean recordMilestone(ServerPlayer player, String id) {
        Missions service = active;
        if (service == null || service.catalog == null || service.server != player.getServer()
                || !service.server.isSameThread()) return false;
        MissionDefinition definition = service.catalog.fixedById.get(id);
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        if (definition == null || definition.objective().type() != Kind.SIGNAL
                || !service.catalog.unlocked(state, definition) || service.catalog.complete(state, id)) return false;
        service.advance(player, Kind.SIGNAL, mission -> mission.id().equals(id));
        return true;
    }

    /** RCT recovery on first synchronization. Preserve the claim without replaying a first-clear toast or XP. */
    public static boolean recoverVictory(ServerPlayer player, String id) {
        Missions service = journeyService(player);
        if (!PortoJourney.victory(id)) return false;
        var mission = service.catalog.fixedById.get(id);
        var state = service.currentState(player,player.getAttachedOrElse(PROGRESS,MissionState.EMPTY),
                service.cycleAt(Instant.now()));
        if (mission == null || !service.catalog.unlocked(state,mission)) return false;
        if (!service.catalog.complete(state,id)) {
            player.setAttached(PROGRESS,service.catalog.advance(state,Kind.SIGNAL, m -> m.id().equals(id)));
            if (service.subscribed(player.getUUID())) service.queue(player.getUUID(),MissionPackets.Notice.NONE);
        }
        return true;
    }

    /** Called on the server thread by BigBangSafari before it charges an admission. */
    public static boolean safariLocked(ServerPlayer player) {
        Missions service = active;
        return service != null && Porto.enabled(service.catalog)
                && service.catalog.fixedById.containsKey("porto_safari")
                && !service.catalog.complete(player.getAttachedOrElse(PROGRESS, MissionState.EMPTY), "insignia_agua");
    }

    public static boolean safariIntro(ServerPlayer player) {
        Missions service = active;
        if (service == null || service.server != player.getServer() || !service.server.isSameThread()
                || !Porto.enabled(service.catalog)) return false;
        MissionDefinition intro = service.catalog.fixedById.get("porto_safari");
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        return intro != null && service.catalog.unlocked(state, intro) && !service.catalog.complete(state, intro.id());
    }

    // UI telemetry cannot grant NPC visits, battle victories or captures.
    private static int orientation(ServerPlayer player, String action, String id) {
        Missions service=active;
        if(service==null || !Porto.enabled(service.catalog) || service.server!=player.getServer()) return 0;
        if(action.equals("fixar") && !service.catalog.fixedById.containsKey(id)
                && service.catalog.config.daily().stream().noneMatch(m -> m.id().equals(id))) return 0;
        player.addTag("bma_ui_"+action);
        if(action.equals("jornada") && service.viewers.contains(player.getUUID())
                && !JourneyBridge.inExpedition(player)) service.advance(player,Kind.OPEN_DIARY,m -> true);
        return 1;
    }

    /** Called by BigMonNPCs after checking the actual entity interaction and distance. */
    public static boolean visitNpc(ServerPlayer player,String npc) {
        Missions service=active;
        if(service==null || !Porto.enabled(service.catalog) || service.server!=player.getServer()
                || !service.server.isSameThread() || !Porto.acceptsVisit(npc)) return false;
        var state=player.getAttachedOrElse(PROGRESS,MissionState.EMPTY);
        if (npc.equals("p02") && service.catalog.fixedById.containsKey("licenca_porto")
                && service.catalog.complete(state,"insignia_planta") && !service.catalog.complete(state,"licenca_porto")) {
            if (JourneyBridge.inExpedition(player)) return true;
            if (player.getInventory().items.stream().filter(ItemStack::isEmpty).count()<8) {
                npcSpeech(player, DialogueTexts.text("visita.p02.sem_espaco", "§eFalta espaço para o kit de exploração. Abra o inventário com E e deixe 8 espaços vazios entre a barra rápida e o inventário principal. Depois, fale comigo de novo para receber a licença."));
                return true;
            }
            var backpackId = ResourceLocation.parse("sophisticatedbackpacks:backpack");
            if (!BuiltInRegistries.ITEM.containsKey(backpackId)) {
                npcSpeech(player, "§eA mochila do kit de exploração está indisponível. Procure a equipe do servidor e volte para receber sua licença.");
                return true;
            }
            if (!recordMilestone(player,"licenca_porto")) return true;
            for (var item : List.of(new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE),
                    new ItemStack(net.minecraft.world.item.Items.IRON_AXE), new ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL),
                    new ItemStack(net.minecraft.world.item.Items.WHITE_BED),
                    new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobblemon:poke_ball")),8),
                    new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobblemon:potion")),3),
                    new ItemStack(BuiltInRegistries.ITEM.get(backpackId))))
                player.getInventory().placeItemBackInInventory(item);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("§bLicença de Explorador • /rtp")));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("§6Mundo aberto desbloqueado!")));
            player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS,1,1);
            player.serverLevel().sendParticles(player,net.minecraft.core.particles.ParticleTypes.FIREWORK,true,player.getX(),player.getY()+1,player.getZ(),32,.6,.6,.6,.08);
            npcSpeech(player, DialogueTexts.text("visita.p02.licenca", "Estradas abertas! Explore e construa com /rtp. Salve sua casa antes de voltar. Para continuar os desafios, abra Celular → Jornada. Seu limite de treino é 25."));
            return true;
        }
        if (JourneyBridge.inExpedition(player)) return false;
        // P02 must always check and issue the license kit before any optional items consume a slot.
        for (String id : PortoJourney.visits(npc)) {
            var discovery = service.catalog.fixedById.get(id);
            if (discovery != null && !service.catalog.complete(state,id)) {
                npcSpeech(player, MissionGuidance.directions(DialogueTexts.text("descoberta." + id, discovery.hint())));
                recordMilestone(player,id);
            }
        }
        if (!npc.equals("spawn") && !npc.matches("p0[1-3]")) return false;
        String step=Porto.visit(npc);
        String goal=Porto.next(service.catalog,state);
        if(goal.isEmpty()) return false;
        if(service.catalog.complete(state,step)) return false;
        if (!step.equals(goal)) {
            npcSpeech(player, DialogueTexts.text("proxima." + goal,
                    "Antes desta visita • " + MissionGuidance.directions(service.catalog.fixedById.get(goal).hint())));
            return true;
        }
        if (JourneyBridge.inExpedition(player)) return true;
        npcSpeech(player, Porto.dialogue(npc));
        service.advance(player,Kind.SIGNAL,m->m.id().equals(step));
        return true;
    }

    private static void npcSpeech(ServerPlayer player, String text) {
        text = JourneyRewards.orient(player, text);
        if (!com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.append(player, text)) {
            player.sendSystemMessage(Component.literal(text));
        }
    }

    private void deliverWelcome(ServerPlayer player, MissionDefinition mission) {
        var item = BuiltInRegistries.ITEM.get(mission.reward().item());
        var reward = FieldTools.bonusReward(player,new ItemStack(item,mission.reward().count()));
        var result = claim(player,new MissionPackets.Claim(mission.id(),false,0,revision));
        if (JourneyRewards.supports(player)) return;
        String origin = PortoJourney.visit(mission.id()) ? "Descoberta • " + mission.title() + " • " : "";
        if (result == MissionPackets.Notice.CLAIMED) {
            player.displayClientMessage(Component.literal("§a"+origin+"Recebeu "+reward.getCount()+" × ").append(item.getDescription()), true);
        } else if (result != MissionPackets.Notice.ALREADY_CLAIMED) {
            player.displayClientMessage(Component.literal("§e"+origin+"Prêmio guardado no celular."), true);
        }
    }

    private void reserveLeague(ServerPlayer player, String id) {
        var saved = player.getAttachedOrElse(RESERVED,List.of());
        if (saved.contains(id)) return;
        var ids = new ArrayList<>(saved);
        ids.add(id);
        player.setAttached(RESERVED,List.copyOf(ids));
        if (!JourneyRewards.supports(player))
            player.displayClientMessage(Component.literal("§6Liga • Prêmio garantido para o fim da tentativa."), true);
    }

    private void releaseLeague(ServerPlayer player) {
        var ids = player.getAttachedOrElse(RESERVED,List.of());
        if (ids.isEmpty() || player.tickCount < 20 || !permanentInventoryAvailable(player)) return;
        var retry = new ArrayList<String>();
        boolean pendingSpace = false;
        int received = 0;
        for (String id : ids) {
            var m = catalog.fixedById.get(id);
            if (m == null || !PortoJourney.LEAGUE.contains(id)) { retry.add(id); continue; }
            // Use each original mission receipt. The two-ball rewards stay separate for bonus purposes.
            switch (claim(player,new MissionPackets.Claim(id,false,0,revision))) {
                case CLAIMED -> received += m.reward().count();
                case ALREADY_CLAIMED -> { }
                case FULL_INVENTORY -> pendingSpace = true;
                default -> retry.add(id);
            }
        }
        if (retry.size() == ids.size()) return;
        player.setAttached(RESERVED,List.copyOf(retry));
        if (JourneyRewards.supports(player)) {
            if (received > 0) JourneyRewards.send(player, "league_received",
                    Map.of("quantidade", Integer.toString(received)), ChatFormatting.GREEN);
            if (pendingSpace) JourneyRewards.send(player, "league_stored",
                    Map.of("caminho", JourneyRewards.route(true)), ChatFormatting.YELLOW);
        } else if (received > 0 || pendingSpace) player.displayClientMessage(Component.literal("§6Liga • "
                + (received > 0 ? "§aVocê recebeu " + received + " Great Balls. " : "")
                + (pendingSpace ? "§eLibere espaço. " + MissionGuidance.STORED : "")), !pendingSpace);
        if (subscribed(player.getUUID())) queue(player.getUUID(), MissionPackets.Notice.NONE);
    }

    /** Server API for the installed RCT campaign. Never accept milestone IDs from clients. */
    public static Set<String> journeyProgress(ServerPlayer player) {
        Missions service = journeyService(player);
        MissionState state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        Set<String> result = new HashSet<>();
        for (String id : state.fixed().keySet()) if (service.catalog.complete(state, id)) result.add(id);
        if (Porto.enabled(service.catalog)) result.add("porto_ativo");
        return Set.copyOf(result);
    }

    public static void syncJourney(ServerPlayer player) {
        Missions service = journeyService(player);
        // Reevaluate derived milestones after a catalog change, without faking a capture or battle.
        service.advance(player, Kind.SIGNAL, ignored -> false);
        JourneyBridge.sync(player, service.catalog, player.getAttachedOrElse(PROGRESS, MissionState.EMPTY));
    }

    /** The Diary and the trail share the same, once-only starter reward. */
    public static String starterSupplies(ServerPlayer player, boolean take) {
        Missions service = journeyService(player);
        if (JourneyBridge.inExpedition(player)) return "EXPEDITION";
        if (Cobblemon.INSTANCE.getStorage().getParty(player).isEmpty()) return "INCOMPLETE";
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        if (state.progress("parceiro", false).claimed()) return "ALREADY_CLAIMED";
        if (!service.catalog.unlocked(state,service.catalog.fixedById.get("parceiro"))) return "INCOMPLETE";
        if (!take) return "READY";
        if (!service.catalog.complete(state, "parceiro")) service.advance(player, Kind.PARTY, mission -> true);
        if (player.getAttachedOrElse(PROGRESS,MissionState.EMPTY).progress("parceiro",false).claimed()) return "CLAIMED";
        var result = service.claim(player, new MissionPackets.Claim("parceiro", false, 0, service.revision));
        if (service.subscribed(player.getUUID())) service.queue(player.getUUID(), result);
        return result.name();
    }

    public static boolean temporaryInventory(ServerPlayer player) { return JourneyBridge.inExpedition(player); }

    public static void updateTrail(ServerPlayer player, boolean card, String status, String objective) {
        Missions service = journeyService(player);
        if (objective.matches("rota_5[0-4]")) service.trailRetries.put(player.getUUID(), objective);
        else service.trailRetries.remove(player.getUUID());
        if (ServerPlayNetworking.canSend(player, MissionPackets.Trail.TYPE)) {
            ServerPlayNetworking.send(player, new MissionPackets.Trail(card, status, objective));
        }
        if (service.subscribed(player.getUUID())) service.queue(player.getUUID(), MissionPackets.Notice.NONE);
    }

    private static Missions journeyService(ServerPlayer player) {
        Missions service = active;
        if (service == null || service.server != player.getServer() || !service.server.isSameThread()
                || service.catalog == null || !(service.catalog.fixedById.containsKey("prova_patio") || service.catalog.fixedById.containsKey("rota_54")))
            throw new IllegalStateException("Instale o catálogo da Jornada de nível 100.");
        return service;
    }

    private void loadOnStart() {
        DialogueTexts.reset();
        try {
            DialogueTexts.reload();
        } catch (IOException error) {
            LOGGER.warn("Diálogos externos inválidos. Usando textos padrão.", error);
        }
        try {
            missionTrail.reload();
        } catch (IOException error) {
            LOGGER.warn("Malha externa do Porto inválida. Usando a malha do mod.", error);
            try {
                missionTrail.loadBundled();
            } catch (IOException bundled) {
                LOGGER.error("Não foi possível abrir a malha do Porto", bundled);
            }
        }
        try {
            replaceConfig(MissionConfig.load());
        } catch (IOException error) {
            LOGGER.warn("Could not load {}. Using the bundled missions: {}", MissionConfig.path(), error.getMessage());
            try {
                replaceConfig(MissionConfig.defaults());
            } catch (IOException invalidTemplate) {
                LOGGER.error("Could not load the bundled missions", invalidTemplate);
            }
        }
    }

    private void replaceConfig(MissionConfig config) {
        catalog = new MissionCatalog(config);
        cachedCycle = null;
        revision++;
        viewers.forEach(player -> queue(player, MissionPackets.Notice.NONE));
        hudViewers.forEach(player -> queue(player, MissionPackets.Notice.NONE));
        LOGGER.info("Loaded {} fixed missions and {} daily templates", config.fixed().size(), config.daily().size());
    }

    private void capture(ServerPlayer player, Pokemon pokemon) {
        if (!TrainerProfiles.capture(player, pokemon)) return;
        String goal=Porto.next(catalog,player.getAttachedOrElse(PROGRESS,MissionState.EMPTY));
        if (!goal.isEmpty() && !goal.equals("primeira_captura"))
            player.sendSystemMessage(Component.literal("§ePokémon capturado! Para a campanha, termine o passeio antes de capturar outro. Próximo passo: "+catalog.fixedById.get(goal).title()));
        var species = pokemon.getSpecies().getResourceIdentifier();
        advance(player, MissionDefinition.Kind.CAPTURE, mission -> {
            var objective = mission.objective();
            if (objective.species().isPresent() && !objective.species().get().equals(species)) {
                return false;
            }
            if (objective.pokemonType().isEmpty()) {
                return true;
            }
            String type = objective.pokemonType().get();
            for (ElementalType element : pokemon.getTypes()) {
                if (type.equalsIgnoreCase(element.getName())) {
                    return true;
                }
            }
            return false;
        });
    }

    private void victory(BattleVictoryEvent event) {
        EnumSet<ActorType> opponents = EnumSet.noneOf(ActorType.class);
        event.getLosers().forEach(actor -> opponents.add(actor.getType()));
        Set<UUID> counted = new HashSet<>();
        for (var winner : event.getWinners()) {
            if (winner instanceof PlayerBattleActor actor) {
                ServerPlayer player = actor.getEntity();
                if (player != null && player.getServer() == server && counted.add(player.getUUID())) {
                    if (!TrainerProfiles.victory(player, event.getBattle().getBattleId(),
                            opponents.contains(ActorType.WILD) || opponents.contains(ActorType.NPC), actor.getPokemonList())) continue;
                    advance(player, MissionDefinition.Kind.BATTLE_WIN, mission -> switch (mission.objective().opponent()) {
                        case ANY -> true;
                        case WILD -> opponents.contains(ActorType.WILD);
                        case NPC -> opponents.contains(ActorType.NPC);
                        case PLAYER -> opponents.contains(ActorType.PLAYER);
                    });
                }
            }
        }
    }

    private void advance(ServerPlayer player, MissionDefinition.Kind kind, Predicate<MissionDefinition> matches) {
        if (catalog == null) {
            return;
        }
        MissionState stored = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        MissionState current = currentState(player, stored, cycleAt(Instant.now()));
        MissionState updated = catalog.advance(current, kind, matches);
        if (updated != stored) {
            player.setAttached(PROGRESS, updated);
            if (current.fixed() != updated.fixed()) {
                JourneyBridge.sync(player, catalog, updated);
                for (var mission : catalog.fixedFor(kind)) {
                    notifyCompletion(player, current, updated, mission, false);
                }
            }
            if (current.daily() != updated.daily()) {
                int limit = raidLimit();
                if (limit > 0 && JourneyRewards.supports(player)
                        && updated.daily().orElseThrow().earned(limit) > current.daily().orElseThrow().earned(limit)) {
                    player.sendSystemMessage(Component.literal("Chave de raid disponível em /jornada → "
                            + com.pedrodalben.bigminecraftaddons.phone.PhoneConfig.journeyRewardsLabel() + " → Escolher chave de raid. Resgate até meia-noite de Brasília.")
                            .withStyle(ChatFormatting.GOLD));
                }
                updated.daily().ifPresent(board -> board.missions().forEach(mission ->
                        notifyCompletion(player, current, updated, mission, true)));
            }
            if (subscribed(player.getUUID())) {
                queue(player.getUUID(), MissionPackets.Notice.NONE);
            }
        }
    }

    private static final List<String> EXPEDITION_VISITS = List.of("porto_dungeon", "porto_safari");

    /** The Farol report uses the same one-time receipt as the in-world notification. */
    public static String takeExpeditionCompletion(ServerPlayer player, String id) {
        var queued = player.getAttachedOrElse(EXPEDITION_COMPLETIONS, List.of());
        var next = PendingStories.acknowledge(queued, id);
        if (next == queued) return "";
        player.setAttached(EXPEDITION_COMPLETIONS, next);
        String fallback = id.equals("porto_dungeon")
                ? "Visita ao Farol registrada. Próximo objetivo no Celular → Jornada."
                : "Primeira visita ao Safári registrada. Próximo objetivo no Celular → Jornada.";
        return DialogueTexts.text("conclusao." + id, fallback);
    }

    private void queueCompletion(ServerPlayer player, MissionDefinition mission) {
        String text = "Parabéns! Você concluiu a missão «" + mission.title() + "».";
        var queued = new ArrayList<>(player.getAttachedOrElse(COMPLETED_MISSIONS, List.of()));
        queued.add(text);
        player.setAttached(COMPLETED_MISSIONS, List.copyOf(queued));
    }

    private void showCompletions(int tick) {
        for (var player : server.getPlayerList().getPlayers()) {
            var queued = player.getAttachedOrElse(COMPLETED_MISSIONS, List.of());
            if (queued.isEmpty() || !player.isAlive() || player.isSpectator()
                    || player.containerMenu != player.inventoryMenu || DialogueSessions.active(player)
                    || player.getTags().contains("bbd_result_open") || JourneyBridge.inExpedition(player)
                    || com.cobblemon.mod.common.battles.BattleRegistry.getBattleByParticipatingPlayer(player) != null
                    || tick < completionRetry.getOrDefault(player.getUUID(), tick)) continue;

            // Older saved entries contained a second paragraph; do not redisplay it after upgrading.
            String text = queued.getFirst().split("\\n\\s*\\n", 2)[0];
            if (ServerPlayNetworking.canSend(player, DialogueSessions.Completion.TYPE) && text.length() <= 1000) {
                ServerPlayNetworking.send(player, new DialogueSessions.Completion(text));
            } else {
                player.displayClientMessage(Component.literal(text), true);
            }
            player.setAttached(COMPLETED_MISSIONS, List.copyOf(queued.subList(1, queued.size())));
            completionRetry.put(player.getUUID(), tick + 120);
        }
    }

    private void notifyCompletion(ServerPlayer player, MissionState before, MissionState after,
                                  MissionDefinition mission, boolean daily) {
        int required = mission.objective().count();
        if (mission.objective().type() != Kind.READ && before.progress(mission.id(), daily).count() < required
                && after.progress(mission.id(), daily).count() >= required) {
            String cycle = daily ? Long.toString(after.daily().orElseThrow().day()) : "fixed";
            String id = mission.id();
            if (!daily && Porto.enabled(catalog)) {
                if (EXPEDITION_VISITS.contains(id)) {
                    var queue = player.getAttachedOrElse(EXPEDITION_COMPLETIONS, List.of());
                    player.setAttached(EXPEDITION_COMPLETIONS, PendingStories.add(queue, id));
                }
                if (PortoJourney.LEAGUE.contains(id)) reserveLeague(player,id);
                else if (Porto.TOUR.contains(id) || id.equals("licenca_porto")
                        || PortoJourney.victory(id) || PortoJourney.visit(id)) deliverWelcome(player,mission);
                if (!id.equals("insignia_planta") && PortoJourney.victory(id) && !PortoJourney.tale(id).isEmpty())
                    queueStory(player, id, PortoJourney.tale(id));
            }
            if (JourneyRewards.supports(player)) {
                var progress = player.getAttachedOrElse(PROGRESS, after).progress(id, daily);
                if (progress.claimed()) {
                    JourneyRewards.send(player, "received", Map.of("missao", mission.title()), ChatFormatting.GREEN);
                } else if (!daily && player.getAttachedOrElse(RESERVED, List.of()).contains(id)) {
                    JourneyRewards.send(player, "reserved", Map.of("missao", mission.title()), ChatFormatting.GOLD);
                } else {
                    boolean stored = MissionGuidance.automatic(id, daily);
                    var route = JourneyRewards.route(stored);
                    if (player.getTags().contains("bbg_league_active"))
                        route = com.pedrodalben.bigminecraftaddons.phone.PhoneConfig.journeyTexts()
                                .notice("after_league", Map.of("caminho", route));
                    JourneyRewards.send(player, stored ? "stored" : daily ? "daily" : "fixed",
                            Map.of("missao", mission.title(), "caminho", route), ChatFormatting.GREEN);
                }
            } else {
                queueCompletion(player, mission);
            }
            TrainerInbox.post(player, "mission", cycle + "/" + mission.id(), mission.title());
            if (daily || !PortoJourney.newVisit(id)) SeasonProgression.mission(player);
        }
    }

    private void queueStory(ServerPlayer player, String id, String text) {
        if (!ServerPlayNetworking.canSend(player,
                com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.Open.TYPE)) {
            player.sendSystemMessage(Component.literal("§6" + text));
            return;
        }
        var current = player.getAttachedOrElse(PENDING_STORIES, List.of());
        var next = PendingStories.add(current, id);
        if (next != current) player.setAttached(PENDING_STORIES, next);
    }

    private static String storySpeaker(String id, String text) {
        String speaker = switch (id) {
            case "rota_04" -> "Bia";
            case "rota_15" -> "Luna";
            case "rota_18" -> "Miro";
            case "insignia_rocha" -> "Bento";
            case "insignia_sombrio" -> "Noah";
            case "rota_44" -> "Mel";
            case "rota_45" -> "Coral";
            case "rota_46" -> "Cinzas";
            case "rota_47" -> "Aurora";
            case "rota_48" -> "Trovão";
            case "rota_49" -> "Abismo";
            case "rota_54" -> "Campeã";
            default -> "";
        };
        if (!speaker.isEmpty()) return speaker;
        int separator = text.indexOf(" • ");
        if (separator > 0 && separator <= 75) return text.substring(0, separator);
        return "Treinador";
    }

    private void acknowledgeStory(ServerPlayer player, String id) {
        var current = player.getAttachedOrElse(PENDING_STORIES, List.of());
        var next = PendingStories.acknowledge(current, id);
        if (next != current) {
            player.setAttached(PENDING_STORIES, next);
            if (id.equals("insignia_planta")) player.setAttached(EXPLORER_HANDOFF_SEEN, true);
            stories.remove(player.getUUID());
        }
    }

    private void showStories() {
        int tick = server.getTickCount();
        if (tick % 20 != 0) return;
        for (var player : server.getPlayerList().getPlayers()) {
            var pendingStories = player.getAttachedOrElse(PENDING_STORIES, List.of());
            if (Porto.enabled(catalog) && !player.getAttachedOrElse(EXPLORER_HANDOFF_SEEN, false)) {
                var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
                if (catalog.complete(state, "insignia_planta") && !catalog.complete(state, "licenca_porto")) {
                    var next = PendingStories.add(pendingStories, "insignia_planta");
                    if (next != pendingStories) player.setAttached(PENDING_STORIES, next);
                    pendingStories = next;
                }
            }
            if (pendingStories.isEmpty()) {
                stories.remove(player.getUUID());
                continue;
            }
            String id = pendingStories.getFirst();
            String text = PortoJourney.tale(id);
            boolean explorerHandoff = id.equals("insignia_planta");
            if (text.isBlank() || (explorerHandoff && catalog != null
                    && catalog.complete(player.getAttachedOrElse(PROGRESS, MissionState.EMPTY), "licenca_porto"))) {
                acknowledgeStory(player, id);
                continue;
            }
            if (!ServerPlayNetworking.canSend(player,
                    com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.Open.TYPE)) {
                player.sendSystemMessage(Component.literal("§6" + text));
                acknowledgeStory(player, id);
                continue;
            }
            var timer = stories.get(player.getUUID());
            if (timer == null || !timer.id.equals(id)) {
                timer = new StoryTimer(id, tick);
                stories.put(player.getUUID(), timer);
            }
            if (tick - timer.retryAt < 0 || !player.isAlive() || player.isSpectator()
                    || player.containerMenu != player.inventoryMenu
                    || com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.active(player)
                    || com.cobblemon.mod.common.battles.BattleRegistry.getBattleByParticipatingPlayer(player) != null) continue;

            String speaker = storySpeaker(id, text);
            var trainer = explorerHandoff ? null : player.serverLevel().getEntities(player, player.getBoundingBox().inflate(6),
                    entity -> BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals("rctmod:trainer")
                            && entity.getName().getString().toLowerCase(Locale.ROOT).contains(speaker.toLowerCase(Locale.ROOT)))
                    .stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
            if (!explorerHandoff && trainer == null && tick - timer.queuedAt < 600) continue;
            String prefix = speaker + " • ";
            String speech = text.startsWith(prefix) ? text.substring(prefix.length()) : text;
            var scheduled = timer;
            timer.retryAt = tick + 200;
            Runnable completed = () -> acknowledgeStory(player, id);
            Runnable busy = () -> { if (stories.get(player.getUUID()) == scheduled) scheduled.retryAt = server.getTickCount() + 40; };
            Runnable cancelled = () -> { if (stories.get(player.getUUID()) == scheduled) scheduled.retryAt = server.getTickCount() + 1200; };
            if (trainer != null) {
                com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.openEntity(
                        player, trainer, speaker, speech, completed, busy, cancelled);
            } else {
                com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions.openNarration(
                        player, explorerHandoff ? "Missão concluída" : "Relato de " + speaker,
                        speech, completed, busy, cancelled);
            }
        }
    }

    private MissionCycle cycleAt(Instant now) {
        if (cachedCycle == null || !cachedCycle.contains(now)) {
            cachedCycle = MissionCycle.at(now, catalog.config.timezone(), catalog.config.resetTime());
        }
        return cachedCycle;
    }

    private MissionState currentState(ServerPlayer player, MissionState stored, MissionCycle cycle) {
        stored=Porto.migrate(catalog,stored);
        if (stored.daily().isPresent() && stored.daily().get().day() >= cycle.day()) {
            return stored;
        }
        return stored.withDaily(catalog.assign(player.getUUID(), cycle.day()));
    }

    private void requestClaim(ServerPlayer player, MissionPackets.Claim request) {
        UUID id = player.getUUID();
        int tick = server.getTickCount();
        if (!viewers.contains(id) || tick - nextClaim.getOrDefault(id, tick) < 0) return;
        nextClaim.put(id, tick + 4);
        var result = claim(player, request);
        if (JourneyRewards.supports(player)) JourneyRewards.result(player, result);
        queue(id, result);
    }

    private static Missions missionService(ServerPlayer player) {
        var service = active;
        return service != null && service.server == player.getServer() && service.server.isSameThread()
                && service.catalog != null ? service : null;
    }

    static MissionPackets.Board rewardBoard(ServerPlayer player) {
        var service = missionService(player);
        return service == null ? null : service.boardFor(player, Instant.now(), MissionPackets.Notice.NONE);
    }

    private int raidLimit() {
        if (!Porto.enabled(catalog)) return 0;
        var config = catalog.config;
        return config.timezone().getId().equals("America/Sao_Paulo")
                && config.resetTime().equals(java.time.LocalTime.MIDNIGHT) ? config.dailyRaidKeys() : 0;
    }

    public static int dailyRaidLimit(ServerPlayer player) {
        var service = missionService(player);
        return service == null ? 0 : service.raidLimit();
    }

    static DailyRaidKeys.Offer raidOffer(ServerPlayer player, MissionPackets.Board opened) {
        var service = missionService(player);
        if (service == null || service.raidLimit() == 0 || service.revision != opened.revision()
                || service.cycleAt(Instant.now()).day() != opened.day()) return null;
        var daily = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY).daily().orElse(null);
        return daily == null || daily.day() != opened.day() ? null
                : new DailyRaidKeys.Offer(daily, service.raidLimit());
    }

    static MissionPackets.Notice claimRaidKey(ServerPlayer player, MissionPackets.Board opened, int ordinal, int tier) {
        if (!permanentInventoryAvailable(player) || !player.isAlive() || player.isSpectator()
                || !JourneyRewards.supports(player)) return MissionPackets.Notice.EXPEDITION;
        var offer = raidOffer(player, opened);
        if (offer == null) return MissionPackets.Notice.CHANGED;
        return deliverRaidKey(player, offer, ordinal, tier, DailyRaidKeys.maxTier(player));
    }

    private static MissionPackets.Notice deliverRaidKey(ServerPlayer player, DailyRaidKeys.Offer offer,
                                                         int ordinal, int tier, int maxTier) {
        var current = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        if (current.daily().orElse(null) != offer.board()) return MissionPackets.Notice.CHANGED;
        var next = offer.board().redeem(offer.limit(), offer.board().day(), ordinal, tier, maxTier);
        if (next == offer.board()) return MissionPackets.Notice.CHANGED;
        var state = current.withDaily(next);
        var key = new ItemStack(com.pedrodalben.bigminecraftaddons.raid.RaidKeyItem.forTier(tier));
        if (!deliverReward(player.getInventory(), key)) return MissionPackets.Notice.FULL_INVENTORY;
        player.setAttached(PROGRESS, state);
        return MissionPackets.Notice.CLAIMED;
    }

    static boolean rewardClaimBlocked(ServerPlayer player) {
        return JourneyBridge.inExpedition(player) || player.getTags().contains("bbg_league_active");
    }

    static void claimPhoneReward(ServerPlayer player, MissionPackets.Claim request) {
        var service = missionService(player);
        if (service == null || !JourneyRewards.supports(player) || !player.isAlive() || player.isSpectator()) return;
        if (!request.daily()) {
            var mission = service.catalog.fixedById.get(request.id());
            if (mission == null || mission.reward().count() == 0) {
                JourneyRewards.result(player, MissionPackets.Notice.CHANGED);
                return;
            }
        }
        var result = service.claim(player, request);
        JourneyRewards.result(player, result);
        if (service.subscribed(player.getUUID())) service.queue(player.getUUID(), MissionPackets.Notice.NONE);
    }

    public static void openedPhoneJourney(ServerPlayer player) {
        var service = missionService(player);
        if (service == null || JourneyBridge.inExpedition(player)) return;
        if (Porto.enabled(service.catalog)) player.addTag("bma_ui_jornada");
        service.advance(player, Kind.OPEN_DIARY, mission -> true);
    }

    public static String trainerRankSummary(ServerPlayer player) {
        return JourneyBridge.profile(player);
    }

    /** Read-only, recipient-scoped lookup for the optional server sidebar. Never creates a daily board. */
    public static List<String> sidebarObjective(ServerPlayer player, String key) {
        var service = missionService(player);
        if (service == null || service.catalog == null || !service.server.isSameThread()) return List.of();
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        return MissionNoticeLookup.pin(service.catalog, state, key, service.cycleAt(Instant.now()).day())
                .map(result -> {
                    var mission = result.mission();
                    int goal = mission.objective().count();
                    int current = Math.min(goal, result.progress().count());
                    String hint = current >= goal ? MissionGuidance.claim(mission.id(), result.daily())
                            : mission.hint().isBlank() ? objectiveDescription(mission)
                            : MissionGuidance.hint(mission.id(), result.daily(), mission.hint());
                    return List.of(mission.title(), current + "/" + goal, JourneyRewards.orient(player, hint));
                }).orElse(List.of());
    }

    public record NoticeDetail(String description, String status, boolean visit, boolean daily) {}

    /** Looks up the recipient's own progress without assigning a new daily board. */
    public static java.util.Optional<NoticeDetail> noticeDetail(ServerPlayer player, String noticeId) {
        var service = active;
        if (player == null || service == null || service.server != player.getServer() || service.catalog == null)
            return java.util.Optional.empty();
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        long currentDay = service.cycleAt(Instant.now()).day();
        return MissionNoticeLookup.find(service.catalog, state, noticeId, currentDay).map(result -> {
            var mission = result.mission();
            boolean visit = !result.daily() && PortoJourney.visit(mission.id());
            String description = mission.hint().isBlank() ? objectiveDescription(mission)
                    : MissionGuidance.hint(mission.id(), result.daily(), mission.hint());
            if (result.currentCatalog()) description = "Esta diária pode ter mudado. Orientação no catálogo atual: " + description;
            String status = MissionNoticeLookup.status(result);
            return new NoticeDetail(JourneyRewards.orient(player, description),
                    JourneyRewards.orient(player, status), visit, result.daily());
        });
    }

    private static String objectiveDescription(MissionDefinition mission) {
        int count = mission.objective().count();
        return switch (mission.objective().type()) {
            case CAPTURE -> "Capture " + count + " Pokémon" + mission.objective().species().map(id -> " da espécie " + id.getPath().replace('_', ' ')).orElse("") + mission.objective().pokemonType().map(type -> " do tipo " + type).orElse("") + ".";
            case BATTLE_WIN -> "Vença " + count + " batalha(s) contra " + switch (mission.objective().opponent()) {
                case WILD -> "Pokémon selvagens"; case NPC -> "treinadores NPC";
                case PLAYER -> "outros jogadores"; case ANY -> "adversários";
            } + ".";
            case EVOLVE -> "Evolua " + count + " Pokémon.";
            case HATCH -> "Choque " + count + " ovo(s) de Pokémon.";
            case TRADE -> "Faça " + count + " troca(s) de Pokémon.";
            case FISH -> "Pesque " + count + " vez(es).";
            case MEGA -> "Faça " + count + " megaevolução(ões).";
            case LEVEL_UP -> "Faça seus Pokémon subirem de nível " + count + " vez(es).";
            case RAID_ENTER -> "Entre em " + count + " raid(s).";
            case RAID_WIN -> "Vença " + count + " raid(s).";
            case OPEN_DIARY -> "Abra o Diário da Jornada.";
            case PARTY -> "Prepare sua equipe de Pokémon.";
            case READ -> "Leia as informações na Jornada.";
            case MILESTONE, SIGNAL -> "Confira os detalhes e próximos objetivos na Jornada.";
        };
    }

    /** Server-selected next available objective and its current progress for the phone home. */
    public static String objectiveForPhone(ServerPlayer player) {
        var service = active;
        if (service == null || service.server != player.getServer() || service.catalog == null) return "Indisponível";
        var objective = service.phoneObjective(player);
        if (objective == null) return "Nenhuma missão ativa";
        String title = objective.mission().title().replace('\n', ' ').replace('\r', ' ');
        if (title.length() > 200) {
            int end = Character.isHighSurrogate(title.charAt(199)) ? 199 : 200;
            title = title.substring(0, end);
        }
        return title + " • " + objective.progress() + "/" + objective.mission().objective().count();
    }

    public static String objectiveProgressForPhone(ServerPlayer player) {
        var service = active;
        if (service == null || service.server != player.getServer() || service.catalog == null) return "0";
        var objective = service.phoneObjective(player);
        if (objective == null || objective.mission().objective().count() <= 0) return "0";
        return Float.toString((float) objective.progress() / objective.mission().objective().count());
    }

    private record PhoneObjective(MissionDefinition mission, int progress) {}

    private PhoneObjective phoneObjective(ServerPlayer player) {
        var stored = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        var state = currentState(player, stored, cycleAt(Instant.now()));
        String next = Porto.next(catalog, state);
        var mission = catalog.fixedById.get(next);
        boolean daily = false;
        if (mission == null) {
            mission = catalog.config.fixed().stream()
                    .filter(entry -> catalog.unlocked(state, entry) && !catalog.complete(state, entry.id()))
                    .findFirst().orElse(null);
        }
        if (mission == null) {
            mission = state.daily().stream().flatMap(board -> board.missions().stream())
                    .filter(entry -> !state.progress(entry.id(), true).claimed()
                            && state.progress(entry.id(), true).count() < entry.objective().count())
                    .findFirst().orElse(null);
            daily = mission != null;
        }
        if (mission == null) return null;
        int progress = Math.min(state.progress(mission.id(), daily).count(), mission.objective().count());
        return new PhoneObjective(mission, progress);
    }

    public static String trainerBadges(ServerPlayer player) {
        var service = active;
        if (service == null || service.server != player.getServer() || service.catalog == null) return "";
        var state = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        return service.catalog.config.fixed().stream()
                .filter(mission -> mission.id().startsWith("insignia_") && service.catalog.complete(state, mission.id()))
                .map(MissionDefinition::title)
                .collect(java.util.stream.Collectors.joining(" • "));
    }

    private MissionPackets.Notice claim(ServerPlayer player, MissionPackets.Claim request) {
        if (catalog == null) {
            return MissionPackets.Notice.UNAVAILABLE;
        }
        MissionState stored = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        MissionState current = currentState(player, stored, cycleAt(Instant.now()));
        MissionState.DailyBoard daily = current.daily().orElseThrow();
        if (request.revision() != revision || (request.daily() && request.day() != daily.day())) {
            return MissionPackets.Notice.CHANGED;
        }
        MissionDefinition mission = request.daily()
                ? daily.missions().stream().filter(candidate -> candidate.id().equals(request.id())).findFirst().orElse(null)
                : catalog.fixedById.get(request.id());
        if (mission == null) {
            return MissionPackets.Notice.CHANGED;
        }
        MissionState.Progress progress = current.progress(mission.id(), request.daily());
        if (progress.claimed()) {
            return MissionPackets.Notice.ALREADY_CLAIMED;
        }
        if (!catalog.unlocked(current, mission) && !catalog.complete(current, mission.id())) {
            return MissionPackets.Notice.INCOMPLETE;
        }
        if (mission.objective().type() == Kind.READ) {
            player.setAttached(PROGRESS, current.claim(mission.id(), false));
            if (!JourneyRewards.supports(player)) queueCompletion(player, mission);
            return MissionPackets.Notice.READ;
        }
        if (JourneyBridge.inExpedition(player) || player.getTags().contains("bbg_league_active")) return MissionPackets.Notice.EXPEDITION;
        if (progress.count() < mission.objective().count()) {
            return MissionPackets.Notice.INCOMPLETE;
        }
        var item = BuiltInRegistries.ITEM.get(mission.reward().item());
        if (item == Items.AIR) {
            return MissionPackets.Notice.UNAVAILABLE;
        }
        ItemStack reward = FieldTools.bonusReward(player, new ItemStack(item, mission.reward().count()));
        Inventory inventory = player.getInventory();
        if (!deliverReward(inventory, reward)) {
            return MissionPackets.Notice.FULL_INVENTORY;
        }
        String key = (request.daily() ? "daily/" : "") + mission.id();
        var saved = player.getAttachedOrElse(BONUSES, Map.of());
        if (reward.getCount() != mission.reward().count() || saved.containsKey(key)) {
            var amounts = new HashMap<>(saved);
            if (reward.getCount() != mission.reward().count()) amounts.put(key,reward.getCount());
            else amounts.remove(key);
            player.setAttached(BONUSES,Map.copyOf(amounts));
        }
        player.setAttached(PROGRESS, current.claim(mission.id(), request.daily()));
        return MissionPackets.Notice.CLAIMED;
    }

    public static boolean permanentInventoryAvailable(ServerPlayer player) {
        var server = player.getServer();
        return server != null && server.isSameThread() && server.getPlayerList().getPlayer(player.getUUID()) == player
                && !JourneyBridge.inExpedition(player) && !player.getTags().contains("bbg_league_active");
    }

    /** Use the permanent inventory and apply all slot changes only if the item fits. */
    public static boolean tryDeliverItem(ServerPlayer player, ItemStack reward) {
        return !reward.isEmpty() && permanentInventoryAvailable(player)
                && deliverReward(player.getInventory(), reward);
    }

    private static boolean deliverReward(Inventory inventory, ItemStack reward) {
        int toFit = reward.getCount();
        int stackLimit = Math.min(inventory.getMaxStackSize(), reward.getMaxStackSize());
        var changes = new ArrayList<SlotUpdate>();
        for (int slot = 0; slot < inventory.items.size() && toFit > 0; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item.isEmpty() || ItemStack.isSameItemSameComponents(item, reward)) {
                int added = Math.min(toFit, stackLimit - item.getCount());
                if (added > 0) {
                    changes.add(new SlotUpdate(slot, reward.copyWithCount(item.getCount() + added)));
                    toFit -= added;
                }
            }
        }
        if (toFit > 0) {
            return false;
        }
        changes.forEach(change -> inventory.setItem(change.slot, change.stack));
        inventory.setChanged();
        return true;
    }

    private record SlotUpdate(int slot, ItemStack stack) {}

    private void watch(ServerPlayer player, boolean enabled) {
        UUID id = player.getUUID();
        if (enabled && ServerPlayNetworking.canSend(player, MissionPackets.Board.TYPE)) {
            int tick = server.getTickCount();
            if (viewers.add(id) && catalog != null && tick - nextInspection.getOrDefault(id, tick) >= 0) {
                nextInspection.put(id, tick + 20);
                if (!Porto.enabled(catalog)) advance(player, Kind.OPEN_DIARY, mission -> true);
                if (!Cobblemon.INSTANCE.getStorage().getParty(player).isEmpty()) {
                    advance(player, Kind.PARTY, mission -> true);
                }
                JourneyBridge.inspect(player, catalog, player.getAttachedOrElse(PROGRESS, MissionState.EMPTY));
            }
            queue(id, MissionPackets.Notice.NONE);
        } else {
            unwatch(id);
        }
    }

    private void unwatch(UUID id) {
        viewers.remove(id);
        if (!subscribed(id)) pending.remove(id);
    }

    private void watchHud(ServerPlayer player, boolean enabled) {
        UUID id = player.getUUID();
        if (enabled && ServerPlayNetworking.canSend(player, MissionPackets.Board.TYPE)) {
            if (hudViewers.add(id)) sendStatus(player, serverStatus());
            queue(id, MissionPackets.Notice.NONE);
        } else {
            hudViewers.remove(id);
            if (!subscribed(id)) pending.remove(id);
        }
    }

    private boolean subscribed(UUID id) {
        return viewers.contains(id) || hudViewers.contains(id);
    }

    private void queue(UUID id, MissionPackets.Notice notice) {
        pending.merge(id, notice, (old, next) ->
                next == MissionPackets.Notice.NONE || old == MissionPackets.Notice.CLAIMED ? old : next);
    }

    private void flush() {
        int tick = server.getTickCount();
        if (tick % 20 == 0) showCompletions(tick);
        showStories();
        if (tick % 6 == 0) {
            for (var player : server.getPlayerList().getPlayers()) {
                var id = player.getUUID();
                missionTrail.tick(player, Porto.enabled(catalog) && hudViewers.contains(id) ? catalog : null,
                        player.getAttachedOrElse(PROGRESS, MissionState.EMPTY), trailRetries.get(id));
                missionTrail.tickMap(player, Porto.enabled(catalog));
            }
        }
        if (tick%20==0 && Porto.enabled(catalog)) {
            for (var p : server.getPlayerList().getPlayers()) {
                releaseLeague(p);
                var state=p.getAttachedOrElse(PROGRESS,MissionState.EMPTY);
                if ("parceiro".equals(Porto.next(catalog,state)) && !JourneyBridge.inExpedition(p)
                        && !Cobblemon.INSTANCE.getStorage().getParty(p).isEmpty()) advance(p,Kind.PARTY,m -> true);
            }
        }
        if (!hudViewers.isEmpty() && tick % 20 == 0) {
            var status = serverStatus();
            if (!status.equals(lastStatus)) {
                lastStatus = status;
                for (UUID id : hudViewers) {
                    sendStatus(server.getPlayerList().getPlayer(id), status);
                }
            }
        }
        if (pending.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            var update = iterator.next();
            UUID id = update.getKey();
            if (tick - nextSync.getOrDefault(id, tick) < 0) continue;
            iterator.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && ServerPlayNetworking.canSend(player, MissionPackets.Board.TYPE)) {
                nextSync.put(id, tick + 5);
                ServerPlayNetworking.send(player, boardFor(player, now, update.getValue()));
            }
        }
    }

    private MissionPackets.ServerStatus serverStatus() {
        String title = server.getMotd().lines().findFirst().orElse("").strip();
        int end = title.offsetByCodePoints(0, Math.min(60, title.codePointCount(0, title.length())));
        var players = server.getPlayerList();
        return new MissionPackets.ServerStatus(title.substring(0, end), players.getPlayerCount(), players.getMaxPlayers());
    }

    private static void sendStatus(ServerPlayer player, MissionPackets.ServerStatus status) {
        if (player != null && ServerPlayNetworking.canSend(player, MissionPackets.ServerStatus.TYPE)) {
            ServerPlayNetworking.send(player, status);
        }
    }

    private MissionPackets.Board boardFor(ServerPlayer player, Instant now, MissionPackets.Notice notice) {
        if (catalog == null) {
            return new MissionPackets.Board(0, 0, 0, "", MissionPackets.Notice.NONE, "", List.of());
        }
        MissionCycle cycle = cycleAt(now);
        MissionState stored = player.getAttachedOrElse(PROGRESS, MissionState.EMPTY);
        MissionState current = currentState(player, stored, cycle);
        if (stored != current) {
            player.setAttached(PROGRESS, current);
        }
        var daily = current.daily().orElseThrow();
        var entries = new ArrayList<MissionPackets.Entry>(daily.missions().size() + catalog.config.fixed().size());
        var bonuses=player.getAttachedOrElse(BONUSES,Map.of());
        boolean legacy = !JourneyRewards.supports(player);
        daily.missions().forEach(mission -> entries.add(entry(bonuses,mission, current.progress(mission.id(), true), true, "", legacy)));
        catalog.config.fixed().forEach(mission -> entries.add(entry(bonuses,mission, current.progress(mission.id(), false), false, catalog.lockReason(current, mission), legacy)));

        var zone = catalog.config.timezone();
        Instant reset = daily.day() == cycle.day() ? cycle.resetsAt()
                : MissionCycle.resetAfter(daily.day(), zone, catalog.config.resetTime());
        return new MissionPackets.Board(revision, daily.day(), Math.max(0, reset.toEpochMilli() - now.toEpochMilli()),
                RESET_DATE.format(reset.atZone(zone)), notice, JourneyBridge.profile(player), entries);
    }

    private static MissionPackets.Entry entry(Map<String,Integer> bonuses, MissionDefinition mission, MissionState.Progress progress, boolean daily, String lock, boolean legacy) {
        int goal = mission.objective().count();
        int count = progress.claimed() ? goal : Math.min(goal, progress.count());
        return new MissionPackets.Entry(mission.id(), daily, mission.title(), goal, count, mission.reward().item(),
                progress.claimed() ? bonuses.getOrDefault((daily ? "daily/" : "")+mission.id(),mission.reward().count())
                        : mission.reward().count(), progress.claimed(), mission.group(),
                legacy ? MissionGuidance.legacyHint(mission.hint()) : mission.hint(), lock);
    }
}
