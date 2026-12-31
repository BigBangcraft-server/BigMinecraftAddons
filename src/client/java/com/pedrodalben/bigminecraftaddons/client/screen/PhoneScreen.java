package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.phone.PhonePackets;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneText;
import com.mojang.math.Axis;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Client renders server-supplied values and sends only action identifiers. */
public final class PhoneScreen extends Screen {
    private static final int ROW_HEIGHT = 25;
    private final String session;
    private int revision;
    private PhonePage page;
    private final PhonePage.Orientation previousOrientation;
    private final long openedAt = Util.getMillis();
    private int sequence;
    private boolean pending;
    private int offset;
    private String unread = "";
    private int panelX, panelY, panelWidth, panelHeight, visibleEnd;
    private List<LayoutRow> layout = List.of();
    private final Map<String, String> drafts = new HashMap<>();
    private final Map<String, EditBox> inputs = new HashMap<>();
    private final Map<String, PhonePokemonPortrait> portraits = new HashMap<>();
    private final Map<String, String> translated = new HashMap<>();
    private final List<AbstractWidget> renderedWidgets = new ArrayList<>();
    private String focusedInput;
    private record LayoutRow(List<PhonePage.Element> elements, int height) {}

    PhoneScreen(String session, int revision, PhonePage page, PhonePage.Orientation previousOrientation) {
        super(Component.literal(resolveText(page.title())));
        this.session = session;
        this.revision = revision;
        this.page = page;
        this.previousOrientation = previousOrientation;
    }

    String session() { return session; }
    PhonePage.Orientation orientation() { return page.orientation(); }

    void update(int revision, PhonePage page) {
        if (revision <= this.revision) return;
        pending = false;
        this.revision = revision;
        this.page = page;
        translated.clear();
        init();
    }

    @Override protected void init() {
        focusedInput = inputs.entrySet().stream().filter(entry -> entry.getValue().isFocused())
                .map(Map.Entry::getKey).findFirst().orElse(null);
        super.init();
        panelWidth = Math.max(120, Math.min(width - 12, page.orientation() == PhonePage.Orientation.LANDSCAPE ? 380 : 240));
        panelHeight = Math.max(100, Math.min(height - 12, dashboard() ? 340 : 310));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        var content = new ArrayList<LayoutRow>();
        unread = "";
        boolean badge = dashboard() && page.elements().stream().anyMatch(e ->
                e.id().equals("notices") && e.kind() == PhonePage.Kind.BUTTON);
        boolean grid = page.elements().stream().filter(element -> element.kind() == PhonePage.Kind.BUTTON).count() >= 5;
        for (int i = 0; i < page.elements().size(); i++) {
            var first = page.elements().get(i);
            if (badge && first.kind() == PhonePage.Kind.VALUE && first.id().equals("unread")
                    && first.value().matches("[0-9]+ avisos? não lidos?")) {
                unread = first.value().split(" ", 2)[0];
                continue;
            }
            if (first.kind() == PhonePage.Kind.INPUT) drafts.putIfAbsent(first.id(), first.value());
            int gridTextWidth = (panelWidth - 38) / 2 - 44;
            var next = i + 1 < page.elements().size() ? page.elements().get(i + 1) : null;
            if (dashboard() && first.kind() == PhonePage.Kind.VALUE && next != null
                    && next.kind() == PhonePage.Kind.POKEMON) {
                content.add(new LayoutRow(List.of(first, next), Math.min(Math.clamp(panelHeight - 228, 60, 98), panelHeight - 76)));
                i++;
            } else if (dashboard() && first.kind() == PhonePage.Kind.VALUE && next != null
                    && next.kind() == PhonePage.Kind.PROGRESS) {
                content.add(new LayoutRow(List.of(first, next), Math.min(40, panelHeight - 76)));
                i++;
            } else if (dashboard() && first.kind() == PhonePage.Kind.VALUE && next != null
                    && next.kind() == PhonePage.Kind.VALUE
                    && font.width(display(first.value())) < (panelWidth - 70) / 2
                    && font.width(display(next.value())) < (panelWidth - 70) / 2) {
                content.add(new LayoutRow(List.of(first, next), Math.min(30, panelHeight - 76)));
                i++;
            } else if (dashboard() && first.kind() == PhonePage.Kind.BUTTON) {
                var buttons = new ArrayList<PhonePage.Element>();
                buttons.add(first);
                int remaining = 1;
                while (i + remaining < page.elements().size()
                        && page.elements().get(i + remaining).kind() == PhonePage.Kind.BUTTON) remaining++;
                int columns = panelWidth >= 232 && remaining != 6 && remaining != 5 ? 4 : 3;
                while (buttons.size() < columns && i + 1 < page.elements().size()
                        && page.elements().get(i + 1).kind() == PhonePage.Kind.BUTTON) {
                    buttons.add(page.elements().get(++i));
                }
                content.add(new LayoutRow(List.copyOf(buttons), Math.min(panelHeight >= 330 ? 47 : 41, panelHeight - 76)));
            } else if (first.kind() == PhonePage.Kind.GRID_CELL) {
                var cells = new ArrayList<PhonePage.Element>();
                cells.add(first);
                while (cells.size() < page.gridColumns() && i + 1 < page.elements().size()
                        && page.elements().get(i + 1).kind() == PhonePage.Kind.GRID_CELL) {
                    cells.add(page.elements().get(++i));
                }
                content.add(new LayoutRow(List.copyOf(cells), 33));
            } else if (!dashboard() && first.kind() == PhonePage.Kind.BUTTON && first.id().equals("travel")
                    && next != null && next.kind() == PhonePage.Kind.BUTTON && next.id().equals("open")) {
                content.add(new LayoutRow(List.of(first, next), ROW_HEIGHT));
                i++;
            } else if (grid && first.kind() == PhonePage.Kind.BUTTON && i + 1 < page.elements().size()
                    && page.elements().get(i + 1).kind() == PhonePage.Kind.BUTTON
                    && font.width(display(first.label())) <= gridTextWidth
                    && font.width(display(page.elements().get(i + 1).label())) <= gridTextWidth) {
                content.add(new LayoutRow(List.of(first, page.elements().get(++i)), ROW_HEIGHT));
            } else {
                int rowHeight = first.kind() == PhonePage.Kind.POKEMON ? Math.min(64, panelHeight - 76) : ROW_HEIGHT;
                if (first.kind() == PhonePage.Kind.TEXT || first.kind() == PhonePage.Kind.VALUE) {
                    rowHeight = Math.min(panelHeight - 76, infoHeight(first));
                }
                content.add(new LayoutRow(List.of(first), rowHeight));
            }
        }
        layout = List.copyOf(content);
        offset = Math.clamp(offset, 0, Math.max(0, layout.size() - 1));
        rebuildButtons();
    }

