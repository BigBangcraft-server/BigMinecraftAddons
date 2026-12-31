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
    private List<VoteConfig.MenuSite> publicSites = List.of();
    private boolean apiClaim;

    VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, Votes.View view) {
        this(id, inventory, owner, votes, view.sites().stream().map(Votes.SiteView::site).toList());
        this.publicSites = view.publicSites().stream().map(Votes.PublicSiteView::site).toList();
        render(view);
    }

    VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, Votes.MenuView view) {
        this(id, inventory, owner, votes, view, List.of(), false);
    }

    VoteMenu(int id, Inventory inventory, ServerPlayer owner, Votes votes, Votes.MenuView view,
             List<VoteConfig.MenuSite> publicSites, boolean apiClaim) {
        this(id, inventory, owner, votes, List.of());
        this.publicSites = publicSites;
        this.apiClaim = apiClaim;
        boolean links = publicSites.stream().anyMatch(site -> site.url() != null);
        getContainer().setItem(SUMMARY, icon(Items.NETHER_STAR, "Seus votos confirmados", ChatFormatting.GOLD,
                List.of("Total: " + view.total(), links ? "Links oficiais de votação" : "Consulta • votação indisponível")));
        for (int i = 0; i < view.sites().size(); i++) {
            var site = view.sites().get(i);
            boolean linked = i < publicSites.size() && publicSites.get(i).url() != null;
            getContainer().setItem(SITE_START + i, icon(linked ? Items.PAPER : Items.GRAY_DYE,
                    site.name(), linked ? ChatFormatting.AQUA : ChatFormatting.GRAY,
                    linked ? List.of("Confirmados: " + site.count(), publicSites.get(i).window(), "Clique para receber o link no chat",
                            apiClaim && publicSites.get(i).id().equals("minecraftmp")
                                    ? "Voto confirmado dá recompensa" : "Sem recompensa no servidor")
                            : List.of("Confirmados: " + site.count(), "Provedor indisponível")));
        }
        getContainer().setItem(CLAIM, icon(apiClaim ? Items.CHEST : Items.BARRIER,
                apiClaim ? "Resgatar voto Minecraft-MP" : "Resgate indisponível",
                apiClaim ? ChatFormatting.GOLD : ChatFormatting.GRAY,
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
                    List.of("Confirmados: " + state.count(), state.remaining(),
                            "Voto confirmado dá recompensa", "Clique para receber o link no chat")));
        }
        for (int i = 0; i < view.publicSites().size(); i++) {
            var link = view.publicSites().get(i);
            getContainer().setItem(SITE_START + sites.size() + i, icon(Items.PAPER,
                    link.site().name(), ChatFormatting.AQUA,
                    List.of("Confirmados: " + link.count(), link.site().window(),
                            link.rewarded() ? "Voto confirmado dá recompensa" : "Sem recompensa no servidor",
                            "Clique para receber o link no chat")));
        }
        var pending = view.pending();
        List<String> detail = pending.isEmpty() ? List.of("Resgate um voto confirmado pelo site.")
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
        if (sites.isEmpty()) {
            if (slot == CLAIM && apiClaim) votes.claim(owner);
            if (slot >= SITE_START && slot < SITE_START + publicSites.size())
                votes.sendConsultationLink(owner, publicSites.get(slot - SITE_START));
            return;
        }
        if (slot == CLAIM) votes.claim(owner);
        int row = slot - SITE_START;
        if (row >= 0 && row < sites.size()) {
            votes.sendLink(owner, sites.get(row));
        } else if (row >= sites.size() && row < sites.size() + publicSites.size()) {
            votes.sendConsultationLink(owner, publicSites.get(row - sites.size()));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
