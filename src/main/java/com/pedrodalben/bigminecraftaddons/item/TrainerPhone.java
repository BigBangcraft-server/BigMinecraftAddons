package com.pedrodalben.bigminecraftaddons.item;

import com.mojang.serialization.Codec;
import com.pedrodalben.bigminecraftaddons.BigMinecraftAddons;
import com.pedrodalben.bigminecraftaddons.mission.Missions;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class TrainerPhone extends Item {
    private static final int COOLDOWN_TICKS = 12;
    private static final AttachmentType<Boolean> STARTER_DELIVERED = AttachmentRegistry.create(
            BigMinecraftAddons.id("starter_phone_delivered"), builder -> builder.persistent(Codec.BOOL).copyOnDeath());
    private static final Set<UUID> PENDING_DELIVERY = new HashSet<>();
    public static final Item ITEM = Registry.register(
            BuiltInRegistries.ITEM, BigMinecraftAddons.id("celular"), new TrainerPhone(new Properties().stacksTo(1)));

    private TrainerPhone(Properties properties) {
        super(properties);
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(ITEM));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!deliverStarter(handler.player)) PENDING_DELIVERY.add(handler.player.getUUID());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                PENDING_DELIVERY.remove(handler.player.getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (PENDING_DELIVERY.isEmpty() || server.getTickCount() % 20 != 0) return;
            PENDING_DELIVERY.removeIf(id -> {
                var player = server.getPlayerList().getPlayer(id);
                return player == null || deliverStarter(player);
            });
        });
    }

    private static boolean deliverStarter(ServerPlayer player) {
        if (Boolean.TRUE.equals(player.getAttached(STARTER_DELIVERED))) return true;
        if (!player.isAlive() || !Missions.tryDeliverItem(player, new ItemStack(ITEM))) return false;
        player.setAttached(STARTER_DELIVERED, true);
        player.sendSystemMessage(Component.translatable("message.bigminecraftaddons.phone.received"));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isSpectator() || !player.isAlive() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer sender) {
            if (!ServerPlayNetworking.canSend(sender, Open.TYPE)) return InteractionResultHolder.fail(stack);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            ServerPlayNetworking.send(sender, new Open(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.bigminecraftaddons.celular.lore").withStyle(ChatFormatting.GRAY));
    }

    public record Open(boolean offHand) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(BigMinecraftAddons.id("open_phone"));
        private static final StreamCodec<ByteBuf, Open> CODEC = ByteBufCodecs.BOOL.map(Open::new, Open::offHand);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }
}
