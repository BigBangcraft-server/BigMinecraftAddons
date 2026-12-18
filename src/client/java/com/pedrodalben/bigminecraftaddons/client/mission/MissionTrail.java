package com.pedrodalben.bigminecraftaddons.client.mission;

import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Entry;
import com.pedrodalben.bigminecraftaddons.mission.PortoTrailMap;
import com.pedrodalben.bigminecraftaddons.mission.PortoTrailMap.Destination;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.BuiltInRegistries;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** Authoritative destination markers, with local particles for legacy servers. */
public final class MissionTrail {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1,.68f,.04f),1.65f);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(.06f,.56f,1),1.65f);
    private static List<BlockPos> path = List.of();
    private static Destination active;
    private static int pulse;
    private static BlockPos last;
    private static boolean loaded;
    private static PortoTrailMap map;

    public record Focus(String id, String title, BlockPos pos) {}
    private static Focus focus;
    public static Focus focus() { return focus; }
    static void reset() { focus=null; select(null); }
    public static boolean highlight(Entity e) {
        if (focus==null || !focus.pos().closerToCenterThan(e.position(),2.25)) return false;
        String id=focus.id();
        if (id.equals("farol_mestre")) return e instanceof net.minecraft.world.entity.decoration.ArmorStand
                && e.getName().getString().contains("Mestre das Expedições");
        String profile=switch(id) {
            case "visita_inicial" -> "Guia_SPAWN";
            case "licenca_porto" -> "Guia_P02";
            case "porto_dungeon" -> "Guia_F03";
            case "porto_p01","porto_p02","porto_p03","porto_p04","porto_p05","porto_p06",
                 "porto_p07","porto_p08","porto_p09" -> "Guia_" + id.substring(6).toUpperCase(Locale.ROOT);
            case "safari", "porto_safari" -> "Guia_S01";
            case "mercado" -> "Guia_P09";
            case "cambio" -> "Guia_P04";
            default -> id.startsWith("descoberta_") ? "Guia_" + id.substring(11).toUpperCase(Locale.ROOT) : "";
        };
        if (!profile.isEmpty()) return e instanceof net.minecraft.world.entity.player.Player p
                && profile.equalsIgnoreCase(p.getGameProfile().getName());
        return !id.equals("primeira_captura") && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("rctmod:trainer");
    }

    public static String claim(Entry e) {
        if (!e.daily() && (com.pedrodalben.bigminecraftaddons.mission.PortoJourney.victory(e.id())
                || com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(e.id()))) return "Celular → Prêmios";
        String tab = e.daily() ? "Hoje" : switch(e.group()) {
            case "extras" -> "Desafios";
            case "pokemon" -> "Pokémon";
            case "intro","league" -> "Prêmios";
            default -> "Jornada";
        };
        return "Celular → " + tab + " → Resgatar";
    }

    private static PortoTrailMap load() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons/porto.tsv");
        if (Files.isRegularFile(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                var external = PortoTrailMap.read(reader);
                if (external.destination("porto_p01") != null && external.destination("rota_54") != null
                        && external.destination("descoberta_s08") != null) return external;
            } catch (IOException error) {
                org.slf4j.LoggerFactory.getLogger("MissionTrail").warn("Mapa externo inválido, usando o mapa do mod", error);
            }
        }
        try (var stream = MissionTrail.class.getResourceAsStream("/assets/bigminecraftaddons/porto.tsv")) {
            if (stream == null) throw new IOException("porto.tsv ausente");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                return PortoTrailMap.read(reader);
            }
        } catch (IOException error) {
            org.slf4j.LoggerFactory.getLogger("MissionTrail").warn("Mapa da jornada inválido", error);
            return null;
        }
    }

    private static void select(Destination target) {
        active = target;
        pulse = 0;
        last = null;
        path = List.of();
    }

    static void tick(Minecraft mc,Entry selected) {
        var player=mc.player;
        var level=mc.level;
        if (player==null || level==null || level.dimension()!=Level.OVERWORLD || mc.isSingleplayer()
                || selected==null || !CampaignGuide.pending(selected)) { reset(); return; }

        if (MissionClient.serverTrail()) {
            var destination = MissionClient.trailFocus();
            focus = destination != null && selected.id().equals(destination.id()) && destination.pos().isPresent()
                    ? new Focus(selected.id(), selected.title(), destination.pos().get()) : null;
            return;
        }
        if (!loaded) {
            loaded = true;
            map = load();
        }
        var target = map == null ? null : map.destination(selected.id());
        if (selected.id().equals("porto_dungeon") && target!=null && com.pedrodalben.bigminecraftaddons.client.screen.TutorialClient.pending("dungeon")) {
            target = new Destination(target.entrance(), new BlockPos(2045,68,-2273));
        }
        if (target==null) { reset(); return; }
        if (!target.equals(active) || focus==null || !selected.id().equals(focus.id())) {
            select(target);
            focus=new Focus(selected.id(),selected.title(),target.finish());
        }
        if (active==null || player.tickCount%6!=0) return;
        var dust=selected.group().equals("intro") ? BLUE : GOLD;
        var start=player.blockPosition();
        if (start.getX()<1800 || start.getX()>2750 || start.getZ() < -2850 || start.getZ()>-2000) return;
        if (!start.equals(last) || player.tickCount%60==0) {
            last=start;path=map.route(level,start,active);
        }
        int i=0;
        int lead=1+pulse++%Math.clamp(path.size(),1,14);
        for (var p:path) {
            if (++i > 14) break;
            double height = map.particleHeight(level, p);
            if (height < 0) break;
            level.addParticle(dust,true,p.getX()+.5,p.getY()+height+.16,p.getZ()+.5,0,.01,0);
            if (i==lead) level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,true,
                    p.getX()+.5,p.getY()+height+.23,p.getZ()+.5,0,.015,0);
        }
        var end=active.finish();
        if (start.distSqr(end)<64) for(int j=0;j<10;j++) {
            double a=j*Math.PI/5+player.tickCount*.03;
            level.addParticle(dust,true,end.getX()+.5+Math.sin(a),end.getY()+.25,end.getZ()+.5+Math.cos(a),0,.02,0);
        }
    }
}
