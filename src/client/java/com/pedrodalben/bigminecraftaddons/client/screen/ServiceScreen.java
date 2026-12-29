package com.pedrodalben.bigminecraftaddons.client.screen;

import static com.pedrodalben.bigminecraftaddons.client.screen.MenuScreen.label;
import static com.pedrodalben.bigminecraftaddons.client.screen.MenuScreen.row;

import com.pedrodalben.bigminecraftaddons.menu.ServiceMenu;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Size;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.lwjgl.glfw.GLFW;

/** Keep vanilla container synchronization without exposing an inventory UI to JEI or FTB. */
final class ServiceScreen extends TrainerScreen implements MenuAccess<ServiceMenu> {
    private static final int GAP = 5;
    private static final long UNLOCK_FADE_MS = 1200;
    private final ServiceMenu menu;
    private final ServiceLayout layout;
    private final ServiceLayout.Page page;
    private java.util.Map<String,String> controls = java.util.Map.of();
    private final MenuTheme theme;
    private final int accent;
    private FlowLayout panel;
    private int bodyWidth, revision;
    private int detail = -1;
    private boolean contactError;
    private long contentVisibleAt = -1;
    private boolean pending, fetching, failed, enlarged;
    private VipPrivateView privateView;
    private VipQr qr;
    private io.wispforest.owo.ui.component.TextBoxComponent email;
    private io.wispforest.owo.ui.component.LabelComponent qrCountdown;
    private long lastSecond = -1;

    static void register() {
        VipPrivateView.register();
        registerService();
    }

    // MenuScreens requires a single Screen & MenuAccess<ServiceMenu> type for both views.
    @SuppressWarnings("unchecked")
    private static <S extends net.minecraft.client.gui.screens.Screen & MenuAccess<ServiceMenu>>
    void registerService() {
        MenuScreens.<ServiceMenu,S>register(ServiceMenu.TYPE, (menu, inventory, title) -> {
            if (menu.size==54 && menu.page.toString().equals("bigbanggyms:conquest")) return (S) new ConquestScreen(menu,title);
            if (PodiumScreen.accepts(menu)) return (S) new PodiumScreen(menu, title);
            if (GemGalleryScreen.accepts(menu)) return (S) new GemGalleryScreen(menu, title);
            if (!menu.skills.isEmpty()) return (S) new SkillsScreen(menu, title);
            return (S) new ServiceScreen(menu, inventory, title);
        });
    }

    private ServiceScreen(ServiceMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
        layout = menu.vip ? remoteLayout() : ServiceLayout.load(menu.page.getNamespace());
        page = layout.pages().getOrDefault(menu.page.getPath(), ServiceLayout.Page.DEFAULT);
        theme = layout.theme();
        accent = layout.accent();
    }

    private ServiceLayout remoteLayout() {
        try {
            var data = VipPresentation.parse(menu.vipLayout);
            var result = ServiceLayout.remote(menu.page.getPath(), data);
            controls = data.labels();
            return result;
        } catch (RuntimeException malformed) {
            failed = true;
            return ServiceLayout.GENERIC;
        }
    }

    private Component control(String key, int width, Component fallback) {
        String label = controls.get(key);
        return label == null ? fallback : Component.literal(fit(label, width - 6));
    }

    @Override public ServiceMenu getMenu() {
        return menu;
    }

    private void closeMenu() {
        if (menu.vip) VipNavigation.clear();
        onClose();
    }

    @Override public void onClose() {
        if (minecraft.screen != this) return;
        if (minecraft.player != null && minecraft.player.containerMenu == menu) {
            minecraft.player.closeContainer();
        } else {
            super.onClose();
        }
    }

    @Override public void removed() {
        if (qr != null) { qr.close(); qr = null; }
        if (privateView != null) { privateView.clear(); privateView = null; }
        if (email != null) email.setValue("");
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }

    @Override protected void build(FlowLayout root) {
        root.surface(theme.overlay);
        root.horizontalAlignment(HorizontalAlignment.CENTER);
        root.verticalAlignment(VerticalAlignment.CENTER);
        // Keep the sealed view inside the phone. Only the landscape layout needs
        // the full service width for multi-column item previews.
        int panelWidth = menu.vip ? Math.min(width - 24, menu.ticket.isEmpty() ? 416 : 294) : panelWidth();
        bodyWidth = panelWidth - 25;
        panel = Containers.verticalFlow(Sizing.fixed(panelWidth), Sizing.fixed(114)).gap(7);
        phonePanel = panel;
        panel.padding(Insets.of(10));
        panel.surface(theme.frame(accent));
        root.child(panel);
        redraw();
    }

