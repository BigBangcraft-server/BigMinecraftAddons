package com.pedrodalben.bigminecraftaddons.mixin.journey;

import com.pedrodalben.bigminecraftaddons.mission.Missions;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Observe completed purchases only. Never change the market future or credit coins. */
@Pseudo
@Mixin(targets = "com.pedrodalben.bigbangessentials.pokemarket.service.PokeMarketPurchaseService", remap = false)
abstract class MarketMixin {
    @Inject(method = "buy", at = @At("RETURN"), require = 0)
    private void bigminecraftaddons$bought(ServerPlayer player, UUID listing,
                                            CallbackInfoReturnable<CompletableFuture<String>> result) {
        var server = player.getServer();
        UUID id = player.getUUID();
        if (server == null) return;
        result.getReturnValue().thenAccept(status -> {
            if ("success".equals(status)) server.execute(() -> {
                var online = server.getPlayerList().getPlayer(id);
                if (online != null) Missions.recordMilestone(online, "mercado");
            });
        });
    }
}
