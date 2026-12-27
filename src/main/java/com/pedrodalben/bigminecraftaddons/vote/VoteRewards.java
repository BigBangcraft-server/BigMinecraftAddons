package com.pedrodalben.bigminecraftaddons.vote;

import com.mojang.serialization.Codec;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import java.io.IOException;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

final class VoteRewards {
    private static final AttachmentType<String> RECEIPT = AttachmentRegistry.create(
            BigMinecraftAddons.id("vote_receipt"), builder -> builder.persistent(Codec.STRING).copyOnDeath());

    static void register() {
        // Initialize the attachment before any player data is loaded.
    }

    static boolean pending(ServerPlayer player, VoteLedger.Entry entry) {
        return !entry.settled() && !entry.receipt().toString().equals(player.getAttached(RECEIPT));
    }

    static List<VoteLedger.Entry> pending(ServerPlayer player, VoteLedger.Account account) {
        return account.entries().stream().filter(entry -> pending(player, entry)).toList();
    }

    static void reconcile(ServerPlayer player, VoteLedger ledger, VoteLedger.Account account) throws IOException {
        String receipt = player.getAttached(RECEIPT);
        if (receipt == null) return;
        for (var entry : account.entries()) {
            if (!entry.settled() && entry.receipt().toString().equals(receipt)) {
                ledger.settle(player.getUUID(), entry.receipt());
                return;
            }
        }
    }

    static Item item(VoteConfig.Prize prize) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(prize.item));
    }

    static boolean eligible(VoteConfig.Prize prize, int maxRaidTier) {
        return prize.tier <= maxRaidTier && item(prize) != Items.AIR
                && (prize != VoteConfig.Prize.DUNGEON_TICKET || FabricLoader.getInstance().isModLoaded("bigbangdungeon"));
    }

    static boolean canClaim(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && Missions.permanentInventoryAvailable(player)
                && (player.containerMenu == player.inventoryMenu || player.containerMenu instanceof VoteMenu)
                && player.containerMenu.getCarried().isEmpty() && player.inventoryMenu.getCarried().isEmpty()
                && player.inventoryMenu.getCraftSlots().isEmpty();
    }

    static boolean deliver(ServerPlayer player, VoteLedger.Entry entry) throws IOException {
        var slots = player.getInventory().items;
        var before = slots.stream().map(ItemStack::copy).toList();
        String previous = player.getAttached(RECEIPT);
        var prize = entry.prize();
        if (!Missions.tryDeliverItem(player, new ItemStack(item(prize), prize.count))) return false;
        try {
            player.setAttached(RECEIPT, entry.receipt().toString());
            // Both the receipt and the inventory must reach the same playerdata image.
            var target = player.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
            CompoundTag data = player.saveWithoutId(new CompoundTag());
            VoteFiles.replace(target, temporary -> NbtIo.writeCompressed(data, temporary));
            return true;
        } catch (IOException | RuntimeException error) {
            for (int i = 0; i < slots.size(); i++) slots.set(i, before.get(i));
            player.getInventory().setChanged();
            player.setAttached(RECEIPT, previous);
            // Prevent using or retrying the item if the rename happened before a storage error.
            player.connection.disconnect(Component.literal("Falha ao salvar o prêmio. Entre novamente para conferir /vote."));
            throw new IOException("Falha ao salvar inventário e recibo de votação", error);
        }
    }

    private VoteRewards() {}
}
