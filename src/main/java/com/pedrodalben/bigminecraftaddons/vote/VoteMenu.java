package com.pedrodalben.bigminecraftaddons.vote;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

final class VoteMenu extends ChestMenu {
    private static final int SUMMARY = 4;
    private static final int SITE_START = 10;
    private static final int CLAIM = 22;
    private final ServerPlayer owner;
    private final Votes votes;
    private final List<VoteConfig.Site> sites;

    VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, Votes.View view) {
        this(id, inventory, owner, votes, view.sites().stream().map(Votes.SiteView::site).toList());
        render(view);
    }

    VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, Votes.MenuView view) {
        this(id, inventory, owner, votes, List.of());
        getContainer().setItem(SUMMARY, icon(Items.NETHER_STAR, "Seus votos confirmados", ChatFormatting.GOLD,
                List.of("Total: " + view.total(), "Consulta • votação indisponível")));
        for (int i = 0; i < view.sites().size(); i++) {
            var site = view.sites().get(i);
            getContainer().setItem(SITE_START + i, icon(Items.GRAY_DYE, site.name(), ChatFormatting.GRAY,
                    List.of("Confirmados: " + site.count(), "Provedor indisponível")));
        }
        getContainer().setItem(CLAIM, icon(Items.BARRIER, "Resgate indisponível", ChatFormatting.GRAY,
                List.of("Prêmios pendentes: " + view.pending())));
    }

    private VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, List<VoteConfig.Site> sites) {
        super(MenuType.GENERIC_9x3, id, inventory, new SimpleContainer(27), 3);
        this.owner = owner;
        this.votes = votes;
        this.sites = sites;
        var border = icon(Items.BLUE_STAINED_GLASS_PANE, " ", ChatFormatting.BLUE, List.of());
        for (int slot : new int[]{0, 1, 2, 3, 5, 6, 7, 8, 9, 17, 18, 19, 20, 24, 25, 26}) {
            getContainer().setItem(slot, border.copy());
        }
        getContainer().setItem(26, icon(Items.BARRIER, "Fechar", ChatFormatting.RED, List.of()));
    }

    void render(Votes.View view) {
        getContainer().setItem(SUMMARY, icon(Items.NETHER_STAR, "Seus votos confirmados", ChatFormatting.GOLD,
                List.of("Total: " + view.total(), "Sites disponíveis agora: " + view.available())));
        for (int i = 0; i < view.sites().size(); i++) {
            var state = view.sites().get(i);
            getContainer().setItem(SITE_START + i, icon(state.ready() ? Items.EMERALD : Items.CLOCK,
                    state.site().name(), state.ready() ? ChatFormatting.GREEN : ChatFormatting.AQUA,
                    List.of("Confirmados: " + state.count(), state.remaining(), "Clique para receber o link no chat")));
        }
        var pending = view.pending();
        List<String> detail = pending.isEmpty() ? List.of("Vote em um site para receber um prêmio.")
                : java.util.stream.Stream.concat(
                        pending.stream().limit(4).map(entry -> entry.prize().count + " × " + entry.prize().label),
                        java.util.stream.Stream.of(pending.size() > 4 ? "Clique para retirar um dos prêmios." : "Clique para resgatar.")
                ).toList();
        getContainer().setItem(CLAIM, icon(Items.CHEST, "Prêmios pendentes: " + pending.size(), ChatFormatting.GOLD, detail));
    }

    static ItemStack icon(Item item, String label, ChatFormatting color, List<String> details) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(label).withStyle(style -> style.withColor(color).withItalic(false)));
        stack.set(DataComponents.LORE, new ItemLore(details.stream().<Component>map(line ->
                Component.literal(line).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))).toList()));
        return stack;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (player != owner || owner.containerMenu != this || button != 0 || type != ClickType.PICKUP) return;
        if (slot == 26) {
            owner.closeContainer();
            return;
        }
        if (sites.isEmpty()) return;
        if (slot == CLAIM) votes.claim(owner);
        if (slot >= SITE_START && slot < SITE_START + sites.size()) {
            votes.sendLink(owner, sites.get(slot - SITE_START));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