    private boolean dashboard() { return page.layout() == PhonePage.Layout.DASHBOARD; }

    private int infoHeight(PhonePage.Element element) {
        int available = Math.max(20, panelWidth - 44 - (element.icon().isEmpty() ? 0 : 20));
        int labels = Math.max(1, font.split(Component.literal(display(element.label())), available).size());
        int lines = element.value().isEmpty() ? 0
                : font.split(Component.literal(display(element.value())), available).size();
        return Math.max(ROW_HEIGHT, 5 + (labels + lines) * 10);
    }

    private static boolean hero(List<PhonePage.Element> group) {
        return group.size() == 2 && group.get(0).kind() == PhonePage.Kind.VALUE
                && group.get(1).kind() == PhonePage.Kind.POKEMON;
    }

    private static boolean mission(List<PhonePage.Element> group) {
        return group.size() == 2 && group.get(0).kind() == PhonePage.Kind.VALUE
                && group.get(1).kind() == PhonePage.Kind.PROGRESS;
    }

    private void rebuildButtons() {
        clearWidgets();
        renderedWidgets.clear();
        inputs.clear();
        var back = page.elements().stream()
                .filter(element -> element.kind() == PhonePage.Kind.BUTTON && element.id().equals("back"))
                .findFirst()
                .orElseGet(() -> page.elements().stream()
                        .filter(element -> element.kind() == PhonePage.Kind.BUTTON
                                && element.label().equals("Voltar"))
                        .findFirst().orElse(null));
        if (!dashboard() && minecraft != null && (back != null || PhoneClient.supportsHome())) {
            track(Button.builder(Component.literal(back != null ? "‹ Voltar" : "‹ Início"), button -> {
                if (back != null) activate(back.id());
                else PhoneClient.requestHome(minecraft);
            }).bounds(panelX + 14, panelY + 15, 40, 14).build());
        }
        visibleEnd = offset;
        int used = 0;
        while (visibleEnd < layout.size()
                && (visibleEnd == offset || used + layout.get(visibleEnd).height() <= panelHeight - 76)) {
            used += layout.get(visibleEnd++).height();
        }
        for (int i = offset; i < visibleEnd; i++) {
            var group = layout.get(i).elements();
            int y = rowY(i);
            if (dashboard() && hero(group)) {
                var pokemon = group.get(1);
                if (pokemon.actionable()) track(new PortraitButton(panelX + 17, y, panelWidth - 34,
                        layout.get(i).height() - 3, display(pokemon.label()), button -> activate(pokemon.id())));
                continue;
            }
            if (dashboard() && mission(group)) {
                var info = group.getFirst();
                if (font.width(display(info.value())) > panelWidth - 67) track(new InfoWidget(panelX + 17, y, panelWidth - 34, layout.get(i).height() - 3,
                        display(info.label()), display(info.value())));
                continue;
            }
            int columns = group.getFirst().kind() == PhonePage.Kind.GRID_CELL ? page.gridColumns() : group.size();
            int cellWidth = (panelWidth - 34 - (columns - 1) * 4) / columns;
            for (int column = 0; column < group.size(); column++) {
                var element = group.get(column);
                int x = panelX + 17 + column * (cellWidth + 4);
                if (dashboard() && element.kind() == PhonePage.Kind.VALUE && element.id().equals("gems")) {
                    track(new PortraitButton(x, y, cellWidth, layout.get(i).height() - 3, "Abrir loja de gemas",
                            button -> {
                                if (minecraft.getConnection() == null) return;
                                onClose();
                                GemGalleryScreen.fromPhone();
                                minecraft.getConnection().sendCommand("gemas");
                            }));
                    continue;
                }
                if (element.kind() == PhonePage.Kind.INPUT) {
                    var input = new EditBox(font, x + cellWidth / 2, y + 1, cellWidth / 2 - 3, 20,
                            Component.literal(display(element.label())));
                    input.setMaxLength(64);
                    input.setValue(drafts.getOrDefault(element.id(), ""));
                    input.setResponder(value -> drafts.put(element.id(), value));
                    inputs.put(element.id(), input);
                    track(input);
                    if (element.id().equals(focusedInput)) setFocused(input);
                    continue;
                }
                if (element.kind() != PhonePage.Kind.BUTTON) {
                    if (element.kind() == PhonePage.Kind.POKEMON && element.actionable()) {
                        track(new PortraitButton(x, y, cellWidth, layout.get(i).height() - 3,
                                display(element.label()), button -> activate(element.id())));
                    }
                    if ((element.kind() == PhonePage.Kind.VALUE || element.kind() == PhonePage.Kind.TEXT)
                            && infoHeight(element) > layout.get(i).height()) {
                        track(new InfoWidget(x, y, cellWidth, layout.get(i).height() - 3,
                                display(element.label()), display(element.value())));
                    }
                    if (element.kind() == PhonePage.Kind.GRID_CELL) {
                        track(new InfoWidget(x, y, cellWidth, layout.get(i).height() - 3,
                                display(element.label()), display(element.value())));
                    }
                    continue;
                }
                if (dashboard()) {
                    track(new DashboardButton(x, y, cellWidth, layout.get(i).height() - 3, element.id().equals("notices") ? unread : "",
                            display(element.label()), display(element.value()), element.icon(), button -> activate(element.id())));
                } else {
                    track(new PhoneButton(x, y, cellWidth, 21, display(element.label()), display(element.value()),
                            element.icon(), button -> activate(element.id())));
                }
            }
        }
        if (dashboard() && offset == 0 && panelWidth >= 215) {
            track(new PhoneButton(panelX + 17, panelY + panelHeight - 29, panelWidth - 116, 20,
                    "Benefícios", "", "", button -> minecraft.setScreen(new BenefitsScreen())));
        }
        if (offset > 0) {
            track(new PhoneButton(panelX + 17, panelY + panelHeight - 29, 78, 20, "‹ Anterior", "", "", button -> {
                int usedHeight = 0, start = offset;
                while (start > 0 && usedHeight + layout.get(start - 1).height() <= panelHeight - 76) {
                    usedHeight += layout.get(--start).height();
                }
                if (start == offset) start--;
                offset = start;
                rebuildButtons();
            }));
        }
        if (visibleEnd < layout.size()) {
            track(new PhoneButton(panelX + panelWidth - 95, panelY + panelHeight - 29, 78, 20, "Próximo", "", "", button -> {
                offset = visibleEnd;
                rebuildButtons();
            }));
        }
        track(new HomeButton(panelX + panelWidth / 2 - 25, panelY + panelHeight - 10));
    }

