package com.pedrodalben.bigminecraftaddons.client.screen;

import static com.pedrodalben.bigminecraftaddons.client.mission.MissionClient.text;

import com.pedrodalben.bigminecraftaddons.client.mission.MissionClient;
import com.pedrodalben.bigminecraftaddons.client.mission.ObjectiveHud;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import io.wispforest.owo.ui.component.BoxComponent;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class MissionsWidget {
    private final FlowLayout root = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(5);
    private final MenuDefinition.MissionFilter filter;
    private final boolean compact;
    private final MenuTheme theme;
    private final int accent;
    private final List<Card> cards = new ArrayList<>();
    private MissionPackets.Board displayed;
    private LabelComponent resetTime;
    private LabelComponent summary;
    private long displayedSeconds = -1;
    private boolean initialized;
    private boolean supported;
    private boolean claiming;
    private boolean dailyExpired;
    private int pinRevision = -1;

    MissionsWidget(MenuDefinition.MissionFilter filter, MenuTheme theme, int accent, boolean compact) {
        this.filter = filter;
        this.theme = theme;
        this.accent = accent;
        this.compact = compact;
    }

    FlowLayout root() {
        return root;
    }

    void update() {
        MissionPackets.Board board = MissionClient.board();
        boolean available = MissionClient.supported();
        if (!initialized || supported != available || displayed != board) {
            initialized = true;
            supported = available;
            displayed = board;
            updateBoard(board);
        }
        long seconds = MissionClient.secondsUntilReset();
        long roundedSeconds = seconds >= 60 ? ((seconds + 59) / 60) * 60 : seconds;
        if (resetTime != null && displayedSeconds != roundedSeconds) {
            long hours = roundedSeconds / 3600;
            long minutes = (roundedSeconds / 60) % 60;
            resetTime.text(hours > 0 ? text("reset_hours", hours, minutes)
                    : minutes > 0 ? text("reset_minutes", minutes) : text("reset_seconds", seconds));
            displayedSeconds = roundedSeconds;
        }
        boolean waiting = MissionClient.claiming();
        boolean expired = seconds == 0;
        if (waiting != claiming || expired != dailyExpired || pinRevision != ObjectiveHud.revision()) {
            pinRevision = ObjectiveHud.revision();
            claiming = waiting;
            dailyExpired = expired;
            cards.forEach(Card::updateButton);
        }
    }

    private void updateBoard(MissionPackets.Board board) {
        if (!supported || board == null || board.revision() == 0) {
            root.clearChildren();
            cards.clear();
            resetTime = null;
            root.child(MenuScreen.label(supported && board == null ? text("loading") : text("unavailable"),
                    theme.colors.muted()));
            return;
        }
        var filtered = board.missions().stream().filter(filter::accepts).toList();
        List<MissionPackets.Entry> entries = filtered;
        if (filter == MenuDefinition.MissionFilter.NEXT) {
            // Unclaimed rewards must not obscure the next actionable objective.
            var next = filtered.stream().filter(entry -> entry.lock().isEmpty() && entry.progress() < entry.goal())
                    .findFirst().or(() -> filtered.stream().filter(MissionPackets.Entry::canClaim).findFirst());
            entries = next.stream().toList();
        }
        if (!hasSameCards(entries)) {
            buildCards(entries);
        } else {
            for (int index = 0; index < entries.size(); index++) {
                cards.get(index).update(entries.get(index));
            }
        }
        if (summary != null) {
            long done = filtered.stream().filter(entry -> entry.progress() >= entry.goal()).count();
            long ready = filtered.stream().filter(entry -> entry.canClaim() && !entry.reading()).count();
            String totals = text("completed", done, filtered.size()).getString();
            if (filter == MenuDefinition.MissionFilter.NEXT) {
                long badges = filtered.stream().filter(entry -> entry.id().startsWith("insignia_")
                        && entry.progress() >= entry.goal()).count();
                long daily = board.missions().stream().filter(entry -> entry.daily() && entry.progress() >= entry.goal()).count();
                totals = text("overview", badges, daily).getString();
                if (ready > 0) totals += "  •  " + text("ready", ready).getString();
                if (!board.profile().isEmpty()) totals += "\n" + board.profile();
            } else if (ready > 0) {
                totals += "   •   " + text("ready", ready).getString();
            }
            summary.text(Component.literal(totals));
        }
        if (resetTime != null) {
            resetTime.tooltip(text("reset_at", board.resetTime()));
            displayedSeconds = -1;
        }
    }

    private boolean hasSameCards(List<MissionPackets.Entry> entries) {
        if (cards.size() != entries.size() || cards.isEmpty()) {
            return false;
        }
        for (int index = 0; index < entries.size(); index++) {
            if (!cards.get(index).sameDefinition(entries.get(index))) {
                return false;
            }
        }
        return true;
    }

    private void buildCards(List<MissionPackets.Entry> entries) {
        root.clearChildren();
        cards.clear();
        resetTime = null;
        summary = null;
        List<io.wispforest.owo.ui.core.Component> children = new ArrayList<>();
        if (filter != MenuDefinition.MissionFilter.ALL && filter != MenuDefinition.MissionFilter.FIXED) {
            summary = MenuScreen.label(Component.empty(), accent);
            summary.horizontalSizing(Sizing.fill());
            children.add(summary);
        }
        if (entries.isEmpty()) {
            children.add(MenuScreen.label(text(filter == MenuDefinition.MissionFilter.NEXT ? "finished" : "empty"),
                    theme.colors.muted()));
            root.children(children);
            return;
        }
        boolean newGroup = true;
        boolean daily = false;
        for (MissionPackets.Entry entry : entries) {
            if (newGroup || daily != entry.daily()) {
                newGroup = false;
                daily = entry.daily();
                children.add(heading(daily));
            }
            Card card = new Card(entry);
            cards.add(card);
            children.add(card.root);
        }
        root.children(children);
    }

    private FlowLayout heading(boolean daily) {
        FlowLayout heading = compact ? Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(3)
                : MenuScreen.row(Sizing.content());
        heading.padding(Insets.horizontal(3));
        String name = filter == MenuDefinition.MissionFilter.ALL ? (daily ? "daily" : "fixed")
                : filter.getSerializedName();
        Component caption = text(name).copy().withStyle(ChatFormatting.BOLD);
        LabelComponent title = MenuScreen.label(caption, theme.colors.text());
        if (!compact) {
            title.horizontalSizing(Sizing.expand());
        }
        heading.child(title);
        if (daily) {
            resetTime = MenuScreen.label(Component.empty(), accent);
            heading.child(resetTime);
        }
        return heading;
    }

    private final class Card {
        private final FlowLayout root = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(3);
        private final LabelComponent details = MenuScreen.label(Component.empty(), theme.colors.muted());
        private final BoxComponent progress;
        private final ButtonComponent claim;
        private final ButtonComponent pin;
        private final Component rewardName;
        private MissionPackets.Entry entry;

        Card(MissionPackets.Entry entry) {
            this.entry = entry;
            var reward = new ItemStack(BuiltInRegistries.ITEM.get(entry.rewardItem()));
            rewardName = reward.getHoverName();
            root.padding(Insets.both(5, 4));
            root.surface(theme.card);

            LabelComponent title = MenuScreen.label(Component.literal(entry.title()).withStyle(ChatFormatting.BOLD),
                    theme.colors.text());
            title.horizontalSizing(Sizing.fill());
            details.horizontalSizing(Sizing.fill());
            var labels = Containers.verticalFlow(compact ? Sizing.fill() : Sizing.expand(), Sizing.content()).gap(3);
            labels.child(title);
            if (!entry.hint().isBlank()) {
                var hint = MenuScreen.label(Component.literal(entry.hint()), theme.colors.muted());
                hint.horizontalSizing(Sizing.fill());
                labels.child(hint);
            }
            if (!entry.lock().isEmpty()) {
                var lock = MenuScreen.label(Component.literal(entry.lock()), accent);
                lock.horizontalSizing(Sizing.fill());
                labels.child(lock);
            }
            if (!entry.reading()) labels.child(details);

            claim = Components.button(text("claim"), button -> MissionClient.claim(this.entry)).textShadow(false);
            claim.sizing(Sizing.fixed(64), Sizing.fixed(17));
            claim.renderer((context, widget, delta) ->
                    theme.drawButton(context, widget, MenuTheme.ButtonRole.ACTION, accent));
            if (compact) {
                root.child(labels).child(claim);
            } else {
                FlowLayout row = Containers.horizontalFlow(Sizing.fill(), Sizing.content()).gap(6);
                row.verticalAlignment(VerticalAlignment.CENTER);
                row.child(Components.item(reward)).child(labels).child(claim);
                root.child(row);
            }

            pin = Components.button(text("pin"), button -> ObjectiveHud.toggle(this.entry)).textShadow(false);
            pin.sizing(Sizing.fixed(64), Sizing.fixed(14));
            pin.renderer((context, widget, delta) ->
                    theme.drawButton(context, widget, MenuTheme.ButtonRole.STANDARD, accent));
            if (!entry.reading()) {
                var pinRow = Containers.horizontalFlow(Sizing.fill(), Sizing.content());
                pinRow.horizontalAlignment(io.wispforest.owo.ui.core.HorizontalAlignment.RIGHT);
                pinRow.child(pin);
                root.child(pinRow);
            }

            var track = Containers.horizontalFlow(Sizing.fill(), Sizing.fixed(3));
            track.surface(theme.track);
            progress = Components.box(Sizing.fill(), Sizing.fill()).color(Color.ofArgb(accent)).fill(true);
            track.child(progress);
            root.child(track);
            updateProgress();
        }

        boolean sameDefinition(MissionPackets.Entry next) {
            return entry.daily() == next.daily() && entry.id().equals(next.id()) && entry.title().equals(next.title())
                    && entry.goal() == next.goal() && entry.rewardItem().equals(next.rewardItem())
                    && entry.rewardCount() == next.rewardCount() && entry.hint().equals(next.hint())
                    && entry.lock().equals(next.lock());
        }

        void update(MissionPackets.Entry next) {
            if (entry.progress() != next.progress() || entry.claimed() != next.claimed()) {
                entry = next;
                updateProgress();
            }
        }

        void updateProgress() {
            details.text(text("progress_reward", entry.progress(), entry.goal(), entry.rewardCount(), rewardName));
            int percent = Math.min(100, entry.progress() * 100 / Math.max(1, entry.goal()));
            progress.horizontalSizing(Sizing.fill(percent));
            claim.setMessage(text(!entry.lock().isEmpty() ? "locked"
                    : entry.reading() ? (entry.claimed() ? "read" : "confirm")
                    : entry.claimed() ? "claimed" : "claim"));
            updateButton();
        }

        void updateButton() {
            boolean expired = entry.daily() && MissionClient.secondsUntilReset() == 0;
            claim.active(entry.canClaim() && !MissionClient.claiming() && !expired);
            pin.setMessage(text(ObjectiveHud.pinned(entry) ? "unpin" : "pin"));
            pin.active(ObjectiveHud.canToggle(entry));
        }
    }

}
