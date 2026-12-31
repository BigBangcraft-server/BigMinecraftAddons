package com.pedrodalben.bigminecraftaddons.client.wardrobe;

import com.cobblemon.mod.common.entity.npc.NPCEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class NpcWardrobe {
    private NpcWardrobe() {}
    public static final Map<UUID,PlayerSkin> GUIDES = guides();
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("bigminecraftaddons",path);
    }
    public static boolean has(ResourceLocation key) {
        var mc = Minecraft.getInstance();
        return mc != null && mc.getResourceManager().getResource(key).isPresent();
    }
    private static Map<UUID,PlayerSkin> guides() {
        Map<UUID,PlayerSkin> out = new HashMap<>();
        List<String> names = new ArrayList<>(List.of("spawn","e04b","e04c","e06b"));
        for (char c : "pfrgvcse".toCharArray()) {
            for (int i=1; i<=(c=='f'?3:9); i++) {
                if (c!='v'||i!=8) names.add(c+"0"+i);
            }
        }
        for (int i=1; i<=6; i++) {
            names.add("v0"+i+"_"+i);
            names.add("v07_"+i);
            names.add("v09_"+i);
        }
        names.replaceAll(k->"bmc_ruinas_"+k);
        names.add("pescador_porto");
        for (String name : names) {
            UUID profile=UUID.nameUUIDFromBytes(("bigbang-npc:"+name).getBytes(StandardCharsets.UTF_8));
            out.put(profile,new PlayerSkin(id("textures/guias/"+name+".png"),null,null,null,PlayerSkin.Model.WIDE,false));
        }
        return Map.copyOf(out);
    }
    public static boolean defender(NPCEntity npc) {
        if (npc.getCustomName()==null) return false;
        String title=npc.getCustomName().getString();
        if (title.startsWith("Líder do ginásio: ") && npc.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD) && npc.distanceToSqr(1951.5,73,-2479.5)<4) return true;
        return title.startsWith("Treinador ") && npc.getNpc()!=null &&
                ResourceLocation.parse("mirrortrainers:mirror_clone").equals(npc.getNpc().id);
    }
    public static String actor(NPCEntity npc, ResourceLocation base) {
        if (base==null) return null;
        if (base.toString().equals("legendarymonuments:lm_dojo_student") && npc.getNpc()!=null) {
            var id=npc.getNpc().id;
            if (id!=null && id.getPath().matches("lm_(water|darkness)_(kouhai|senpai|shihandai)_npc")) return id.getPath();
        }
        if (npc.getCustomName()==null) return null;
        var name=npc.getCustomName().getString();
        if (name.equals("Líder do ginásio: Guardião") && defender(npc) && npc.getVariationAspects().stream().noneMatch(a->a.startsWith("model-"))) return "guardiao_coroa";
        if (npc.getNpc()!=null && ResourceLocation.parse("cobblemon:sacchi").equals(npc.getNpc().id)
                && (name.equals("Nácar") || name.equals("Vigia encoberto"))) return "nacar";
        return null;
    }
}
