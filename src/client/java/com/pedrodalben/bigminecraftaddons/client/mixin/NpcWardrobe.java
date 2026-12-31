package com.pedrodalben.bigminecraftaddons.client.mixin;

import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.pedrodalben.bigminecraftaddons.client.wardrobe.NpcWardrobe;

/** Lookup is restricted to the 88 synthetic UUIDs emitted by Essentials, never profile names. */
@Mixin(AbstractClientPlayer.class)
abstract class PortoWardrobe {
    @Inject(method="getSkin", at=@At("HEAD"), cancellable=true)
    private void bigminecraftaddons$virtualSkin(CallbackInfoReturnable<PlayerSkin> result) {
        var player = (AbstractClientPlayer)(Object)this;
        PlayerSkin skin = NpcWardrobe.GUIDES.get(player.getUUID());
        if (skin != null && player != Minecraft.getInstance().player && NpcWardrobe.has(skin.texture())) {
            result.setReturnValue(skin);
        }
    }
}

/** Client-only appearance selection. Do not change synced entity state or a player texture. */
@Mixin(NPCEntity.class)
abstract class NarrativeWardrobe {
    @Inject(method="getResourceIdentifier", at=@At("RETURN"), cancellable=true, remap=false)
    private void bigminecraftaddons$actor(CallbackInfoReturnable<ResourceLocation> result) {
        NPCEntity npc = (NPCEntity)(Object)this;
        if (!npc.level().isClientSide()) return;
        var key = NpcWardrobe.actor(npc, result.getReturnValue());
        if (key != null && NpcWardrobe.has(NpcWardrobe.id("bedrock/npcs/variations/"+key+".json"))) {
            result.setReturnValue(NpcWardrobe.id(key));
        }
    }
}

@Mixin(EntityRenderer.class)
abstract class DefenderLabel {
    @ModifyVariable(method="renderNameTag", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private Component bigminecraftaddons$defender(Component original, Entity entity, Component name,
            PoseStack pose, MultiBufferSource buffers, int light, float tick) {
        boolean tower = entity.getClass().getName().equals("battle.tower.entity.BattleTowerTrainerEntity");
        if (!tower && (!(entity instanceof NPCEntity npc) || !NpcWardrobe.defender(npc))) return original;
        var icon = NpcWardrobe.has(NpcWardrobe.id("font/insignia.json"))
                ? Component.literal("\ue001").withStyle(s -> s.withFont(NpcWardrobe.id("insignia")))
                : Component.literal("◆").withColor(0xE2AA50);
        return Component.empty().append(icon).append(Component.literal(" NPC • ").withColor(0xE2AA50)).append(original);
    }
}

/** Tower reads packaged defaults via ClassLoader, bypassing normal resource-pack priority. */
@org.spongepowered.asm.mixin.Pseudo
@Mixin(targets="battle.tower.client.CustomSkinLoader", remap=false)
abstract class TowerWardrobe {
    @Inject(method="loadCustomSkin",at=@At("HEAD"),cancellable=true,remap=false)
    private static void bigminecraftaddons$tower(String key, CallbackInfoReturnable<ResourceLocation> result) {
        if (key==null || !key.matches("default/trainer_[1-9]")) return;
        ResourceLocation skin=ResourceLocation.fromNamespaceAndPath("cobblemon_battle_tower",
                "textures/entity/trainer/"+key.substring(8)+".png");
        if (NpcWardrobe.has(ResourceLocation.fromNamespaceAndPath("bigminecraftaddons","font/insignia.json"))
                && NpcWardrobe.has(skin)) result.setReturnValue(skin);
    }
}
