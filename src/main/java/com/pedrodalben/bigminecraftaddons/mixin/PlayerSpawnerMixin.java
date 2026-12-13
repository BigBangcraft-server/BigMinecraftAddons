package com.pedrodalben.bigminecraftaddons.mixin;

import com.cobblemon.mod.common.api.spawning.detail.SpawnPool;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.pedrodalben.bigminecraftaddons.item.FieldTools;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerSpawner.class, remap = false)
abstract class PlayerSpawnerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void bigminecraftaddons$addIncenseInfluence(ServerPlayer player, SpawnPool pool, CallbackInfo callback) {
        ((PlayerSpawner) (Object) this).getInfluences().add(FieldTools.influence(player.getUUID()));
    }
}
