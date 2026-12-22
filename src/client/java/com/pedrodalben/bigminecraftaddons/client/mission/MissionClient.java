package com.pedrodalben.bigminecraftaddons.client.mission;

import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.MissionGuidance;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

public final class MissionClient {
    private static final SystemToast.SystemToastId CLAIM_TOAST = new SystemToast.SystemToastId(3000);
    private static final Pattern LEGACY_CARD = Pattern.compile("\\bCard\\b");
    private static MissionPackets.Board board;
    private static MissionPackets.ServerStatus serverStatus;
    private static MissionPackets.Feedback feedback;
    private static ClientLanguage rewardLanguage;
    private static boolean watching;
    private static boolean hudWatching;
    private static boolean claiming;
    private static long receivedAt;
    private static long lastRequest;
    private static long claimSentAt;

    private MissionClient() {}

    private static MissionPackets.MapGuide mapGuide;
    public static MissionPackets.MapGuide mapGuide() { return mapGuide; }
    private static MissionPackets.TrailFocus trailFocus;
    private static String sentSelection;
    private static MissionPackets.Trail trail;
    public static MissionPackets.Trail trail() { return trail; }

    public static void init() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return BigMinecraftAddons.id("mission_reward_language");
            }

            @Override
            public void onResourceManagerReload(ResourceManager resources) {
                rewardLanguage = ClientLanguage.loadFrom(resources, List.of("pt_br"), false);
            }
        });
        ClientPlayConnectionEvents.INIT.register((handler, client) -> feedback = null);
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.Feedback.TYPE,
                (packet, context) -> feedback = packet);
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.MapGuide.TYPE,
                (packet, context) -> mapGuide = packet);
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.TrailFocus.TYPE,
                (packet, context) -> trailFocus = packet);
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.Trail.TYPE, (packet, context) -> trail = packet);
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.ServerStatus.TYPE,
                (packet, context) -> serverStatus = packet);
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            if (level.isClientSide && trail != null && !trail.cardUnlocked()
                    && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("rctmod:trainer_card")) {
                player.displayClientMessage(text("trainer_card_locked"), false);
                return net.minecraft.world.InteractionResultHolder.fail(stack);
            }
            return net.minecraft.world.InteractionResultHolder.pass(stack);
        });
        ClientPlayNetworking.registerGlobalReceiver(MissionPackets.Board.TYPE, (packet, context) -> {
            if (!watching && !hudWatching) {
                return;
            }
            if (!serverFeedback() && board != null && board.revision() == packet.revision() && context.client().player != null) {
                boolean leagueActive = packet.profile().startsWith(MissionPackets.LEAGUE_PROFILE);
                for (var e : packet.missions()) {
                    if (MissionGuidance.automatic(e.id(), e.daily())) continue;
                    if (e.reading() || !e.canClaim() || (e.daily() && board.day()!=packet.day())) continue;
                    if (board.missions().stream().anyMatch(old -> old.id().equals(e.id())
                            && old.daily()==e.daily() && old.progress()<old.goal())) {
                        context.client().player.displayClientMessage(Component.literal(
                                MissionGuidance.completion(catalogText(e.title()), e.daily(), leagueActive))
                                .withStyle(net.minecraft.ChatFormatting.GREEN),false);
                    }
                }
            }
            board = packet;
            receivedAt = System.nanoTime();
            if (packet.notice() != MissionPackets.Notice.NONE) {
                claiming = false;
                String key = packet.notice().name().toLowerCase(Locale.ROOT);
                if (!serverFeedback()) SystemToast.addOrUpdate(context.client().getToasts(), CLAIM_TOAST,
                        text("title"), text("claim." + key));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            trail = null;
            trailFocus = null;
            mapGuide = null;
            sentSelection = null;
            watching = false;
            hudWatching = false;
            lastRequest = 0;
            claiming = false;
            board = null;
            serverStatus = null;
            feedback = null;
        });
    }

    private static boolean serverFeedback() {
        return feedback != null && ClientPlayNetworking.canSend(MissionPackets.OpenJourney.TYPE);
    }

    static String claimRoute(MissionPackets.Entry entry) {
        if (!serverFeedback()) return MissionGuidance.claim(entry.id(), entry.daily());
        return MissionGuidance.automatic(entry.id(), entry.daily()) ? feedback.storedRoute() : feedback.claimRoute();
    }

    static String pendingRewardRoute() {
        return serverFeedback() ? feedback.claimRoute() : MissionGuidance.CLAIM;
    }

    public static String storedRewardRoute() {
        return serverFeedback() ? feedback.storedRoute() : MissionGuidance.STORED;
    }

    public static String missionHint(MissionPackets.Entry entry) {
        var hint = MissionGuidance.hint(entry);
        if (!serverFeedback()) return hint;
        return MissionGuidance.presentRoutes(hint, feedback.claimRoute(), feedback.storedRoute(), feedback.campaignRoute());
    }

    public static boolean openJourney() {
        if (!serverFeedback()) return false;
        ClientPlayNetworking.send(new MissionPackets.OpenJourney());
        return true;
    }

    /** Optional tutorial telemetry, never grants progress or items on the client. */
    public static void orientation(String action) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || !action.matches("central|jornada|fixar [a-z0-9_-]{1,48}")) return;
        var node = connection.getCommands().getRoot().getChild("orientacao");
        if (node != null && node.getChild(action.split(" ")[0]) != null) {
            connection.sendCommand("orientacao " + action);
        }
    }

    static boolean serverTrail() {
        return Minecraft.getInstance().getConnection() != null
                && ClientPlayNetworking.canSend(MissionPackets.TrailSelection.TYPE);
    }

    static MissionPackets.TrailFocus trailFocus() {
        return trailFocus;
    }

    static void selectTrail(MissionPackets.Entry entry) {
        if (!serverTrail()) {
            sentSelection = null;
            trailFocus = null;
            return;
        }
        String id = entry == null || entry.daily() || !CampaignGuide.pending(entry) ? "" : entry.id();
        if (id.equals(sentSelection)) return;
        sentSelection = id;
        trailFocus = null;
        ClientPlayNetworking.send(new MissionPackets.TrailSelection(id));
    }

    public static boolean supported() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(MissionPackets.Watch.TYPE);
    }

    public static boolean hudSupported() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(MissionPackets.HudWatch.TYPE);
    }

    public static void watch(boolean enabled) {
        if (watching == enabled) {
            return;
        }
        watching = enabled;
        claiming = false;
        if (!watching && !hudWatching) board = null;
        if (supported()) {
            sendWatch(enabled);
        }
    }

    public static void tick() {
        long now = System.nanoTime();
        if (claiming && now - claimSentAt >= TimeUnit.SECONDS.toNanos(5)) {
            claiming = false;
        }
        if ((watching && supported() || hudWatching && hudSupported()) && now - lastRequest >= TimeUnit.SECONDS.toNanos(2)
                && (board == null || (board.revision() > 0 && secondsUntilReset() == 0))) {
            if (watching && supported()) sendWatch(true);
            else sendHudWatch(true);
        }
    }

    // A proxy transfer can replace ClientLevel without disconnecting the TCP connection.
    static void refreshWorld() {
        mapGuide = null;
        sentSelection = null;
        trailFocus = null;
        board = null;
        serverStatus = null;
        hudWatching = false;
        lastRequest = 0;
        claiming = false;
        if (watching && supported()) sendWatch(true);
    }

    public static void watchHud(boolean enabled) {
        boolean supported = hudSupported();
        enabled &= supported;
        if (enabled == hudWatching) return;
        hudWatching = enabled;
        if (!watching && !hudWatching) board = null;
        if (supported) sendHudWatch(enabled);
    }

    private static void sendHudWatch(boolean enabled) {
        ClientPlayNetworking.send(new MissionPackets.HudWatch(enabled));
        lastRequest = System.nanoTime();
    }

    private static void sendWatch(boolean enabled) {
        ClientPlayNetworking.send(new MissionPackets.Watch(enabled));
        lastRequest = System.nanoTime();
    }

    public static MissionPackets.Board board() {
        return board;
    }

    static MissionPackets.ServerStatus serverStatus() {
        return serverStatus;
    }

    public static long secondsUntilReset() {
        if (board == null) {
            return 0;
        }
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - receivedAt);
        return (Math.max(0, board.millisUntilReset() - elapsed) + 999) / 1000;
    }

    public static boolean claiming() {
        return claiming;
    }

    public static void claim(MissionPackets.Entry mission) {
        if (watching && !claiming && board != null && mission.canClaim()
                && (!mission.daily() || secondsUntilReset() > 0) && ClientPlayNetworking.canSend(MissionPackets.Claim.TYPE)) {
            claiming = true;
            claimSentAt = System.nanoTime();
            ClientPlayNetworking.send(new MissionPackets.Claim(mission.id(), mission.daily(), board.day(), board.revision()));
        }
    }

    public static Component text(String key, Object... arguments) {
        return Component.translatable("screen.bigminecraftaddons.missions." + key, arguments);
    }

    public static Component rewardName(ItemStack reward) {
        String key = reward.getDescriptionId();
        return rewardLanguage != null && rewardLanguage.has(key)
                ? Component.literal(rewardLanguage.getOrDefault(key)) : reward.getHoverName();
    }

    public static String catalogText(String text) {
        return LEGACY_CARD.matcher(text).replaceAll("Cartão de Treinador");
    }
}