    @Override public void tick() {
        super.tick();
        var player = minecraft.player;
        if (player == null || player.containerMenu != menu || !player.isAlive() || player.isRemoved()) {
            onClose();
            return;
        }
        if (!menu.ticket.isEmpty() && privateView == null && !fetching && !failed) {
            fetching = true;
            VipPrivateView.fetch(menu.ticket,null).whenCompleteAsync((data,error)->{
                if (minecraft.screen != this || minecraft.player == null || minecraft.player.containerMenu != menu) return;
                fetching = false;
                try {
                    if (error != null) throw new IllegalStateException();
                    VipPresentation.verifyNavigation(data, menu.back, menu.pagination);
                    privateView = new VipPrivateView(data, menu.page.toString(), title.getString(), menu.vipLayout);
                    if (privateView.bits != null) qr = new VipQr(privateView.bits);
                } catch (RuntimeException unavailable) { failed = true; }
                redraw();
            },minecraft);
        }
        if (privateView != null && contentVisibleAt>=0 && net.minecraft.Util.getMillis()-contentVisibleAt>180_000) {
            closeMenu();
            return;
        }
        if (qr != null && qrCountdown != null && lastSecond != menu.serverClock()/1000) {
            lastSecond=menu.serverClock()/1000;
            long t=Math.max(0,privateView.expires/1000-lastSecond);
            qrCountdown.text(Component.literal("    Expira em %02d:%02d:%02d".formatted(t/3600,t/60%60,t%60)));
        }
        if (privateView!=null && !privateView.links.isEmpty() && privateView.expires>0 && privateView.expires<=menu.serverClock()) {
            privateView.links.keySet().forEach(privateView.items::remove);
            privateView.links.clear();
            redraw();
        }
        if (qr != null && privateView.expires <= menu.serverClock()) {
            qr.close();
            qr = null;
            enlarged = false;
            redraw();
        }
        if (!invalid && revision != menu.revision()) {
            pending = false;
            redraw();
        }
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (detail >= 0 && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            inspect(-1);
            return true;
        }
        if (menu.vip && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (enlarged) enlarged=false;
            else if (allows(menu.back,0) && !failed) send(menu.back,0);
            else { onClose(); VipNavigation.back(minecraft,false); }
            return true;
        }
        if (enlarged) return true;
        if (email != null && email.isFocused()) return super.keyPressed(keyCode,scanCode,modifiers);
        if (minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            closeMenu();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!enlarged || qr==null || menu.serverClock()>=privateView.expires) {
            super.render(graphics,mouseX,mouseY,delta);
            return;
        }
        var window=minecraft.getWindow();
        int w=window.getWidth(), h=window.getHeight();
        int pixels=VipDisplayPolicy.zoomPixels(w,h);
        graphics.fill(0,0,width,height,0xF510191B);
        graphics.pose().pushPose();
        float scale=(float)(1.0/window.getGuiScale());
        graphics.pose().scale(scale,scale,1);
        qr.draw(graphics,(w-pixels)/2,(h-pixels)/2,pixels);
        graphics.pose().popPose();
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if (enlarged) { enlarged=false; return true; }
        // A second click on the old card must not activate a new page underneath it.
        if (contentVisibleAt >= 0 && net.minecraft.Util.getMillis() - contentVisibleAt < 350
                && (menu.vip || findRole("action") >= 0)) return true;
        return super.mouseClicked(x,y,button);
    }

    private void inspect(int slot) {
        detail = slot;
        redraw();
    }

    private boolean allows(int slot, int button) {
        if (failed) return false;
        if (!menu.ticket.isEmpty())
            return button == 0 && privateView != null && privateView.buttons.containsKey(slot);
        if (slot >= 0 && slot < menu.size && menu.page.getNamespace().equals("bigbangessentials")
                && menu.page.getPath().equals("editor")) {
            var data = item(slot).get(DataComponents.CUSTOM_DATA);
            return data != null && data.copyTag().getBoolean(button == 0 ? "bma_primary" : "bma_secondary");
        }
        return menu.allows(slot, button);
    }

