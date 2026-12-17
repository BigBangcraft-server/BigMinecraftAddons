package com.pedrodalben.bigminecraftaddons.client.mission;

import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Entry;
import java.nio.file.Files;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** Client-local guidance. No teleport, interaction or mission progress is sent. */
public final class MissionTrail {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1,.68f,.04f),1.65f);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(.06f,.56f,1),1.65f);
    private static final Direction[] SIDES = {Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST};
    private static final Map<Long,BlockPos> roads = new HashMap<>();
    private static final Map<String,Destination> goals = new HashMap<>();
    private static final Map<BlockPos,BlockPos> next = new HashMap<>();
    private static List<BlockPos> path = List.of();
    private static Destination active;
    private static int pulse;
    private static BlockPos last;
    private static boolean loaded;
    private record Destination(BlockPos entrance, BlockPos finish) {}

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
                || com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(e.id()))) return "B → Prêmios";
        String tab = e.daily() ? "Hoje" : switch(e.group()) {
            case "extras" -> "Desafios";
            case "pokemon" -> "Pokémon";
            case "intro","league" -> "Prêmios";
            default -> "Jornada";
        };
        return "B → " + tab + " → Resgatar";
    }

    private static long key(int x,int z) { return ((long)x << 32) | (z & 0xffffffffL); }
    private static void load() {
        loaded = true;
        var file = FabricLoader.getInstance().getConfigDir().resolve("bigminecraftaddons/porto.tsv");
        if (Files.isRegularFile(file)) {
            try (var reader=Files.newBufferedReader(file)) {
                readMap(reader);
                if (goals.containsKey("porto_p01") && goals.containsKey("rota_54") && goals.containsKey("descoberta_s08")) {
                    // Earlier exports predate the return visit to the same researcher.
                    if (goals.containsKey("porto_p02")) goals.putIfAbsent("licenca_porto",goals.get("porto_p02"));
                    return;
                }
            } catch (Exception ex) {
                org.slf4j.LoggerFactory.getLogger("MissionTrail").warn("Mapa externo inválido, usando o mapa do mod",ex);
            }
        }
        // Old exports have the arrival beacon in the wrong place and lack the NPC tour.
        roads.clear();
        goals.clear();
        try (var stream=MissionTrail.class.getResourceAsStream("/assets/bigminecraftaddons/porto.tsv")) {
            if (stream==null) throw new IOException("porto.tsv ausente");
            try (var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
                readMap(reader);
            }
        } catch (Exception ex) {
            goals.clear(); roads.clear();
            org.slf4j.LoggerFactory.getLogger("MissionTrail").warn("Mapa da jornada inválido",ex);
        }
    }
    private static void readMap(BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            String[] a = line.split(" ");
            if (a.length == 3) {
                var p = at(a,0);
                roads.put(key(p.getX(),p.getZ()),p);
            } else {
                var start = roads.get(key(Integer.parseInt(a[1]),Integer.parseInt(a[2])));
                goals.put(a[0],new Destination(Objects.requireNonNull(start),at(a,3)));
            }
        }
    }
    private static BlockPos at(String[] a,int i) {
        return new BlockPos(Integer.parseInt(a[i]),Integer.parseInt(a[i+1]),Integer.parseInt(a[i+2]));
    }
    // Reverse search once per pin. Only recorded street tiles connect distant buildings.
    private static void select(Destination target) {
        active = target; pulse = 0; last = null; path = List.of(); next.clear();
        if (target == null) return;
        var q = new ArrayDeque<BlockPos>();
        q.add(target.entrance); next.put(target.entrance,target.entrance);
        while (!q.isEmpty()) {
            var p = q.remove();
            for (var dir : SIDES) {
                var n = roads.get(key(p.getX()+dir.getStepX(),p.getZ()+dir.getStepZ()));
                if (n != null && Math.abs(n.getY()-p.getY())<=1 && next.putIfAbsent(n,p)==null) q.add(n);
            }
        }
    }
    private static boolean clear(ClientLevel level,BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level,p).isEmpty() && level.getFluidState(p).isEmpty();
    }
    // Resolve the short walk from an interior to the street or from the door to a trainer.
    private static List<BlockPos> walk(ClientLevel level, BlockPos start, BlockPos destination) {
        var parent = new HashMap<BlockPos,BlockPos>();
        var q = new ArrayDeque<BlockPos>();
        q.add(start); parent.put(start,start);
        while (!q.isEmpty() && parent.size()<2400) {
            var p = q.remove();
            if (destination == null ? next.containsKey(p) : p.distManhattan(destination)<=1) {
                var result = new LinkedList<BlockPos>();
                for (;!p.equals(start);p=parent.get(p)) result.addFirst(p);
                return result;
            }
            for (var dir : SIDES) {
                var n = p.relative(dir);
                if (parent.containsKey(n) || !level.hasChunkAt(n) || !clear(level,n.above())) continue;
                if (!clear(level,n)) {
                    if (!clear(level,p.above(2)) || !clear(level,n.above(2))) continue;
                    n=n.above();
                } else if (clear(level,n.below())) n=n.below();
                if (parent.containsKey(n) || !level.getFluidState(n).isEmpty()) continue;
                var below = n.below();
                var shape = level.getBlockState(below).getCollisionShape(level,below);
                if ((level.getBlockState(below).is(BlockTags.DIRT) && !roads.containsKey(key(n.getX(),n.getZ()))) || shape.isEmpty() || shape.max(Direction.Axis.Y)>1 || !level.getFluidState(below).isEmpty()) continue;
                parent.put(n,p);q.add(n);
            }
        }
        return null;
    }
    private static List<BlockPos> route(ClientLevel level,BlockPos start) {
        var road=roads.get(key(start.getX(),start.getZ()));
        if (road!=null && Math.abs(start.getY()-road.getY())<=1) start=road;
        if (start.distManhattan(active.finish)<=1) return List.of();
        // Buildings and arena interiors are in the surveyed graph as well. A local
        // search must never replace a valid route with a shortcut across a field.
        if (!next.containsKey(start) && start.distSqr(active.finish)<36) {
            var direct=walk(level,start,active.finish);
            if (direct!=null) return direct;
        }
        var result=next.containsKey(start) ? new ArrayList<BlockPos>() : walk(level,start,null);
        if (result==null) return List.of();
        var p=result.isEmpty()?start:result.getLast();
        while (result.size()<16 && !p.equals(active.entrance)) {
            p=next.get(p);result.add(p);
        }
        if (p.equals(active.entrance) && p.distManhattan(active.finish)>1 && result.size()<16) {
            var end=walk(level,p,active.finish);
            if (end!=null) result.addAll(end);
        }
        return result;
    }
    static boolean hasDestination(Entry entry) {
        if (entry.daily() || !CampaignGuide.pending(entry)) return false;
        if (!loaded) load();
        return goals.containsKey(entry.id());
    }

    static void tick(Minecraft mc,Entry selected) {
        var player=mc.player;
        var level=mc.level;
        if (player==null || level==null || level.dimension()!=Level.OVERWORLD || mc.isSingleplayer()
                || selected==null || !CampaignGuide.pending(selected)) { if (active!=null) reset(); return; }

        if (!loaded) load();
        var target=goals.get(selected.id());
        if (selected.id().equals("porto_dungeon") && target!=null && com.pedrodalben.bigminecraftaddons.client.screen.TutorialClient.pending("dungeon")) {
            Destination original=target;
            target=goals.computeIfAbsent("faroleiro_tutorial",key->new Destination(original.entrance,new BlockPos(2056,80,-2318)));
        }
        if (target==null) { if (active!=null) reset(); return; }
        if (target!=active || focus==null || !selected.id().equals(focus.id())) {
            select(target);
            focus=new Focus(selected.id(),selected.title(),target.finish);
        }
        if (active==null || player.tickCount%6!=0) return;
        var dust=selected.group().equals("intro") ? BLUE : GOLD;
        var start=player.blockPosition();
        if (start.getX()<1800 || start.getX()>2750 || start.getZ() < -2850 || start.getZ()>-2000) return;
        if (!start.equals(last) || player.tickCount%60==0) {
            last=start;path=route(level,start);
        }
        int i=0;
        int lead=1+pulse++%Math.clamp(path.size(),1,14);
        for (var p:path) {
            if (++i>14 || !level.hasChunkAt(p)) break;
            var state=level.getBlockState(p);
            if (!state.isAir() && !state.is(BlockTags.STAIRS) && !state.is(BlockTags.SLABS)) break;
            var support=level.getBlockState(p.below());
            if (support.isAir() || (support.is(BlockTags.DIRT) && !roads.containsKey(key(p.getX(),p.getZ()))) || !clear(level,p.above())) break;
            var floor=state.getCollisionShape(level,p);
            double height=floor.isEmpty()?0:floor.max(Direction.Axis.Y);
            level.addParticle(dust,true,p.getX()+.5,p.getY()+height+.16,p.getZ()+.5,0,.01,0);
            if (i==lead) level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,true,
                    p.getX()+.5,p.getY()+height+.23,p.getZ()+.5,0,.015,0);
        }
        var end=active.finish;
        if (start.distSqr(end)<64) for(int j=0;j<10;j++) {
            double a=j*Math.PI/5+player.tickCount*.03;
            level.addParticle(dust,true,end.getX()+.5+Math.sin(a),end.getY()+.25,end.getZ()+.5+Math.cos(a),0,.02,0);
        }
    }
}
