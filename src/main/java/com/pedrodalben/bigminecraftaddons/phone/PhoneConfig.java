package com.pedrodalben.bigminecraftaddons.phone;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.pedrodalben.bigminecraftaddons.mission.JourneyRewards;
import com.pedrodalben.bigminecraftaddons.mission.JourneyTexts;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loads server-owned templates; a failed reload keeps the last valid snapshot. */
public final class PhoneConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons");
    private static final String HOME = "bigminecraftaddons:home";
    private static final String JOURNEY = "bigminecraftaddons:jornada";
    private static final String REWARDS = "bigminecraftaddons:journey_rewards";
    private static final String CAMPAIGN = "bigminecraftaddons:journey_legacy";
    private static final Map<String, Function<ServerPlayer, String>> VALUES = new HashMap<>();
    private static final Map<String, Consumer<ServerPlayer>> ACTIONS = new HashMap<>();
    private static final Map<String, BiConsumer<ServerPlayer, Map<String, String>>> FORM_ACTIONS = new HashMap<>();
    private static final Map<String, Predicate<ServerPlayer>> CONDITIONS = new HashMap<>();
    private static Map<String, PhoneTemplates.Template> pages = Map.of();
    private static PhonePage.Theme theme = PhonePage.Theme.defaults();
    private static MinecraftServer server;
    private static int generation;
    private static JourneyTexts journeyTexts = JourneyTexts.DEFAULT;

    private record Configuration(PhoneTemplates.Snapshot phone, JourneyTexts texts) {}

    private PhoneConfig() {}

    /** Server-selected default for Java-authored pages. */
    public static PhonePage.Theme theme() { return theme; }

    public static void registerValue(String id, Function<ServerPlayer, String> provider) {
        validateRegistration(id, provider);
        if (VALUES.putIfAbsent(id, provider) != null) throw new IllegalArgumentException("duplicate value " + id);
    }

    public static void registerAction(String id, Consumer<ServerPlayer> action) {
        validateRegistration(id, action);
        if (FORM_ACTIONS.containsKey(id) || ACTIONS.putIfAbsent(id, action) != null) throw new IllegalArgumentException("duplicate action " + id);
    }

    public static void registerFormAction(String id, BiConsumer<ServerPlayer, Map<String, String>> action) {
        validateRegistration(id, action);
        if (ACTIONS.containsKey(id) || FORM_ACTIONS.putIfAbsent(id, action) != null) throw new IllegalArgumentException("duplicate action " + id);
    }

    /** Predicates run on the server thread and must not perform blocking work. */
    public static void registerCondition(String id, Predicate<ServerPlayer> condition) {
        validateRegistration(id, condition);
        if (CONDITIONS.putIfAbsent(id, condition) != null) throw new IllegalArgumentException("duplicate condition " + id);
    }

    private static void validateRegistration(String id, Object handler) {
        if (id == null || id.length() > 128 || !id.contains(":")
                || net.minecraft.resources.ResourceLocation.tryParse(id) == null || handler == null) {
            throw new IllegalArgumentException("invalid phone registration " + id);
        }
    }

    public static void register() {
        registerValue("bigminecraftaddons:player", player -> player.getGameProfile().getName());
        registerValue("bigminecraftaddons:favorite", com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles::favoriteForPhone);
        registerValue("bigminecraftaddons:first_party", com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles::firstPartyForPhone);
        registerValue("bigminecraftaddons:objective", com.pedrodalben.bigminecraftaddons.mission.Missions::objectiveForPhone);
        registerValue("bigminecraftaddons:objective_progress", com.pedrodalben.bigminecraftaddons.mission.Missions::objectiveProgressForPhone);
        registerValue("bigminecraftaddons:unread", com.pedrodalben.bigminecraftaddons.notice.TrainerInbox::unreadForPhone);
        registerCondition("bigminecraftaddons:operator", player -> player.createCommandSourceStack().hasPermission(2));
        registerAction("bigminecraftaddons:choose_favorite", com.pedrodalben.bigminecraftaddons.trainer.TrainerProfiles::chooseFavoriteFromPhone);
        registerAction("bigminecraftaddons:journey", PhoneConfig::openJourney);
        registerAction(CAMPAIGN, player -> openCentral(player, true));
        registerAction(REWARDS, JourneyRewards::open);
        registerAction("bigminecraftaddons:legacy_central", player -> openCentral(player, false));
        ServerLifecycleEvents.SERVER_STARTED.register(started -> {
            server = started;
            try {
                reload(started);
            } catch (IOException | IllegalArgumentException error) {
                LOGGER.error("Configuração do celular inválida", error);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            if (server == stopped) {
                server = null;
                pages = Map.of();
                theme = PhonePage.Theme.defaults();
                journeyTexts = JourneyTexts.DEFAULT;
                generation++;
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(Commands.literal("bmphone")
                        .executes(ctx -> openCommand(ctx.getSource().getPlayerOrException(), HOME))
                        .then(Commands.literal("reload").requires(source -> source.hasPermission(2)).executes(ctx -> {
                            try {
                                reload(ctx.getSource().getServer());
                                ctx.getSource().sendSuccess(() -> Component.literal("Menus do celular recarregados."), false);
                                return 1;
                            } catch (IOException | IllegalArgumentException error) {
                                ctx.getSource().sendFailure(Component.literal("Menus inválidos: " + error.getMessage()));
                                return 0;
                            }
                        }))
                        .then(Commands.literal("validate").requires(source -> source.hasPermission(2)).executes(ctx -> {
                            try {
                                var instance = ctx.getSource().getServer();
                                var snapshot = readConfiguration(instance).phone();
                                var warnings = PhoneDiagnostics.missing(snapshot, VALUES.keySet(), ACTIONS.keySet(),
                                        FORM_ACTIONS.keySet(), CONDITIONS.keySet(), root -> instance.getCommands()
                                                .getDispatcher().getRoot().getChild(root) != null);
                                ctx.getSource().sendSuccess(() -> Component.literal("Menus válidos: " + snapshot.pages().size()
                                        + " páginas; " + warnings.size() + " referências indisponíveis."), false);
                                for (String warning : warnings.stream().limit(8).toList()) {
                                    ctx.getSource().sendSuccess(() -> Component.literal(warning), false);
                                }
                                if (warnings.size() > 8) ctx.getSource().sendSuccess(() -> Component.literal(
                                        "Mais " + (warnings.size() - 8) + " referências indisponíveis."), false);
                                return 1;
                            } catch (IOException | IllegalArgumentException error) {
                                ctx.getSource().sendFailure(Component.literal("Menus inválidos: " + error.getMessage()));
                                return 0;
                            }
                        }))
                        .then(Commands.literal("open").requires(source -> source.hasPermission(2)).then(Commands.argument("id", StringArgumentType.greedyString())
                                .executes(ctx -> openCommand(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id")))))));
    }

    private static void openCentral(ServerPlayer player, boolean journey) {
        String origin = PhoneMenus.currentSessionId(player);
        if (origin != null && journey && ServerPlayNetworking.canSend(player, PhonePackets.Journey.TYPE)) {
            ServerPlayNetworking.send(player, new PhonePackets.Journey(origin));
            PhoneMenus.dismiss(player);
        } else if (origin != null && ServerPlayNetworking.canSend(player, PhonePackets.LegacyV2.TYPE)) {
            ServerPlayNetworking.send(player, new PhonePackets.LegacyV2(origin));
            PhoneMenus.dismiss(player);
        } else {
            PhoneMenus.dismiss(player);
            if (ServerPlayNetworking.canSend(player, PhonePackets.Legacy.TYPE)) {
                ServerPlayNetworking.send(player, new PhonePackets.Legacy());
            }
        }
    }

    /** Opens the same journey destination as the phone's home shortcut. */
    public static void openJourney(ServerPlayer player) {
        if (JourneyRewards.supports(player) && openJourneyPage(player)) return;
        openCentral(player, true);
    }

    public static boolean openJourneyPage(ServerPlayer player) {
        if (!open(player, JOURNEY)) return false;
        com.pedrodalben.bigminecraftaddons.mission.Missions.openedPhoneJourney(player);
        return true;
    }

    public static JourneyTexts journeyTexts() {
        return journeyTexts;
    }

    public static String journeyRewardsLabel() {
        var template = pages.get(JOURNEY);
        return template == null ? "Prêmios" : rewardTab(template).label();
    }

    public static boolean journeyReady(ServerPlayer player) {
        return server == player.getServer() && pages.containsKey(JOURNEY);
    }

    public static String journeyCampaignRoute(ServerPlayer player) {
        var template = pages.get(JOURNEY);
        if (template == null) return "/jornada";
        return template.elements().stream().filter(entry -> entry.kind() == PhonePage.Kind.BUTTON
                        && CAMPAIGN.equals(entry.action()) && visible(entry.visibleWhen(), player))
                .map(entry -> "/jornada → " + entry.label()).findFirst().orElse("/jornada");
    }

    private static PhoneTemplates.Entry rewardTab(PhoneTemplates.Template template) {
        var buttons = template.elements().stream().filter(e -> REWARDS.equals(e.action())).toList();
        if (buttons.size() != 1 || buttons.getFirst().kind() != PhonePage.Kind.BUTTON
                || buttons.getFirst().visibleWhen() != null || template.accessWhen() != null
                || buttons.getFirst().label().isBlank() || buttons.getFirst().label().length() > 32
                || buttons.getFirst().label().indexOf('§') >= 0) {
            throw new IllegalArgumentException(JOURNEY + ": informe um botão de Prêmios sempre disponível com rótulo de até 32 caracteres");
        }
        return buttons.getFirst();
    }

    private static int openCommand(ServerPlayer player, String id) {
        if (open(player, id)) return 1;
        player.sendSystemMessage(Component.literal("Essa página do celular está indisponível."));
        return 0;
    }

    public static boolean openHome(ServerPlayer player) {
        return open(player, HOME);
    }

    public static boolean open(ServerPlayer player, String id) {
        return open(player, id, 0);
    }

    static boolean openRequested(ServerPlayer player, long request) {
        return open(player, HOME, request);
    }

    private static boolean open(ServerPlayer player, String id, long request) {
        var template = pages.get(id);
        if (template == null || server != player.getServer() || !visible(template.accessWhen(), player)) return false;
        int current = generation;
        var actions = new LinkedHashMap<String, Runnable>();
        var formActions = new LinkedHashMap<String, Consumer<Map<String, String>>>();
        for (var entry : template.elements()) {
            if (entry.kind() != PhonePage.Kind.BUTTON && !(entry.kind() == PhonePage.Kind.POKEMON
                    && (entry.action() != null || entry.command() != null || entry.page() != null))) continue;
            if (entry.page() != null) {
                actions.put(entry.id(), () -> open(player, entry.page()));
            } else if (entry.command() != null) {
                String command = entry.command().strip();
                if (command.startsWith("/")) command = command.substring(1);
                String root = command.split("\\s+", 2)[0];
                var node = player.getServer().getCommands().getDispatcher().getRoot().getChild(root);
                if (node == null || !node.canUse(player.createCommandSourceStack())) continue;
                actions.put(entry.id(), () -> {
                    PhoneMenus.dismiss(player);
                    player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), entry.command());
                });
            } else {
                var action = ACTIONS.get(entry.action());
                if (action != null) actions.put(entry.id(), () -> action.accept(player));
                var formAction = FORM_ACTIONS.get(entry.action());
                if (formAction != null) formActions.put(entry.id(), inputs -> formAction.accept(player, inputs));
            }
        }
        return PhoneMenus.openRequested(player, () -> render(template, player, actions, formActions), actions, formActions,
                () -> server == player.getServer() && current == generation && visible(template.accessWhen(), player), request);
    }

    private static PhonePage render(PhoneTemplates.Template template, ServerPlayer player, Map<String, Runnable> actions,
                                    Map<String, Consumer<Map<String, String>>> formActions) {
        var elements = new ArrayList<PhonePage.Element>();
        for (var entry : template.elements()) {
            if (!visible(entry.visibleWhen(), player)) continue;
            if (entry.page() != null) {
                var destination = pages.get(entry.page());
                if (destination == null || !visible(destination.accessWhen(), player)) continue;
            }
            if (entry.kind() == PhonePage.Kind.BUTTON && !actions.containsKey(entry.id()) && !formActions.containsKey(entry.id())) continue;
            String value = entry.value() == null ? "" : entry.value();
            if (entry.binding() != null) {
                var provider = VALUES.get(entry.binding());
                if (provider == null) value = "Indisponível";
                else {
                    try {
                        value = provider.apply(player);
                        if (value == null) value = "Indisponível";
                    } catch (RuntimeException | LinkageError error) {
                        LOGGER.warn("Fonte de dados {} indisponível", entry.binding(), error);
                        value = "Indisponível";
                    }
                }
            }
            if (template.id().equals("bigminecraftaddons:info_journey") && entry.id().equals("how")
                    && JourneyRewards.supports(player)) {
                var open = template.elements().stream().filter(button -> actions.containsKey(button.id())
                        && "bigminecraftaddons:journey".equals(button.action()) && visible(button.visibleWhen(), player))
                        .findFirst();
                if (open.isPresent()) {
                    value = journeyTexts.reward("phone_help", Map.of("abrir", open.get().label(),
                            "aba", journeyRewardsLabel(), "acao", journeyTexts.reward("claim")));
                }
            }
            boolean actionable = entry.kind() == PhonePage.Kind.POKEMON
                    && (actions.containsKey(entry.id()) || formActions.containsKey(entry.id()));
            elements.add(new PhonePage.Element(entry.id(), entry.kind(), entry.label(), value, entry.icon(), actionable));
        }
        var pageTheme = template.theme() == null ? theme : template.theme();
        return new PhonePage(template.title(), template.orientation(), elements, pageTheme, template.gridColumns(), template.layout());
    }

    private static boolean visible(String id, ServerPlayer player) {
        if (id == null) return true;
        var condition = CONDITIONS.get(id);
        if (condition == null) return false;
        try {
            return condition.test(player);
        } catch (RuntimeException | LinkageError error) {
            LOGGER.warn("Condição {} indisponível", id, error);
            return false;
        }
    }

    private static void reload(MinecraftServer instance) throws IOException {
        Path path = instance.getServerDirectory().resolve("config/bigminecraftaddons/phone.json");
        if (Files.notExists(path)) {
            Files.createDirectories(path.getParent());
            try (var source = PhoneConfig.class.getResourceAsStream("/assets/bigminecraftaddons/phone/default.json")) {
                if (source == null) throw new IOException("modelo padrão ausente");
                Files.copy(source, path);
            }
        }
        var next = readConfiguration(instance);
        pages = next.phone().pages();
        theme = next.phone().theme();
        journeyTexts = next.texts();
        generation++;
        instance.getPlayerList().getPlayers().forEach(JourneyRewards::sync);
    }

    private static Configuration readConfiguration(MinecraftServer instance) throws IOException {
        Path path = instance.getServerDirectory().resolve("config/bigminecraftaddons/phone.json");
        long size = Files.size(path);
        if (size > 256_000) throw new IllegalArgumentException("phone.json: arquivo grande demais");
        var sources = new ArrayList<PhoneTemplates.Source>();
        sources.add(new PhoneTemplates.Source("phone.json", Files.readString(path, StandardCharsets.UTF_8)));
        Path directory = path.getParent().resolve("phone/pages");
        if (Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalArgumentException("phone/pages deve ser uma pasta comum");
            }
            java.util.List<Path> files;
            try (var paths = Files.walk(directory, 4)) {
                files = paths.filter(file -> file.getFileName().toString().endsWith(".json"))
                        .sorted().limit(65).toList();
            }
            if (files.size() > 64) throw new IllegalArgumentException("arquivos demais em phone/pages");
            for (var file : files) {
                String name = "phone/pages/" + directory.relativize(file).toString().replace('\\', '/');
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalArgumentException(name + ": arquivo inválido");
                }
                long length = Files.size(file);
                size += length;
                if (length > 256_000 || size > 1_000_000) throw new IllegalArgumentException(name + ": arquivo grande demais");
                sources.add(new PhoneTemplates.Source(name, Files.readString(file, StandardCharsets.UTF_8)));
            }
        }
        // The built-in Jornada page can be overridden at phone/pages/jornada/inicio.json.
        if (sources.stream().noneMatch(source -> source.name().equals("phone/pages/jornada/inicio.json"))) {
            try (var source = PhoneConfig.class.getResourceAsStream("/assets/bigminecraftaddons/phone/journey.json")) {
                if (source == null) throw new IOException("modelo da Jornada ausente");
                sources.add(new PhoneTemplates.Source("Jornada padrão", new String(source.readAllBytes(), StandardCharsets.UTF_8)));
            }
        }
        var snapshot = PhoneTemplates.parseSources(sources);
        var journey = snapshot.pages().get(JOURNEY);
        if (journey == null) throw new IllegalArgumentException("phone/pages/jornada/inicio.json: página da Jornada ausente");
        var reward = rewardTab(journey);
        var texts = JourneyTexts.load(path.getParent());
        var helpPage = snapshot.pages().get("bigminecraftaddons:info_journey");
        if (helpPage != null) for (var button : helpPage.elements()) {
            if ("bigminecraftaddons:journey".equals(button.action())) {
                String hint = texts.reward("phone_help", Map.of("abrir", button.label(),
                        "aba", reward.label(), "acao", texts.reward("claim")));
                if (hint.length() > 240) throw new IllegalArgumentException("phone_help: orientação com rótulos excede 240 caracteres");
            }
        }
        return new Configuration(snapshot, texts);
    }
}