    private void send(int logical, int button) {
        if (failed) return;
        if (privateView != null && privateView.links.containsKey(logical)) {
            if (!pending && minecraft.screen==this && minecraft.player!=null && minecraft.player.containerMenu==menu
                    && (privateView.expires==0 || privateView.expires>menu.serverClock()))
                net.minecraft.Util.getPlatform().openUri(privateView.links.get(logical));
            return;
        }
        if (pending || minecraft.player == null || minecraft.player.containerMenu != menu
                || minecraft.screen != this || minecraft.gameMode == null || !allows(logical, button)) return;
        if (!menu.ticket.isEmpty() && privateView == null) return;
        pending = true;
        if (menu.vip) {
            String token = privateView == null ? menu.vipButton(logical) : privateView.buttons.get(logical);
            if (token == null || token.isEmpty()) { closeMenu(); return; }
            if (privateView != null && logical == privateView.inputSlot && email != null) {
                VipPrivateView.fetch(menu.ticket,email.getValue().strip()).whenCompleteAsync((data,error)->{
                    if (minecraft.screen != this || minecraft.player == null || minecraft.player.containerMenu != menu) return;
                    if (error != null || !data.has("contact")) {
                        pending = false;
                        contactError = true;
                        redraw();
                        return;
                    }
                    email.setValue("");
                    VipPrivateView.reply(token,data.get("contact").getAsString());
                },minecraft);
            } else VipPrivateView.reply(token,"");
            return;
        }
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, menu.position(logical), button,
                ClickType.PICKUP, minecraft.player);
    }

    private ItemStack item(int logical) {
        if (privateView != null) return privateView.items.getOrDefault(logical, ItemStack.EMPTY);
        return menu.getSlot(menu.position(logical)).getItem();
    }

    private String name(int logical) {
        return item(logical).getHoverName().getString();
    }

    private String fit(String value, int available) {
        if (font.width(value) <= available) return value;
        return font.plainSubstrByWidth(value, Math.max(0, available - font.width("…"))) + "…";
    }

    // Optional server hints on service_v1. Untagged menus retain their existing layout.
    private String role(int slot) {
        if (!menu.page.getNamespace().equals("bigbangessentials") || !menu.page.getPath().equals("menu")) return "";
        var data = item(slot).get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString("bma_role");
    }

    private int findRole(String role) {
        for (int slot = 0; slot < menu.size; slot++) {
            if (role.equals(role(slot)) && !item(slot).isEmpty()) return slot;
        }
        return -1;
    }

    private ButtonComponent controlButton(int slot, int width, boolean primary) {
        var control = button(Component.literal(fit(name(slot), width - 10)), width, () -> send(slot, 0), primary);
        control.active(allows(slot, 0));
        var hint = new ArrayList<Component>();
        hint.add(Component.literal(name(slot)));
        for (var line : lore(slot)) hint.add(Component.literal(line.getString()));
        control.tooltip(hint);
        return control;
    }

    private void toolbar(int search) {
        var tools = row(Sizing.fixed(22)).gap(GAP);
        tools.child(controlButton(search, 82, false));
        int results = findRole("results");
        if (results >= 0) {
            var count = label(Component.literal(name(results)), theme.colors.text());
            count.horizontalSizing(Sizing.expand());
            count.horizontalTextAlignment(HorizontalAlignment.CENTER);
            tools.child(count);
        }
        int clear = findRole("clear_filters");
        if (clear >= 0) tools.child(controlButton(clear, 54, false));
        panel.child(tools);
    }

    private void footer(List<Integer> slots) {
        if (slots.isEmpty()) return;
        var footer = row(Sizing.fixed(22)).gap(GAP);
        int width = (bodyWidth - GAP * (slots.size() - 1)) / slots.size();
        for (int slot : slots) footer.child(controlButton(slot, width, role(slot).equals("apply")));
        panel.child(footer);
    }

    private void redraw() {
        revision = menu.revision();
        panel.clearChildren();
        if (detail >= 0 && item(detail).isEmpty()) detail = -1;
        panel.child(header());
        if (failed || (!menu.ticket.isEmpty() && privateView == null)) {
            panel.child(label(Component.literal(failed ? "Tela indisponível. Reabra a Central." : "Abrindo tela privada…"), theme.colors.text()));
            return;
        }
        if (revision == 0 && privateView == null) return;
        if (contentVisibleAt < 0) contentVisibleAt = net.minecraft.Util.getMillis();

        int search = detail < 0 ? findRole("search") : -1;
        if (search >= 0) toolbar(search);
        int all = findRole("sale_all"), none = findRole("sale_none");
        if (all >= 0 && none >= 0) {
            int half = (bodyWidth - GAP) / 2;
            panel.child(row(Sizing.fixed(22)).gap(GAP)
                    .child(controlButton(all, half, false)).child(controlButton(none, half, false)));
        }
        var body = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(GAP);
        var scroll = Containers.verticalScroll(Sizing.fill(), Sizing.expand(), body);
        scroll.padding(Insets.right(5));
        scroll.scrollbarThiccness(3);
        panel.child(scroll);
        if (hasPurchaseSummary()) summary(body, 0, false);
        if (privateView != null && privateView.input) {
            String value = email == null ? "" : email.getValue();
            email = Components.textBox(Sizing.fill());
            email.setMaxLength(254);
            email.setValue(value);
            email.setHint(Component.literal(controls.getOrDefault("email", "E-mail")));
            body.child(email);
            if (contactError) {
                var error = label(Component.literal("Confira o e-mail e tente novamente."), 0xFFFFAA88);
                error.horizontalSizing(Sizing.fill());
                body.child(error);
            }
        }
        if (qr != null) {
            int size=128;
            var box = row(Sizing.fixed(size));
            box.horizontalAlignment(HorizontalAlignment.CENTER);
            var image = new ButtonComponent(Component.literal("Pix"), ignored -> {}) {
                @Override public void renderWidget(GuiGraphics context, int mx,int my,float delta) {
                    if (qr != null && privateView.expires > menu.serverClock()) qr.draw(context,getX(),getY(),size);
                }
            };
            image.sizing(Sizing.fixed(size),Sizing.fixed(size));
            box.child(image);
            body.child(box);
            var controls=row(Sizing.fixed(22));
            controls.child(button(control("zoom",84,Component.literal("QR")),84,()->enlarged=true,false));
            var countdown=label(Component.empty(),accent);
            controls.child(countdown);
            body.child(controls);
            qrCountdown = countdown;
            lastSecond=-1;
        } else if (privateView != null && privateView.bits != null)
            body.child(label(Component.literal("Pix expirado. Confira a situação do pedido."),accent));
        if (detail >= 0) details(body);
        else overview(body);

        // Measure only when the content changes. Short menus fit their cards.
        body.inflate(Size.of(bodyWidth, height));
        int footer = Math.max(0, panel.children().size() - 2) * 29;
        int desired = (menu.vip && bodyWidth < 304 ? 81 : 56) + body.height() + footer;
        if (menu.vip) {
            int limit = Math.min(height - 24, menu.ticket.isEmpty() ? 292 : 360);
            panel.verticalSizing(Sizing.fixed(Math.min(limit, Math.max(216, desired))));
            return;
        }
        panel.verticalSizing(Sizing.fixed(Math.clamp(desired, 114, panelHeight())));
    }

    // Slot zero describes the selection. A generic detail screen would hide the form actions.
    private boolean hasPurchaseSummary() {
        return privateView != null && (privateView.input || menu.page.getPath().equals("review"))
                && !item(0).isEmpty() && !privateView.buttons.containsKey(0) && !privateView.links.containsKey(0);
    }

    private void overview(FlowLayout body) {
        page.playerPreviewSlot().ifPresent(slot -> addPlayerPreview(body, slot));
        var remaining = new LinkedHashSet<Integer>();
        int nav = menu.size - 9;
        for (int i = 0; i < menu.size; i++) {
            if (i == menu.back || i == menu.close || item(i).isEmpty()) continue;
            if (i == 0 && hasPurchaseSummary()) continue;
            if (menu.pagination && (i == nav + 2 || i == nav + 4 || i == nav + 6)) continue;
            if (menu.page.getNamespace().equals("bigbangessentials")
                    && (name(i).replaceAll("(?i)§[0-9a-fk-or]", "").isBlank()
                        || (menu.page.getPath().equals("editor") && name(i).contains("§m")))
                    && lore(i).isEmpty() && !allows(i, 0) && !allows(i, 1)) continue;
            remaining.add(i);
        }
        boolean review = remaining.remove(findRole("sale_all"));
        remaining.remove(findRole("sale_none"));
        int submit = review ? findRole("apply") : -1;
        remaining.remove(submit);
        var navigationSlots = new ArrayList<Integer>();
        for (String role : List.of("back", "previous", "clear_filters", "next", "apply")) {
            int slot = findRole(role);
            if (remaining.remove(slot) && allows(slot, 0) && !(role.equals("clear_filters") && findRole("search") >= 0))
                navigationSlots.add(slot);
        }
        remaining.remove(findRole("close"));
        remaining.remove(findRole("search"));
        remaining.remove(findRole("results"));
        var tabs = remaining.stream().filter(i -> role(i).equals("tab") || role(i).equals("selected")).toList();
        if (!tabs.isEmpty()) {
            int columns = bodyWidth >= 320 ? 5 : 3;
            int width = (bodyWidth - GAP * (columns - 1)) / columns;
            for (int i = 0; i < tabs.size(); i += columns) {
                var tabRow = row(Sizing.fixed(22)).gap(GAP);
                for (int slot : tabs.subList(i, Math.min(i + columns, tabs.size())))
                    tabRow.child(controlButton(slot, width, role(slot).equals("selected")));
                body.child(tabRow);
            }
            remaining.removeAll(tabs);
        }
        var fields = remaining.stream().filter(i -> role(i).equals("field")).toList();
        if (!fields.isEmpty()) {
            int width = (bodyWidth - GAP) / 2;
            for (int i = 0; i < fields.size(); i += 2) {
                var pair = row(Sizing.fixed(23)).gap(GAP);
                pair.child(controlButton(fields.get(i), width, false));
                if (i + 1 < fields.size()) pair.child(controlButton(fields.get(i + 1), width, false));
                body.child(pair);
            }
            remaining.removeAll(fields);
        }
        var contentSlots = remaining.stream().filter(i -> role(i).equals("info") || role(i).equals("listing")).toList();
        cards(body, contentSlots, 1, 20, false);
        remaining.removeAll(contentSlots);
        var actions = remaining.stream().filter(i -> role(i).equals("action")).toList();
        for (int slot : actions) body.child(controlButton(slot, bodyWidth, false));
        remaining.removeAll(actions);
        footer(navigationSlots);
        if (review) {
            if (submit >= 0) panel.child(controlButton(submit, bodyWidth, true));
            else panel.child(button(Component.literal("Selecione um tipo para vender"), bodyWidth, () -> {}, false).active(false));
            int available = (bodyWidth - GAP) / 2 - 51;
            boolean pairs = bodyWidth >= 330 && remaining.stream().allMatch(slot -> font.width(name(slot)) <= available);
            cards(body, List.copyOf(remaining), pairs ? 2 : 1, 12, false);
            return;
        }
        if (findRole("category") >= 0) {
            cards(body, List.copyOf(remaining), bodyWidth >= 330 ? 2 : 1, 8, false);
            return;
        }
        for (var group : page.groups()) {
            var slots = group.slots().stream().filter(remaining::remove).toList();
            if (slots.isEmpty()) continue;
            group.heading().ifPresent(text -> {
                var heading = label(text.component().withStyle(ChatFormatting.BOLD), accent);
                heading.horizontalSizing(Sizing.fill());
                body.child(heading);
            });
            cards(body, slots, group.columns(), group.lines(), group.highlight());
        }
        cards(body, List.copyOf(remaining), page.columns(), page.lines(), false);
        if (remaining.isEmpty()) {
            page.empty().ifPresent(caption -> {
                var empty = label(caption.component(), theme.colors.muted());
                empty.horizontalSizing(Sizing.fill());
                body.child(empty);
            });
        }
        if (menu.pagination) {
            var footer = row(Sizing.fixed(22));
            footer.child(navigation(nav + 2, "previous"));
            var info = label(Component.literal(name(nav + 4)), theme.colors.text());
            info.horizontalSizing(Sizing.expand());
            info.horizontalTextAlignment(HorizontalAlignment.CENTER);
            footer.child(info).child(navigation(nav + 6, "next"));
            panel.child(footer);
        }
    }

    private void addPlayerPreview(FlowLayout body, int slot) {
        if (slot >= menu.size || minecraft.level == null || minecraft.player == null) return;
        var identity = item(slot).get(DataComponents.PROFILE);
        if (identity == null || identity.id().isEmpty()) return;
        var id = identity.id().orElseThrow();
        var loaded = minecraft.level.getPlayerByUUID(id);
        var model = loaded != null ? loaded : new RemotePlayer(minecraft.level, identity.gameProfile());
        var box = row(Sizing.fixed(106));
        box.surface(theme.card);
        box.child(new PlayerPreview(theme, () -> model, menu.frame, menu.backdrop));
        body.child(box);
    }

    private FlowLayout header() {
        boolean compact = menu.vip && bodyWidth < 304;
        var header = row(Sizing.fixed(27)).gap(5);
        var badge = Containers.horizontalFlow(Sizing.fixed(26), Sizing.fixed(26));
        badge.surface(theme.badge);
        badge.horizontalAlignment(HorizontalAlignment.CENTER);
        badge.verticalAlignment(VerticalAlignment.CENTER);
        badge.child(Components.item(new ItemStack(BuiltInRegistries.ITEM.get(layout.icon()))));
        boolean back = detail >= 0 || allows(menu.back, 0);
        int available = bodyWidth - (back ? 204 : 142) + (compact ? 48 : 0);
        var headings = Containers.verticalFlow(Sizing.expand(), Sizing.content()).gap(3);
        String path = layout.title().component().getString();
        int separator = path.lastIndexOf('/');
        String section = path.substring(separator + 1).strip();
        if (separator >= 0 && !section.isEmpty() && font.width(path) > available) path = section;
        var breadcrumb = label(Component.literal(fit(path, available)), accent);
        breadcrumb.tooltip(layout.title().component());
        headings.child(breadcrumb);
        String heading = ChatFormatting.stripFormatting(title.getString());
        if (findRole("search") >= 0 && heading.contains(" · ")) {
            int split = heading.indexOf(" · ");
            breadcrumb.text(Component.literal(fit(heading.substring(split + 3), available)));
            heading = heading.substring(0, split);
        }
        if (privateView != null && !privateView.amount.isEmpty()) heading = "Pix · " + privateView.amount;
        if (findRole("sale_all") >= 0 || findRole("category") >= 0) {
            int split = heading.lastIndexOf(" • ");
            if (split >= 0) {
                breadcrumb.text(Component.literal(fit(heading.substring(0, split), available)));
                heading = heading.substring(split + 3);
            }
            if (font.width(heading) > available - 18 && findRole("sale_all") >= 0) {
                breadcrumb.text(Component.literal("Itens disponíveis"));
                heading = "para venda";
            }
        }
        var caption = label(Component.literal(fit(heading, available - 12)).withStyle(ChatFormatting.BOLD),
                theme.colors.text());
        caption.tooltip(Component.literal(title.getString()));
        headings.child(caption);
        header.child(badge).child(headings);
        if (back) {
            Component text = detail >= 0 || menu.vip ? control("back",57,text("back")) : Component.literal(fit(name(menu.back), 49));
            header.child(button(text, 57, () -> {
                if (detail >= 0) inspect(-1);
                else if (failed || !menu.ticket.isEmpty() && privateView==null) { onClose(); VipNavigation.back(minecraft,true); }
                else send(menu.back, 0);
            }, false));
        }
        var central = button(Component.literal("Início"), 43, this::phoneHome, false);
        if (!compact) header.child(central);
        else {
            var navigation = Containers.verticalFlow(Sizing.fill(), Sizing.content()).gap(4);
            header.child(button(control("close",48,MenuFiles.text("close")), 48, this::closeMenu, false));
            navigation.child(header);
            navigation.child(central);
            return navigation;
        }
        return header.child(button(control("close",48,MenuFiles.text("close")), 48, this::closeMenu, false));
    }

    private ButtonComponent button(Component caption, int width, Runnable action, boolean highlight) {
        var button = Components.button(caption, ignored -> action.run()).textShadow(false)
                .renderer((context, widget, delta) -> theme.drawButton(context, widget, highlight
                        ? MenuTheme.ButtonRole.ACTION : MenuTheme.ButtonRole.STANDARD, accent));
        button.sizing(Sizing.fixed(width), Sizing.fixed(21));
        return button;
    }

    @Override protected void phoneHome() {
        closeMenu();
        MenuFiles.openDefault(minecraft);
    }

    private ButtonComponent navigation(int slot, String key) {
        var title = item(slot).isEmpty() ? text(key) : Component.literal(name(slot));
        return button(menu.vip ? Component.literal(fit(title.getString(),70)) : title, 76, () -> send(slot, 0), false).active(allows(slot, 0));
    }

    private void cards(FlowLayout body, List<Integer> slots, int preferred, int lines, boolean highlight) {
        int columns = Math.clamp(bodyWidth / (menu.vip ? 136 : 106), 1, preferred);
        int w = (bodyWidth - GAP * (columns - 1)) / columns;
        for (int i = 0; i < slots.size(); i += columns) {
            int h = 0;
            var cards = new ArrayList<Card>();
            for (int j = i; j < Math.min(i + columns, slots.size()); j++) {
                Card card = new Card(slots.get(j), w, lines, highlight);
                cards.add(card);
                h = Math.max(h, card.heightNeeded());
            }
            FlowLayout row = row(Sizing.fixed(h)).gap(GAP);
            for (Card card : cards) row.child(card);
            body.child(row);
        }
    }

    private List<Component> lore(int slot) {
        var lines = item(slot).getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines();
        if (menu.page.getNamespace().equals("bigbangessentials")
                && item(slot).is(net.minecraft.world.item.Items.PLAYER_HEAD)
                && lines.stream().anyMatch(line -> line.getString().contains("IVs perfeitos:"))) {
            return lines.stream().filter(line -> !line.getString().strip().toLowerCase(java.util.Locale.ROOT).startsWith("uuid:")).toList();
        }
        return lines;
    }

    private String pokemonIdentity(int slot) {
        var data = item(slot).get(DataComponents.CUSTOM_DATA);
        var tag = data == null ? new net.minecraft.nbt.CompoundTag() : data.copyTag();
        String name = tag.getString("bma_pokemon_species");
        String formName = tag.getString("bma_pokemon_form");
        boolean shiny = tag.getBoolean("bma_pokemon_shiny");
        // Older Essentials menus expose these values in their configured name and lore.
        if (name.isBlank() && menu.page.getNamespace().equals("bigbangessentials")
                && item(slot).is(net.minecraft.world.item.Items.PLAYER_HEAD)) {
            var lines = lore(slot);
            boolean marketPokemon = lines.stream().anyMatch(line -> line.getString().contains("IVs perfeitos:"))
                    && lines.stream().anyMatch(line -> line.getString().contains("Shiny:"));
            boolean speciesFilter = lines.stream().anyMatch(line -> line.getString().contains("Ver anúncios ativos desta espécie."));
            String title = name(slot);
            int level = title.lastIndexOf(" Lv.");
            if (marketPokemon && level > 0 && title.substring(level + 4).matches("[0-9]+")) name = title.substring(0, level).strip();
            else if (marketPokemon && lines.stream().anyMatch(line -> line.getString().startsWith("Nível:"))) name = title.strip();
            else if (speciesFilter) name = title.strip();
            for (var line : lines) {
                String text = line.getString().strip();
                if (text.startsWith("Forma:")) formName = text.substring("Forma:".length()).strip();
                if (text.toLowerCase(java.util.Locale.ROOT).contains("shiny: sim")) shiny = true;
            }
        }
        if (name.isBlank()) return "";
        final String speciesName = name;
        var species = com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getSpecies().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(speciesName)).findFirst().orElse(null);
        if (species == null || species.getResourceIdentifier() == null) return "";
        var aspects = new java.util.LinkedHashSet<String>();
        if (!formName.isBlank()) {
            var form = species.getFormByName(formName);
            if (form != null) aspects.addAll(form.getAspects());
        }
        if (shiny) aspects.add("shiny");
        return species.getResourceIdentifier() + (aspects.isEmpty() ? "" : "|" + String.join(",", aspects));
    }

    private void summary(FlowLayout body, int slot, boolean framed) {
        var summary = row(Sizing.content());
        if (framed) {
            summary.surface(theme.card);
            summary.padding(Insets.of(8));
        } else {
            summary.gap(6);
        }
        var heading = label(Component.literal(name(slot)).withStyle(ChatFormatting.BOLD), theme.colors.text());
        heading.horizontalSizing(Sizing.expand());
        String identity = pokemonIdentity(slot);
        if (identity.isEmpty()) summary.child(Components.item(item(slot)));
        else summary.child(new MarketPortrait(identity));
        body.child(summary.child(heading));
        for (var line : lore(slot)) {
            var paragraph = label(Component.literal(line.getString()), theme.colors.muted());
            paragraph.horizontalSizing(Sizing.fill());
            body.child(paragraph);
        }
    }

    private void details(FlowLayout body) {
        summary(body, detail, true);
        boolean primaryAllowed = allows(detail, 0) || privateView != null && privateView.links.containsKey(detail);
        if (primaryAllowed || allows(detail, 1)) {
            var actions = row(Sizing.fixed(22));
            boolean secondary = allows(detail, 1);
            int primaryWidth = secondary ? bodyWidth - 88 : bodyWidth;
            var buttons = page.buttons().filter(ignored -> secondary);
            String primary = buttons.map(b -> b.primary().component().getString()).orElseGet(() -> name(detail));
            if (primaryAllowed) actions.child(button(Component.literal(fit(primary, primaryWidth - 14)), primaryWidth,
                    () -> send(detail, 0), true));
            if (secondary) {
                String other = buttons.map(b -> b.secondary().component().getString())
                        .orElseGet(() -> text("secondary").getString());
                actions.child(button(Component.literal(fit(other, 72)), 80, () -> send(detail, 1), false));
            }
            panel.child(actions);
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen.bigminecraftaddons.services." + key, args);
    }

    private static final class MarketPortrait extends io.wispforest.owo.ui.base.BaseComponent {
        private final String identity;
        private final PhonePokemonPortrait portrait = new PhonePokemonPortrait();

        private MarketPortrait(String identity) {
            this.identity = identity;
            sizing(Sizing.fixed(26), Sizing.fixed(26));
        }

        @Override public void draw(io.wispforest.owo.ui.core.OwoUIDrawContext context,
                                   int mouseX, int mouseY, float partialTicks, float delta) {
            portrait.render(context, identity, x(), y(), 26, true, 1.5F);
        }
    }

    private final class Card extends ButtonComponent {
        private int cardAccent = accent;
        private final int slot;
        private final boolean primary, secondary, highlight, inspectable, listing, choice;
        private final List<String> lines;
        private final String caption;
        private final long deadline;
        private final int textWidth;
        private final String pokemon;
        private final PhonePokemonPortrait pokemonPortrait = new PhonePokemonPortrait();
        private long countdownSecond = -1;
        private String countdown = "";

        Card(int slot, int width, int maxLines, boolean highlight) {
            super(Component.literal(name(slot)), ignored -> {});
            this.slot = slot;
            pokemon = pokemonIdentity(slot);
            primary = allows(slot, 0) || privateView != null && privateView.links.containsKey(slot);
            secondary = allows(slot, 1);
            String kind = role(slot);
            choice = kind.equals("sale_checked") || kind.equals("sale_unchecked");
            boolean category = kind.equals("category");
            this.highlight = highlight || kind.equals("sale_checked") || Boolean.TRUE.equals(item(slot).get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))
                    && !item(slot).getItem().components().has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
            textWidth = width - 51;
            var custom = item(slot).get(DataComponents.CUSTOM_DATA);
            if (menu.vip && custom != null && custom.copyTag().contains("bma_accent"))
                cardAccent = 0xFF000000 | custom.copyTag().getInt("bma_accent");
            if ((menu.previewMask & (1L << slot)) != 0) {
                tooltip(net.minecraft.client.gui.screens.Screen.getTooltipFromItem(minecraft,item(slot)));
            }
            deadline = custom == null || menu.serverClock() == 0 ? 0 : custom.copyTag().getLong("bma_deadline_ms");
            caption = fit(name(slot), textWidth);
            String description = lore(slot).stream().map(Component::getString)
                    .filter(line -> !line.isBlank()).collect(Collectors.joining("  •  "));
            var wrapped = font.getSplitter().splitLines(Component.literal(description), textWidth, Style.EMPTY);
            listing = role(slot).equals("listing");
            boolean structured = listing || kind.equals("info") || choice || category;
            if (structured) {
                wrapped = new ArrayList<>();
                var details = lore(slot);
                if (choice || category) details = details.stream().limit(choice ? 2 : 1).toList();
                for (var line : details) if (!line.getString().isBlank())
                    wrapped.addAll(font.getSplitter().splitLines(Component.literal(line.getString()), textWidth, Style.EMPTY));
            }
            inspectable = !structured && (menu.vip && (menu.previewMask & (1L << slot)) != 0 || secondary
                    || !caption.equals(name(slot)) || !description.isBlank());
            if (choice) tooltip(Component.literal(kind.equals("sale_checked") ? "Desmarcar " + name(slot) : "Marcar " + name(slot)));
            if (structured && !caption.equals(name(slot))) tooltip(Component.literal(name(slot)));
            lines = new ArrayList<>(maxLines);
            for (int i = 0; i < Math.min(maxLines, wrapped.size()); i++) {
                String line = wrapped.get(i).getString().strip();
                if (i == maxLines - 1 && wrapped.size() > maxLines) {
                    line = font.plainSubstrByWidth(line, textWidth - font.width("…")).stripTrailing();
                    if (line.endsWith("•")) line = line.substring(0, line.length() - 1).stripTrailing();
                    line += "…";
                }
                if (!line.isBlank()) lines.add(line);
            }
            sizing(Sizing.fixed(width), Sizing.fill());
            active(primary || inspectable);
            onPress(ignored -> {
                if (primary) send(slot, 0);
                else inspect(slot);
            });
        }

        int heightNeeded() {
            return Math.max(highlight ? 44 : 34, (listing ? 19 : 23) + 11 * (lines.size() + (deadline == 0 ? 0 : 1)));
        }

        @Override public boolean mouseClicked(double x, double y, int button) {
            if (active && clicked(x, y)) {
                if (button == 1 && secondary) {
                    send(slot, 1);
                    return true;
                }
                if (inspectable && (button == 1 || button == 0 && x >= getX() + getWidth() - 19)) {
                    inspect(slot);
                    return true;
                }
            }
            return super.mouseClicked(x, y, button);
        }

        @Override public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            int x = getX(), y = getY(), right = x + getWidth(), h = getHeight();
            var palette = theme.colors;
            boolean over = active && isHoveredOrFocused();
            int fill = choice && highlight ? (over ? palette.buttonHover() : palette.button())
                    : highlight ? (over ? palette.emphasizedHover() : palette.emphasizedButton())
                    : over ? palette.buttonHover() : primary ? palette.card() : palette.emptySlot();
            context.fill(x, y, right, y + h, fill);
            context.renderOutline(x, y, getWidth(), h, over || highlight ? cardAccent : palette.border());
            if (menu.highlighted(slot)) {
                long age = net.minecraft.Util.getMillis() - contentVisibleAt;
                if (age >= 0 && age < UNLOCK_FADE_MS) {
                    int alpha = (int) ((UNLOCK_FADE_MS - age) * 160 / UNLOCK_FADE_MS);
                    int glow = (alpha << 24) | (accent & 0xFFFFFF);
                    context.fill(x + 1, y + 1, right - 1, y + 3, glow);
                    context.renderOutline(x, y, getWidth(), h, glow);
                }
            }
            int center = y + h / 2;
            context.fill(x + 5, center - 11, x + 27, center + 11, palette.track());
            if (menu.vip && cardAccent != accent) context.fill(x, y, x+2, y+h, cardAccent);
            if (pokemon.isEmpty()) context.renderItem(item(slot), x + 8, center - 8);
            else pokemonPortrait.render(context, pokemon, x + 5, center - 11, 22, true, 1.5F);
            if ((menu.previewMask & (1L << slot)) != 0)
                context.renderItemDecorations(font,item(slot), x+8,center-8,String.valueOf(item(slot).getCount()));
            int top = center - (8 + (lines.size() + (deadline == 0 ? 0 : 1)) * 11) / 2;
            context.drawString(font, caption, x + 31, top, highlight || cardAccent != accent ? cardAccent : palette.text(), false);
            boolean price = listing;
            for (var line : lines) {
                top += 11;
                context.drawString(font, line, x + 31, top, price ? accent : highlight ? palette.text() : palette.muted(), false);
                price = false;
            }
            if (deadline != 0) {
                long seconds = Math.max(0L, (deadline - menu.serverClock() + 999L) / 1000L);
                if (seconds != countdownSecond) {
                    countdownSecond = seconds;
                    long hours = seconds / 3600L;
                    if (seconds == 0) countdown = fit(text("schedule_refresh").getString(), textWidth);
                    else {
                        String remaining = hours > 0
                                ? text("hours_short", hours, seconds % 3600L / 60L).getString()
                                : text("minutes_short", seconds / 60L, seconds % 60L).getString();
                        countdown = fit(remaining, textWidth);
                    }
                }
                context.drawString(font, countdown, x + 31, top + 11, accent, false);
            }
            if (inspectable) {
                context.fill(right - 17, center - 8, right - 3, center + 8, palette.track());
                context.drawString(font, "+", right - 13, center - 4, accent, false);
                if (mouseX >= right - 19 && mouseX < right && mouseY >= y && mouseY < y + h) {
                    context.renderTooltip(font, Component.literal("Ver informações"), mouseX, mouseY);
                }
            } else if (primary && !choice) {
                context.drawString(font, "›", right - 12, center - 4, accent, false);
            }
        }
    }
}
