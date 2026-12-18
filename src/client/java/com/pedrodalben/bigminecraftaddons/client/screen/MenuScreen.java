package com.pedrodalben.bigminecraftaddons.client.screen;

import static com.pedrodalben.bigminecraftaddons.client.screen.MenuFiles.text;

import com.pedrodalben.bigminecraftaddons.client.mission.MissionClient;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class MenuScreen extends TrainerScreen {
    private static final int PANEL_PADDING = 10;

    private final MenuDefinition menu;
    private final MenuTheme theme;
    private final List<Consumer<PartySnapshot>> partyViews = new ArrayList<>();
    private final List<MissionsWidget> missionWidgets = new ArrayList<>();
    private final List<RaidKeysWidget> raidKeyWidgets = new ArrayList<>();
    private MenuDefinition.Tab selectedTab;
    private FlowLayout page;
    private ScrollContainer<FlowLayout> tabScroll;
    private PartySnapshot party;
    private int ticksSinceRefresh;
    private boolean journeyVisited;
    private final boolean fromPhone;

    MenuScreen(MenuDefinition menu) {
        this(menu, menu.tabs().getFirst());
    }

    MenuScreen(MenuDefinition menu, MenuDefinition.Tab initial) {
        this(menu, initial, false);
    }

    MenuScreen(MenuDefinition menu, MenuDefinition.Tab initial, boolean fromPhone) {
        super(menu.title().component());
        this.fromPhone = fromPhone;
        this.menu = VipNavigation.withTab(menu);
        this.theme = menu.theme();
        this.selectedTab = this.menu.tab(initial.id());
    }

    @Override
    protected void init() {
        super.init();
        revealSelectedTab();
    }

    @Override
    protected void build(FlowLayout root) {
        root.surface(theme.overlay);
        root.horizontalAlignment(HorizontalAlignment.CENTER);
        root.verticalAlignment(VerticalAlignment.CENTER);

        boolean journal = menu.tabs().size() >= 6;
        int panelWidth = panelWidth();
        FlowLayout panel = Containers.verticalFlow(
                Sizing.fixed(panelWidth), Sizing.fixed(journal ? panelHeight() : Math.min(220, panelHeight())));
        phonePanel = panel;
        panel.gap(8);
        panel.padding(Insets.of(PANEL_PADDING));
        panel.surface(theme.frame(menu.accent()));
        root.child(panel);

        page = Containers.verticalFlow(Sizing.fill(), Sizing.expand());
        int contentWidth = panelWidth - 2 * PANEL_PADDING;
        panel.child(header(contentWidth)).child(tabs(contentWidth)).child(page);
        showPage();
    }

    @Override
    public void tick() {
        super.tick();
        if (!missionWidgets.isEmpty()) {
            missionWidgets.forEach(MissionsWidget::update);
        }
        if (++ticksSinceRefresh < 10) {
            return;
        }
        ticksSinceRefresh = 0;
        raidKeyWidgets.forEach(RaidKeysWidget::update);
        if (partyViews.isEmpty()) {
            return;
        }
        PartySnapshot updated = PartySnapshot.read();
        if (!updated.equals(party)) {
            party = updated;
            partyViews.forEach(view -> view.accept(updated));
        }
    }

    @Override
    public void removed() {
        MissionClient.watch(false);
        super.removed();
    }

    @Override
    public void onClose() {
        if (!fromPhone || !PhoneClient.requestHome(minecraft)) super.onClose();
    }

    private FlowLayout header(int availableWidth) {
        FlowLayout header = row(Sizing.fixed(26));

        MutableComponent titleText = (fromPhone ? Component.literal("Celular do Treinador") : menu.title().component())
                .withStyle(ChatFormatting.BOLD);
        LabelComponent title = label(fit(titleText, availableWidth - 88), theme.colors.text());
        title.horizontalSizing(Sizing.expand());

        ButtonComponent close = Components.button(fromPhone ? Component.literal("Voltar") : text("close"), button -> onClose())
                .textShadow(false).renderer((context, button, delta) ->
                        theme.drawButton(context, button, MenuTheme.ButtonRole.STANDARD, menu.accent()));
        close.sizing(Sizing.fixed(46), Sizing.fixed(20));
        return header.child(itemBadge(menu.icon(), 26)).child(title).child(close);
    }

    private io.wispforest.owo.ui.core.Component tabs(int availableWidth) {
        List<MenuDefinition.Tab> destinations = menu.tabs();
        int gap = destinations.size() > 6 ? 3 : 5;
        if (destinations.size() > 6 && destinations.size() <= 13) {
            tabScroll = null;
            int needed = destinations.stream().mapToInt(tab -> font.width(tab.label().component()) + 10).sum()
                    + gap * (destinations.size() - 1);
            if (needed <= availableWidth) return tabRow(destinations, availableWidth, needed);
            int split = (destinations.size() + 1) / 2;
            return Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(3)
                    .child(tabRow(destinations.subList(0, split), availableWidth, 0))
                    .child(tabRow(destinations.subList(split, destinations.size()), availableWidth, 0));
        }
        FlowLayout buttons = Containers.horizontalFlow(Sizing.content(), Sizing.fixed(23)).gap(gap);
        int buttonSpace = availableWidth - gap * (destinations.size() - 1);
        int totalWidth = availableWidth - buttonSpace;
        for (int index = 0; index < destinations.size(); index++) {
            MenuDefinition.Tab tab = destinations.get(index);
            Component title = tab.label().component();
            int equalWidth = buttonSpace / destinations.size() + (index < buttonSpace % destinations.size() ? 1 : 0);
            int buttonWidth = Math.max(equalWidth, Math.min(availableWidth, font.width(title) + 16));
            buttons.child(tabButton(tab, buttonWidth));
            totalWidth += buttonWidth;
        }
        tabScroll = null;
        if (totalWidth <= availableWidth) {
            return buttons;
        }
        tabScroll = Containers.horizontalScroll(Sizing.fill(), Sizing.fixed(27), buttons);
        tabScroll.scrollbarThiccness(3);
        return tabScroll;
    }

    private FlowLayout tabRow(List<MenuDefinition.Tab> tabs, int width, int needed) {
        var row = Containers.horizontalFlow(Sizing.fill(), Sizing.fixed(19)).gap(3);
        int room = width - (needed > 0 ? needed : 3 * (tabs.size() - 1));
        for (int i = 0; i < tabs.size(); i++) {
            var tab = tabs.get(i);
            int base = needed > 0 ? font.width(tab.label().component()) + 10 : 0;
            row.child(tabButton(tab, base + room / tabs.size() + (i < room % tabs.size() ? 1 : 0)));
        }
        return row;
    }

    private ButtonComponent tabButton(MenuDefinition.Tab tab, int width) {
        Component title = tab.label().component();
        Component fitted = fit(title, width - 8);
        var button = Components.button(fitted, pressed -> selectTab(tab))
                .textShadow(false)
                .renderer((context, widget, delta) -> theme.drawButton(context, widget,
                        tab == selectedTab ? MenuTheme.ButtonRole.SELECTED_TAB : MenuTheme.ButtonRole.STANDARD,
                        menu.accent()));
        button.id(tab.id());
        if (fitted != title) button.setTooltip(Tooltip.create(title));
        button.sizing(Sizing.fixed(width), Sizing.fill());
        return button;
    }

    private void selectTab(MenuDefinition.Tab tab) {
        if (fromPhone && tab.id().equals("inicio") && PhoneClient.requestHome(minecraft)) return;
        if (VipNavigation.isEntry(tab)) {
            VipNavigation.open(this, minecraft);
            return;
        }
        if (tab == selectedTab) {
            return;
        }
        if (tab.id().equals("diarias") && TutorialClient.pending("contratos")) { TutorialClient.request(minecraft,"contratos");return; }
        if (MissionClient.board()!=null && com.pedrodalben.bigminecraftaddons.client.mission.CampaignGuide.licensed(MissionClient.board())) {
            String category=switch(tab.id()) {
                case "diarias" -> "hoje";
                case "pokemon" -> "colecao";
                case "equipe" -> "equipe";
                case "jornada" -> "lutas";
                default -> "";
            };
            if (!category.isEmpty()) com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud.interest(category);
        }
        selectedTab = tab;
        var focus = uiAdapter.rootComponent.focusHandler();
        focus.focus(component(ButtonComponent.class, tab.id()), focus.lastFocusSource());
        revealSelectedTab();
        page.clearChildren();
        showPage();
    }

    private void revealSelectedTab() {
        if (invalid || tabScroll == null) {
            return;
        }
        ButtonComponent button = component(ButtonComponent.class, selectedTab.id());
        if (button.getX() < tabScroll.x() || button.getX() + button.getWidth() > tabScroll.x() + tabScroll.width()) {
            tabScroll.scrollTo(button);
        }
    }

    private void showPage() {
        partyViews.clear();
        missionWidgets.clear();
        raidKeyWidgets.clear();
        ticksSinceRefresh = 0;
        if (selectedTab.sidebar().isEmpty()) {
            page.child(column(Sizing.fill(), selectedTab.widgets(), false));
        } else {
            FlowLayout columns = row(Sizing.fill());
            columns.child(column(Sizing.expand(), selectedTab.widgets(), false));
            columns.child(column(Sizing.fill(38), selectedTab.sidebar(), true));
            page.child(columns);
        }
        MissionClient.watch(!missionWidgets.isEmpty());
        if (!journeyVisited && selectedTab.id().equals("jornada") && !missionWidgets.isEmpty()) {
            journeyVisited = true;
            MissionClient.orientation("jornada");
        }
        missionWidgets.forEach(MissionsWidget::update);
    }

    private ScrollContainer<FlowLayout> column(Sizing width, List<MenuDefinition.Widget> widgets, boolean compact) {
        FlowLayout content = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(7);
        boolean hasJourneyPanel = selectedTab.id().equals("jornada") && selectedTab.allWidgets().anyMatch(
                widget -> widget instanceof MenuDefinition.Missions missions
                        && missions.filter() == MenuDefinition.MissionFilter.JOURNEY);
        for (MenuDefinition.Widget widget : widgets) {
            if (hasJourneyPanel && widget instanceof MenuDefinition.Service service
                    && (service.command().equals("rankup") || service.command().equals("trilha"))) continue;
            content.child(switch (widget) {
                case MenuDefinition.Text config -> paragraph(config);
                case MenuDefinition.Link config -> shortcut(config);
                case MenuDefinition.Service config -> service(config);
                case MenuDefinition.Party ignored -> party();
                case MenuDefinition.PlayerPreview ignored -> preview();
                case MenuDefinition.Progress config -> progress(config);
                case MenuDefinition.RaidKeys config -> {
                    var keys = new RaidKeysWidget(config.tiers(), theme, menu.accent(),
                            compact || !selectedTab.sidebar().isEmpty());
                    raidKeyWidgets.add(keys);
                    yield keys.root();
                }
                case MenuDefinition.Missions config -> {
                    var widgetView = new MissionsWidget(config.filter(), theme, menu.accent(), compact,
                            id -> menu.tabs().stream().filter(t -> t.id().equals(id)).findFirst().ifPresent(this::selectTab));
                    missionWidgets.add(widgetView);
                    yield widgetView.root();
                }
            });
        }
        var column = Containers.verticalScroll(width, Sizing.fill(), content);
        column.scrollbarThiccness(3);
        if (widgets.stream().anyMatch(MenuDefinition.Missions.class::isInstance)) {
            column.padding(Insets.right(5));
            column.scrollbar((context, x, y, thumbWidth, thumbHeight, trackX, trackY, trackWidth, trackHeight,
                              lastInteractTime, direction, active) -> {
                if (active) {
                    context.fill(trackX, trackY, trackX + trackWidth, trackY + trackHeight, theme.colors.track());
                    context.fill(x, y, x + thumbWidth, y + thumbHeight, theme.colors.border());
                }
            });
        }
        return column;
    }

    private LabelComponent paragraph(MenuDefinition.Text config) {
        MutableComponent caption = caption(config.text());
        if (config.bold()) {
            caption.withStyle(ChatFormatting.BOLD);
        }
        LabelComponent paragraph = label(caption, config.bold() ? theme.colors.text() : theme.colors.muted());
        paragraph.horizontalSizing(Sizing.fill());
        return paragraph;
    }

    private FlowLayout preview() {
        FlowLayout preview = Containers.verticalFlow(Sizing.fill(), Sizing.fixed(131)).gap(6);
        preview.horizontalAlignment(HorizontalAlignment.CENTER);
        preview.padding(Insets.of(7));
        preview.surface(theme.card);
        preview.child(new PlayerPreview(theme, () -> Minecraft.getInstance().player));
        preview.child(label(text("player_preview"), theme.colors.muted()));
        return preview;
    }

    private FlowLayout shortcut(MenuDefinition.Link config) {
        MenuDefinition.Tab destination = menu.tab(config.tab());
        FlowLayout shortcut = row(Sizing.fixed(54));
        shortcut.padding(Insets.of(8));
        shortcut.surface(theme.card);

        FlowLayout details = Containers.verticalFlow(Sizing.expand(), Sizing.content()).gap(3);
        LabelComponent name = label(destination.label().component().withStyle(ChatFormatting.BOLD), theme.colors.text());
        name.horizontalSizing(Sizing.fill());
        details.child(name);
        if (config.description().isPresent()) {
            LabelComponent description = label(caption(config.description().orElseThrow()), theme.colors.muted());
            description.horizontalSizing(Sizing.fill());
            details.child(description);
        } else if (destination.allWidgets().anyMatch(MenuDefinition.Party.class::isInstance)) {
            LabelComponent summary = label(Component.empty(), theme.colors.muted());
            summary.horizontalSizing(Sizing.fill());
            details.child(summary);
            trackParty(snapshot -> summary.text(snapshot.slots().isEmpty() ? text("team_loading")
                    : text("team_short_summary", snapshot.freeSlots())));
        }
        ButtonComponent open = Components.button(text("open"), button -> selectTab(destination))
                .textShadow(false).renderer((context, button, delta) -> theme.drawButton(context, button,
                        theme == MenuTheme.CHRISTMAS ? MenuTheme.ButtonRole.ACTION : MenuTheme.ButtonRole.STANDARD,
                        menu.accent()));
        open.sizing(Sizing.fixed(39), Sizing.fixed(20));
        var shortcutIcon = theme == MenuTheme.CHRISTMAS ? itemBadge(destination.icon(), 26) : icon(destination.icon());
        return shortcut.child(shortcutIcon).child(details).child(open);
    }

    private FlowLayout service(MenuDefinition.Service config) {
        var connection = minecraft.getConnection();
        boolean trail = MissionClient.trail() != null && config.command().equals("rankup");
        String destination = trail ? "trilha" : config.command();
        var node = connection == null ? null : connection.getCommands().getRoot().getChild(destination);
        if (node != null && destination.equals("easyvip")) {
            destination += node.getChild("central") != null ? " central" : " comprar";
        }
        if (node != null && destination.equals("pokemarket") && node.getChild("browse") != null) {
            node = node.getChild("browse");
            destination += " browse";
        }
        boolean enabled = node != null && node.getCommand() != null;
        String command = destination;
        FlowLayout card = row(Sizing.content());
        card.padding(Insets.of(5)).surface(theme.card);
        var title = label(trail ? text("my_trail") : caption(config.label()), theme.colors.text());
        title.horizontalSizing(Sizing.expand());
        Component commandLabel = enabled ? Component.literal("/" + command) : text("offline");
        var action = Components.button(fit(commandLabel, 94), button -> {
            if (connection != null && connection == minecraft.getConnection()) {
                if (command.equals("easyvip central")) {
                    VipNavigation.open(this, minecraft);
                    return;
                }
                onClose();
                connection.sendCommand(command);
            }
        }).textShadow(false).renderer((context, widget, delta) ->
                theme.drawButton(context, widget, MenuTheme.ButtonRole.ACTION, menu.accent()));
        action.sizing(Sizing.fixed(102), Sizing.fixed(19));
        action.tooltip(commandLabel);
        action.active(enabled);
        return card.child(itemBadge(config.icon(), 24)).child(title).child(action);
    }

    private FlowLayout party() {
        FlowLayout panel = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(5);
        panel.padding(Insets.of(7));
        panel.surface(theme.card);
        LabelComponent summary = label(Component.empty(), theme.colors.text());
        summary.horizontalSizing(Sizing.fill());
        FlowLayout grid = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(4);
        panel.child(summary).child(grid);
        trackParty(snapshot -> {
            summary.text(snapshot.slots().isEmpty() ? text("team_loading") : snapshot.summary());
            var rows = new ArrayList<FlowLayout>();
            var slots = snapshot.slots();
            for (int index = 0; index < slots.size(); index += 2) {
                FlowLayout row = row(Sizing.fixed(32)).gap(4);
                row.child(partySlot(slots.get(index)));
                if (index + 1 < slots.size()) {
                    row.child(partySlot(slots.get(index + 1)));
                }
                rows.add(row);
            }
            grid.clearChildren();
            grid.children(rows);
        });
        return panel;
    }

    private FlowLayout partySlot(Optional<PartySnapshot.Member> slot) {
        FlowLayout card = Containers.horizontalFlow(Sizing.expand(50), Sizing.fill()).gap(6);
        card.padding(Insets.horizontal(6));
        card.verticalAlignment(VerticalAlignment.CENTER);
        card.surface(slot.isPresent() ? theme.occupiedSlot : theme.emptySlot);
        if (slot.isEmpty()) {
            card.child(label(text("team_empty_slot"), theme.colors.muted()));
            return card;
        }

        PartySnapshot.Member member = slot.orElseThrow();
        FlowLayout details = Containers.verticalFlow(Sizing.expand(), Sizing.content()).gap(3);
        LabelComponent name = label(member.name(), theme.colors.text());
        name.horizontalSizing(Sizing.fill());
        name.tooltip(member.name());
        details.child(name).child(label(text("team_level", member.level()), menu.accent()));
        return card.child(Components.item(new ItemStack(member.ball()))).child(details);
    }

    private void trackParty(Consumer<PartySnapshot> view) {
        if (partyViews.isEmpty()) {
            party = PartySnapshot.read();
        }
        partyViews.add(view);
        view.accept(party);
    }

    private FlowLayout progress(MenuDefinition.Progress config) {
        FlowLayout panel = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(6);
        panel.padding(Insets.of(8));
        panel.surface(theme.card);
        MutableComponent caption = caption(config.label()).append(" ").append(text("progress_value", config.value()));
        LabelComponent description = label(caption, theme.colors.text());
        if (theme == MenuTheme.CHRISTMAS) {
            description.horizontalSizing(Sizing.expand());
            panel.child(row(Sizing.content()).child(itemBadge(selectedTab.icon(), 24)).child(description));
        } else {
            description.horizontalSizing(Sizing.fill());
            panel.child(description);
        }
        FlowLayout track = Containers.horizontalFlow(Sizing.fill(), Sizing.fixed(6));
        track.surface(theme.track);
        track.child(Components.box(Sizing.fill(config.value()), Sizing.fill()).color(Color.ofArgb(menu.accent())).fill(true));
        return panel.child(track);
    }

    private MutableComponent caption(MenuDefinition.Caption caption) {
        String value = caption.component().getString();
        return Component.literal(value.replace("{player}", minecraft.player.getName().getString()));
    }

    private Component fit(Component label, int pixels) {
        if (font.width(label) <= pixels) {
            return label;
        }
        return Component.literal(font.plainSubstrByWidth(label.getString(), Math.max(0, pixels - font.width("…"))) + "…")
                .setStyle(label.getStyle());
    }

    static FlowLayout row(Sizing height) {
        FlowLayout row = Containers.horizontalFlow(Sizing.fill(), height).gap(8);
        row.verticalAlignment(VerticalAlignment.CENTER);
        return row;
    }

    static LabelComponent label(Component text, int color) {
        return Components.label(text).color(Color.ofArgb(color));
    }

    private static io.wispforest.owo.ui.core.Component icon(ResourceLocation id) {
        return Components.item(new ItemStack(BuiltInRegistries.ITEM.get(id)));
    }

    private FlowLayout itemBadge(ResourceLocation id, int size) {
        FlowLayout badge = Containers.horizontalFlow(Sizing.fixed(size), Sizing.fixed(size));
        badge.horizontalAlignment(HorizontalAlignment.CENTER);
        badge.verticalAlignment(VerticalAlignment.CENTER);
        badge.surface(theme.badge);
        return badge.child(icon(id));
    }

}
