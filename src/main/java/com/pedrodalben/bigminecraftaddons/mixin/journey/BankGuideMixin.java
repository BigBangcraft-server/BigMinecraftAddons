package com.pedrodalben.bigminecraftaddons.mixin.journey;
import com.pedrodalben.bigminecraftaddons.tutorial.Tutorials;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="com.pedrodalben.bigbangessentials.fabric.bank.FabricBank",remap=false)
abstract class BankGuideMixin {
    @Inject(method="open",at=@At("HEAD"),cancellable=true,require=0)
    private void bma$guide(ServerPlayer p,CallbackInfo ci){ if(!Tutorials.require(p,"banco"))ci.cancel(); }
    @Inject(method="quote",at=@At("HEAD"),cancellable=true,require=0)
    private void bma$quote(ServerPlayer p,long amount,CallbackInfo ci){ if(!Tutorials.require(p,"banco"))ci.cancel(); }
}