    private <T extends AbstractWidget> T track(T widget) {
        renderedWidgets.add(widget);
        return addRenderableWidget(widget);
    }

    private void activate(String id) {
        if (pending || !ClientPlayNetworking.canSend(PhonePackets.Activate.TYPE)) return;
        var submitted = new LinkedHashMap<String, String>();
        for (var field : page.elements()) {
            if (field.kind() == PhonePage.Kind.INPUT) submitted.put(field.id(), drafts.getOrDefault(field.id(), ""));
        }
        pending = true;
        ClientPlayNetworking.send(new PhonePackets.Activate(session, revision, ++sequence, id, new Gson().toJson(submitted)));
    }

    private String display(String text) {
        return translated.computeIfAbsent(text, PhoneScreen::resolveText);
    }

    private static String resolveText(String text) {
        var client = Minecraft.getInstance();
        return PhoneText.display(text, client.level == null ? null : client.level.registryAccess());
    }

    private int rowY(int index) {
        int y = panelY + 39;
        for (int i = offset; i < index; i++) y += layout.get(i).height();
        var elements = layout.get(index).elements();
        if (index == layout.size() - 1 && elements.size() == 2
                && elements.get(0).id().equals("travel") && elements.get(1).id().equals("open")) {
            y = Math.max(y, panelY + panelHeight - 55);
        }
        return y;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Render the world background before applying the phone's transform.
        boolean[] visible = new boolean[renderedWidgets.size()];
        for (int i = 0; i < renderedWidgets.size(); i++) {
            visible[i] = renderedWidgets.get(i).visible;
            renderedWidgets.get(i).visible = false;
        }
        super.render(graphics, mouseX, mouseY, delta);
        for (int i = 0; i < renderedWidgets.size(); i++) renderedWidgets.get(i).visible = visible[i];
        graphics.fill(0, 0, width, height, 0xA0081019);
        float progress = transitionProgress();
        float smooth = progress * progress * (3 - 2 * progress);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, height / 2.0F, 0);
        if (previousOrientation != null && previousOrientation != page.orientation()) {
            float direction = page.orientation() == PhonePage.Orientation.LANDSCAPE ? -1 : 1;
            float degrees = direction * 90 * (1 - smooth);
            double radians = Math.toRadians(degrees);
            double rotatedWidth = Math.abs(Math.cos(radians)) * panelWidth + Math.abs(Math.sin(radians)) * panelHeight;
            double rotatedHeight = Math.abs(Math.sin(radians)) * panelWidth + Math.abs(Math.cos(radians)) * panelHeight;
            float fit = (float) Math.min(1, Math.min((width - 12) / rotatedWidth, (height - 12) / rotatedHeight));
            graphics.pose().scale(fit, fit, 1);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        } else {
            float scale = .92F + .08F * smooth;
            graphics.pose().scale(scale, scale, 1);
        }
        graphics.pose().translate(-width / 2.0F, -height / 2.0F, 0);
        renderPhone(graphics, mouseX, mouseY, delta);
        for (var widget : renderedWidgets) widget.render(graphics, mouseX, mouseY, delta);
        graphics.pose().popPose();
    }

    private float transitionProgress() {
        if (com.pedrodalben.bigminecraftaddons.client.PhoneMotion.reduced()) return 1;
        int duration = previousOrientation != null && previousOrientation != page.orientation() ? 400 : 240;
        return Math.clamp((Util.getMillis() - openedAt) / (float) duration, 0.0F, 1.0F);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return transitionProgress() < 1 || super.mouseClicked(mouseX, mouseY, button);
    }

    private void renderPhone(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        var theme = page.theme();
        int shell = color(theme.shell()), accent = color(theme.accent());
        int text = color(theme.text()), muted = color(theme.muted());
        TrainerCase.draw(graphics, panelX, panelY, panelWidth, panelHeight, shell, accent);
        graphics.fillGradient(panelX + 11, panelY + 11, panelX + panelWidth - 11, panelY + panelHeight - 12,
                dashboard() ? 0xFF203750 : color(theme.screen()), dashboard() ? 0xFF52677D : color(theme.screen()));
        if (!theme.wallpaper().isEmpty()) {
            var wallpaper = ResourceLocation.tryParse(theme.wallpaper());
            if (wallpaper != null && minecraft != null && minecraft.getResourceManager().getResource(wallpaper).isPresent()) {
                graphics.blit(wallpaper, panelX + 11, panelY + 34, panelWidth - 22, panelHeight - 69,
                        0, 0, 256, 256, 256, 256);
            }
        }
        graphics.fill(panelX + 11, panelY + 11, panelX + panelWidth - 11, panelY + 34, color(theme.header()));
        graphics.fill(panelX + 11, panelY + 33, panelX + panelWidth - 11, panelY + 34, accent);
        String title = font.plainSubstrByWidth(display(page.title()), panelWidth - (dashboard() ? 68 : 100));
        graphics.drawCenteredString(font, title, panelX + panelWidth / 2, panelY + 19, 0xFFFFFFFF);
        if (dashboard() || !PhoneClient.supportsHome()) for (int i = 0; i < 4; i++) graphics.fill(panelX + 17 + i * 3, panelY + 25 - i * 2,
                panelX + 19 + i * 3, panelY + 27, 0xFFE5F8FF);
        graphics.renderOutline(panelX + panelWidth - 31, panelY + 18, 14, 8, 0xFFFFFFFF);
        graphics.fill(panelX + panelWidth - 29, panelY + 20, panelX + panelWidth - 19, panelY + 24, 0xFF8DEC65);

        int animatedPokemon = 0;
        for (int i = offset; i < visibleEnd; i++) {
            var row = layout.get(i);
            var element = row.elements().getFirst();
            if (element.kind() == PhonePage.Kind.BUTTON) continue;
            int y = rowY(i);
            if (dashboard() && hero(row.elements())) {
                animatedPokemon++;
                renderHero(graphics, row, y);
                continue;
            }
            if (dashboard() && mission(row.elements())) {
                renderMission(graphics, row, y);
                continue;
            }
            if (dashboard() && row.elements().size() == 2 && element.kind() == PhonePage.Kind.VALUE
                    && row.elements().get(1).kind() == PhonePage.Kind.VALUE) {
                renderBalances(graphics, row, y);
                continue;
            }
            if (element.kind() == PhonePage.Kind.GRID_CELL) {
                int cellWidth = (panelWidth - 34 - (page.gridColumns() - 1) * 4) / page.gridColumns();
                for (int column = 0; column < row.elements().size(); column++) {
                    var cell = row.elements().get(column);
                    int x = panelX + 17 + column * (cellWidth + 4);
                    rounded(graphics, x, y, cellWidth, row.height() - 3, 3, color(theme.card()));
                    drawIcon(graphics, cell.icon(), x + (cellWidth - 16) / 2, y + 1);
                    String progress = font.plainSubstrByWidth(display(cell.value()), Math.max(1, cellWidth - 4));
                    graphics.drawString(font, progress, x + (cellWidth - font.width(progress)) / 2, y + 19, text, false);
                }
                continue;
            }
            rounded(graphics, panelX + 16, y, panelWidth - 32, row.height() - 3, 3, color(theme.card()));
            int textX = panelX + 20;
            if (element.kind() == PhonePage.Kind.POKEMON) {
                int size = Math.min(56, row.height() - 4);
                boolean rotating = previousOrientation != null && previousOrientation != page.orientation()
                        && transitionProgress() < 1;
                if (animatedPokemon++ < 3) portraits.computeIfAbsent(element.id(), ignored -> new PhonePokemonPortrait())
                        .render(graphics, element.value(), textX, y, size, !rotating);
                else PhonePokemonPortrait.fallback(graphics, textX, y, size);
                int labelX = textX + size + 4;
                int labelWidth = panelX + panelWidth - 22 - labelX;
                graphics.drawString(font, font.plainSubstrByWidth(display(element.label()), labelWidth), labelX, y + row.height() / 2 - 10, text, false);
                String caption = PhonePokemonPortrait.caption(element.value());
                graphics.drawString(font, font.plainSubstrByWidth(caption, labelWidth), labelX, y + row.height() / 2 + 1, muted, false);
                if (element.actionable()) graphics.drawString(font, "›", panelX + panelWidth - 28,
                        y + row.height() / 2 - 4, muted, false);
                continue;
            }
            if (element.kind() == PhonePage.Kind.INPUT) {
                graphics.drawString(font, font.plainSubstrByWidth(display(element.label()), (panelWidth - 50) / 2),
                        textX, y + 7, text, false);
                continue;
            }
            if (element.kind() == PhonePage.Kind.PROGRESS) {
                graphics.drawString(font, font.plainSubstrByWidth(display(element.label()), panelWidth - 45), textX, y + 2, text, false);
                int trackWidth = panelWidth - 44;
                graphics.fill(textX, y + 14, textX + trackWidth, y + 19, 0xFF9CB7C7);
                try {
                    float fraction = Float.parseFloat(element.value());
                    if (Float.isFinite(fraction)) {
                        graphics.fill(textX, y + 14, textX + (int) (trackWidth * Math.clamp(fraction, 0F, 1F)), y + 19, accent);
                    }
                } catch (NumberFormatException ignored) {
                    // An unavailable provider leaves the neutral track visible.
                }
                continue;
            }
            if (drawIcon(graphics, element.icon(), textX, y + 3)) textX += 20;
            int max = panelX + panelWidth - 22 - textX;
            int lineY = y + 2;
            for (var line : font.split(Component.literal(display(element.label())), Math.max(1, max))) {
                if (lineY + 9 > y + row.height() - 3) break;
                graphics.drawString(font, line, textX, lineY, text, false);
                lineY += 10;
            }
            for (var line : font.split(Component.literal(display(element.value())), Math.max(1, max))) {
                if (lineY + 9 > y + row.height() - 3) break;
                graphics.drawString(font, line, textX, lineY, muted, false);
                lineY += 10;
            }
        }
        rounded(graphics, panelX + panelWidth / 2 - 16, panelY + panelHeight - 21, 32, 4, 2, 0xFF34495D);
        rounded(graphics, panelX + panelWidth / 2 - 9, panelY + panelHeight - 20, 18, 2, 1, accent);
    }

    private void renderHero(GuiGraphics graphics, LayoutRow row, int y) {
        var trainer = row.elements().get(0);
        var pokemon = row.elements().get(1);
        int x = panelX + 16, w = panelWidth - 32, h = row.height() - 3;
        int accent = color(page.theme().accent());
        rounded(graphics, x, y, w, h, 4, accent);
        rounded(graphics, x + 1, y + 1, w - 2, h - 2, 3, color(page.theme().header()));
        if (h >= 60) {
            var scene = ResourceLocation.fromNamespaceAndPath("bigminecraftaddons", "textures/gui/trainer_valley.png");
            graphics.blit(scene, x + 1, y + 1, w - 2, h - 2, 0, 0, 416, 160, 416, 160);
        }
        int avatarWidth = Math.max(18, Math.min(36, w / 5));
        int avatarX = x + w - avatarWidth - 4;
        int size = Math.max(8, Math.min(w / 3, h - 8));
        int portraitX = avatarX - size + 3;
        int textX = x + 8, textWidth = Math.max(10, portraitX - textX - 2);
        if (h > 31) {
            graphics.pose().pushPose();
            graphics.pose().translate(textX, y + h / 2 - 13, 0);
            String name = display(trainer.value());
            if (trainer.id().equals("trainer")) name = "Olá, " + name + "!";
            float nameScale = Math.min(1.25F, Math.max(.75F, (float) textWidth / Math.max(1, font.width(name))));
            graphics.pose().scale(nameScale, nameScale, 1);
            graphics.drawString(font, font.plainSubstrByWidth(name, (int) (textWidth / nameScale)), 0, 0, 0xFFFFFFFF);
            graphics.pose().popPose();
        }
        if (h > 52) {
            String name = font.plainSubstrByWidth(PhonePokemonPortrait.caption(pokemon.value()), Math.max(1, textWidth - 10));
            int tagY = y + h / 2 + 4;
            TrainerCase.cut(graphics, textX, tagY, font.width(name)+10, 15, 3, accent);
            TrainerCase.cut(graphics, textX+1, tagY+1, font.width(name)+8, 13, 3, color(page.theme().header()));
            graphics.drawString(font, name, textX+5, tagY+4, 0xFFFFFFFF, false);
        }
        boolean rotating = previousOrientation != null && previousOrientation != page.orientation() && transitionProgress() < 1;
        portraits.computeIfAbsent(pokemon.id(), ignored -> new PhonePokemonPortrait())
                .render(graphics, pokemon.value(), portraitX, y + 2, size, !rotating);
        if (!rotating && minecraft != null && minecraft.player != null && h > 31) {
            int top = y + 4, bottom = y + h - 4;
            int scale = Math.max(1, Math.min((bottom - top) / 2, avatarWidth));
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, avatarX, top, avatarX + avatarWidth,
                    bottom, scale, 0.0625F, avatarX + avatarWidth / 2F, top + (bottom - top) / 2F, minecraft.player);
        }
        if (pokemon.actionable() && h > 30) graphics.drawString(font, "›", x + w - 12, y + h - 13, accent, false);
    }

    private void renderBalances(GuiGraphics graphics, LayoutRow row, int y) {
        int w = (panelWidth - 38) / 2, accent = color(page.theme().accent());
        for (int column = 0; column < row.elements().size(); column++) {
            var element = row.elements().get(column);
            int x = panelX + 17 + column * (w + 4), h = row.height() - 3;
            rounded(graphics, x, y, w, h, 3, accent);
            rounded(graphics, x + 1, y + 1, w - 2, h - 2, 2, color(page.theme().header()));
            boolean icon = drawIcon(graphics, element.icon(), x + 4, y + Math.max(2, (h - 16) / 2));
            int textX = x + (icon ? 23 : 5), textWidth = Math.max(1, x + w - 4 - textX);
            graphics.drawString(font, font.plainSubstrByWidth(element.id().equals("gems") ? "Gemas  ›" : display(element.label()), textWidth), textX, y + 3, 0xFFC8EAF3, false);
            if (h > 21) graphics.drawString(font, font.plainSubstrByWidth(display(element.value()), textWidth),
                    textX, y + 14, 0xFFFFFFFF, false);
        }
    }

    private void renderMission(GuiGraphics graphics, LayoutRow row, int y) {
        var info = row.elements().get(0);
        var progress = row.elements().get(1);
        int x = panelX + 16, w = panelWidth - 32, h = row.height() - 3;
        TrainerCase.cut(graphics, x, y, w, h, 6, color(page.theme().card()));
        graphics.fill(x + 2, y + 4, x + 4, y + h - 4, color(page.theme().accent()));
        int textX = x + 8;
        if (drawIcon(graphics, info.icon(), textX, y + 4)) textX += 20;
        int textWidth = Math.max(1, x + w - 7 - textX);
        graphics.drawString(font, font.plainSubstrByWidth(display(info.label()), textWidth),
                textX, y + 4, color(page.theme().text()), false);
        if (h > 30) graphics.drawString(font, font.plainSubstrByWidth(display(info.value()), textWidth),
                textX, y + 15, color(page.theme().muted()), false);
        if (h > 24) {
            int start = textX, trackWidth = Math.max(1, x + w - 8 - start), trackY = y + h - 8;
            graphics.fill(start, trackY, start + trackWidth, trackY + 4, 0xFF8EAAB8);
            try {
                float fraction = Float.parseFloat(progress.value());
                if (Float.isFinite(fraction)) graphics.fill(start, trackY,
                        start + (int) (trackWidth * Math.clamp(fraction, 0F, 1F)), trackY + 4, 0xFFFF9E28);
            } catch (NumberFormatException ignored) {}
        }
    }

    private static int color(String value) {
        return (int) (0xFF000000L | Long.parseLong(value.substring(1), 16));
    }

    private static void rounded(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        graphics.fill(x + r, y, x + width - r, y + height, color);
        graphics.fill(x, y + r, x + width, y + height - r, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.ceil(Math.sqrt(r * r - (r - i - .5) * (r - i - .5)));
            graphics.fill(x + inset, y + i, x + width - inset, y + i + 1, color);
            graphics.fill(x + inset, y + height - i - 1, x + width - inset, y + height - i, color);
        }
    }

    private boolean drawIcon(GuiGraphics graphics, String rawId, int x, int y) {
        ResourceLocation icon = ResourceLocation.tryParse(rawId);
        if (rawId.isEmpty()) return false;
        if (icon != null && icon.getPath().startsWith("textures/") && icon.getPath().endsWith(".png")
                && minecraft != null && minecraft.getResourceManager().getResource(icon).isPresent()) {
            graphics.blit(icon, x, y, 0, 0, 16, 16, 16, 16);
            return true;
        }
        var item = icon != null && BuiltInRegistries.ITEM.containsKey(icon) ? BuiltInRegistries.ITEM.get(icon) : Items.PAPER;
        graphics.renderItem(new ItemStack(item == Items.AIR ? Items.PAPER : item), x, y);
        return true;
    }

    private final class HomeButton extends Button {
        HomeButton(int x, int y) {
            super(x, y, 50, 10, Component.literal("Início"), button -> MenuFiles.openDefault(minecraft), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(Component.literal("Início")));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            if (isHoveredOrFocused()) {
                TrainerCase.cut(graphics, getX() + 9, getY() + 2, 32, 6, 2, color(page.theme().accent()));
            }
        }
    }

    private final class PhoneButton extends Button {
        private final String icon;

        PhoneButton(int x, int y, int width, int height, String label, String description, String icon, OnPress press) {
            super(x, y, width, height, Component.literal(label), press, DEFAULT_NARRATION);
            this.icon = icon;
            setTooltipDelay(java.time.Duration.ofMillis(550));
            setTooltip(Tooltip.create(Component.literal(label + (description.isEmpty() ? "" : "\n" + description))));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int x = getX(), y = getY();
            boolean highlighted = isHoveredOrFocused();
            var theme = page.theme();
            int accent = color(theme.accent());
            rounded(graphics, x, y, getWidth(), getHeight(), 3, highlighted ? accent : 0xFF7898AA);
            rounded(graphics, x + 1, y + 1, getWidth() - 2, getHeight() - 2, 2, color(theme.card()));
            graphics.fill(x + 2, y + 3, x + 4, y + getHeight() - 3, accent);
            int[] colors = {0xFFB7DCEC, 0xFFEAD4BD, 0xFFCCE8D1, 0xFFE8C7D1, 0xFFE6DEAA};
            boolean hasIcon = !icon.isEmpty();
            if (hasIcon) {
                graphics.fill(x + 5, y + 2, x + 25, y + getHeight() - 2, colors[Math.floorMod(icon.hashCode(), colors.length)]);
                drawIcon(graphics, icon, x + 7, y + 2);
            }
            int textX = x + (hasIcon ? 28 : 9);
            String fullLabel = getMessage().getString();
            int available = getWidth() - (textX - x) - 16;
            String label = font.width(fullLabel) <= available ? fullLabel
                    : font.plainSubstrByWidth(fullLabel, Math.max(0, available - font.width("…"))) + "…";
            graphics.drawString(font, label, textX, y + 7, color(theme.text()), false);
            if (!fullLabel.startsWith("‹")) graphics.drawString(font, "›", x + getWidth() - 11, y + 7, color(theme.muted()), false);
        }
    }

    private final class DashboardButton extends Button {
        private final String icon;

        private final String badge;

        DashboardButton(int x, int y, int width, int height, String badge, String label, String description, String icon, OnPress press) {
            super(x, y, width, height, Component.literal(label), press, DEFAULT_NARRATION);
            this.badge = badge;
            this.icon = icon;
            setTooltipDelay(java.time.Duration.ofMillis(550));
            setTooltip(Tooltip.create(Component.literal(label + (description.isEmpty() ? "" : "\n" + description))));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int x = getX(), y = getY(), width = getWidth(), height = getHeight();
            var theme = page.theme();
            TrainerCase.cut(graphics, x, y, width, height, 5, isHoveredOrFocused() ? color(theme.accent()) : 0xFF293B52);
            TrainerCase.cut(graphics, x + 1, y + 1, width - 2, height - 3, 5, color(theme.card()));
            graphics.fill(x + 6, y + 2, x + width - 6, y + 3, 0x99FFFFFF);
            if (height > 30) {
                graphics.pose().pushPose();
                graphics.pose().translate(x + width / 2F - 11, y + 3, 0);
                graphics.pose().scale(1.375F, 1.375F, 1);
                drawIcon(graphics, icon, 0, 0);
                graphics.pose().popPose();
            }
            if (!badge.isEmpty() && !badge.equals("0")) {
                String count = badge.length() > 2 ? "99+" : badge;
                int size = font.width(count) + 5;
                rounded(graphics, x + width - size, y, size, 12, 5, 0xFFCF2637);
                graphics.drawString(font, count, x + width - size + 3, y + 2, 0xFFFFFFFF, false);
            }
            String full = getMessage().getString();
            int space = Math.max(1, width - 6);
            String label = font.width(full) <= space ? full
                    : font.plainSubstrByWidth(full, Math.max(0, space - font.width("…"))) + "…";
            int labelY = y + (height > 30 ? height - 12 : Math.max(2, (height - 9) / 2));
            float scale = Math.max(.75F, Math.min(1F, space / (float) Math.max(1, font.width(full))));
            if (scale * font.width(full) <= space) label = full;
            graphics.pose().pushPose();
            graphics.pose().translate(x + width / 2F, labelY, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(font, label, -font.width(label) / 2, 0, color(theme.text()), false);
            graphics.pose().popPose();
        }
    }

    private final class InfoWidget extends Button {
        InfoWidget(int x, int y, int width, int height, String label, String value) {
            super(x, y, width, height, Component.literal(label), button -> {}, DEFAULT_NARRATION);
            setTooltipDelay(java.time.Duration.ofMillis(550));
            setTooltip(Tooltip.create(Component.literal(label + "\n" + value)));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {}
    }

    private final class PortraitButton extends Button {
        PortraitButton(int x, int y, int width, int height, String label, OnPress press) {
            super(x, y, width, height, Component.literal(label), press, DEFAULT_NARRATION);
            if (!dashboard()) setTooltip(Tooltip.create(Component.literal(label)));
        }

        @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {}
    }

    @Override public void removed() {
        if (ClientPlayNetworking.canSend(PhonePackets.Close.TYPE)) {
            ClientPlayNetworking.send(new PhonePackets.Close(session));
        }
        super.removed();
    }

    @Override public boolean isPauseScreen() { return false; }
}
