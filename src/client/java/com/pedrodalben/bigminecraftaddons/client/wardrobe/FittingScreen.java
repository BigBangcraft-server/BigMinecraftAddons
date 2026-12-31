package com.pedrodalben.bigminecraftaddons.client.wardrobe;

import com.pedrodalben.bigminecraftaddons.client.effects.EffectPreview;
import com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics;
import com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas;
import com.pedrodalben.bigminecraftaddons.effects.Effect;
import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import java.util.ArrayList;
import java.util.List;
import com.pedrodalben.bigminecraftaddons.client.wings.MochilaWingVisibility;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A read-only catalog. Navigation and preview never send commands. */
public final class FittingScreen extends Screen {
    // Local cursor only. The next server frame still owns all receipt and selection bits.
    private static String requested;
    private static long expires;
    private boolean fromShop;

    public static void focusNext(String id) {
        requested = id;
        expires = net.minecraft.Util.getMillis() + 5000;
    }

    static void clearShopFocus() { requested = null; }

    private record Card(FittingFrame.Item item, String name, ResourceLocation image, Effect effect) {}
    private final List<List<Card>> groups = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private static final String[] LABELS = {"Chapéus", "Mochilas", "Efeitos"};
    private int tab, index, ticks;

    private final boolean multiplayer;

    FittingScreen(FittingFrame frame, boolean multiplayer) {
        super(Component.literal("Provador pessoal"));
        this.multiplayer = multiplayer;
        update(frame);
        String focus = requested;
        clearShopFocus();
        if (focus != null && net.minecraft.Util.getMillis() < expires) {
            for (int t = 0; t < groups.size(); t++) {
                var cards = groups.get(t);
                for (int i = 0; i < cards.size(); i++) {
                    if (cards.get(i).item().id().equals(focus)) {
                        tab = t;
                        index = i;
                        fromShop = true;
                        return;
                    }
                }
            }
        }
    }

    void update(FittingFrame frame) {
        groups.forEach(List::clear);
        for (var item : frame.items()) {
            HeadCosmetics.items().stream().filter(h -> h.id().equals(item.id())).findFirst()
                .ifPresent(h -> groups.get(0).add(new Card(item, h.name(), h.preview(), null)));
            Mochilas.catalog().stream().filter(m -> m.id().equals(item.id())).findFirst()
                .ifPresent(m -> groups.get(1).add(new Card(item, m.name(), m.icon(), null)));
            Effect e = Effect.lookup(item.id());
            if (e != null) groups.get(2).add(new Card(item, e.title, null, e));
        }
        if (groups.get(tab).isEmpty()) {
            for (int i = 0; i < groups.size(); i++) if (!groups.get(i).isEmpty()) { tab = i; break; }
        }
        if (index >= groups.get(tab).size()) index = 0;
        if (minecraft != null) rebuildWidgets();
    }

    private Button button(int x, int y, int w, String label, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
            .bounds(x, y, w, 20).build());
    }

    @Override protected void init() {
        int x = width / 2, y = height / 2;
        for (int i = 0; i < groups.size(); i++) {
            int t = i;
            button(x - 120 + i * 81, y - 91, 78, LABELS[i], () -> {
                tab = t;
                index = 0;
                rebuildWidgets();
            }).active = !groups.get(i).isEmpty() && i != tab;
        }
        var cards = groups.get(tab);
        if (!cards.isEmpty()) {
            var item = cards.get(index).item();
            button(x - 109, y - 28, 24, "<", () -> move(-1));
            button(x + 85, y - 28, 24, ">", () -> move(1));
            button(x - 103, y + 69, 128, item.owned() ? item.worn() ? "Remover" : "Equipar" : "Prévia grátis",
                () -> {
                    if (item.owned() && minecraft.getConnection() != null)
                        minecraft.getConnection().sendCommand("bmcprovador " + item.id());
                }).active = item.owned();
        }
        button(x + 30, y + 69, 73, fromShop ? "‹ Loja" : "Fechar", () -> {
            onClose();
            if (fromShop && minecraft.getConnection() != null) minecraft.getConnection().sendCommand("gemas");
        });
    }

    private void move(int step) {
        index = Math.floorMod(index + step, groups.get(tab).size());
        rebuildWidgets();
    }

    @Override public void tick() { ticks++; }
    @Override public boolean isPauseScreen() { return false; }

    private String hiddenReason(Card card) {
        var player = minecraft.player;
        if (!card.item().worn() || player == null) return null;
        if (tab == 0 && !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return "Oculto pelo capacete";
        if (tab == 1) {
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return "Oculta pelo élitro";
            if (MochilaWingVisibility.occupied(player)) return "Oculta pelas asas";
        }
        return null;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        int x = width / 2, y = height / 2;
        super.render(g, mx, my, delta);
        g.fill(x - 124, y - 67, x + 124, y + 65, 0xee102239);
        g.drawCenteredString(font, multiplayer ? "Coleção • Prévia privada" : "Provador pessoal • Nesta sessão", x, y - 106, 0x87f5da);
        var cards = groups.get(tab);
        if (cards.isEmpty()) {
            g.drawCenteredString(font, "Recursos indisponíveis", x, y, 0xffffff);
            return;
        }
        Card card = cards.get(index);
        if (card.effect() != null)
            EffectPreview.draw(g, card.effect(), x - 48, y - 55, minecraft.options.particles().get() == net.minecraft.client.ParticleStatus.MINIMAL ? 10 : ticks);
        else g.blit(card.image(), x - 36, y - 60, 0, 0, 72, 72, 72, 72);
        g.drawCenteredString(font, card.name(), x, y + 18, 0xffdf89);
        String status = card.item().worn() ? "Equipado" : card.item().owned() ? "Adquirido" : "Apenas prévia";
        g.drawCenteredString(font, status + "  •  " + (index + 1) + " / " + cards.size(), x, y + 34, 0xffffff);
        String detail = card.effect() == null ? (multiplayer && card.item().worn() ? "Visual compartilhado" : "Visual privado") : switch (card.effect().slot) {
            case AURA -> "Aura";
            case ARRIVAL -> "Chegada";
            case TRAIL -> "Rastro";
            case CAPTURE -> "Captura";
        };
        String hidden = hiddenReason(card);
        g.drawCenteredString(font, hidden == null ? detail + " • Provar é grátis" : hidden,
            x, y + 49, hidden == null ? 0x98ccdf : 0xffdc85);
    }
}
