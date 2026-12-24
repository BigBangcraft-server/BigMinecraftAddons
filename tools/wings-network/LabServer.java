package wingtest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import com.bigbangcraft.regions.BigBangRegions;
import com.bigbangcraft.regions.domain.*;
import com.pedrodalben.bigbangeventos.BigBangEventos;
import com.pedrodalben.bigbangeventos.definition.*;
import br.com.bigbangcraft.instances.api.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_1304;
import net.minecraft.class_3222;
import net.minecraft.class_2828;
import net.minecraft.server.MinecraftServer;

/** Disposable test fixture. Observation and negative server tests. No permission grants or live connections. */
public final class LabServer implements ModInitializer {
    private static final Path COMMAND = Path.of("test-action");
    private SessionId session;
    private int tick;

    public void onInitialize() {
        // Peaceful regeneration can erase a hit between the four-tick state samples.
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof class_3222 victim && source.method_5529() instanceof class_3222 attacker)
                System.out.println("WING_PVP " + attacker.method_7334().getName() + " -> "
                    + victim.method_7334().getName() + " applied=" + (taken > 0 && !blocked));
        });
        ServerTickEvents.END_SERVER_TICK.register(mc -> {
            if (++tick % 4 != 0) return;
            try {
                // The server replaces the player entity on respawn. Never retain the old object.
                var players = new TreeMap<String,class_3222>();
                for (var p : mc.method_3760().method_14571()) players.put(p.method_7334().getName(), p);
                if (Files.exists(COMMAND)) {
                    var command = Files.readString(COMMAND).trim();
                    Files.delete(COMMAND);
                    apply(mc,players.get("AsaSol"),command);
                    System.out.println("WING_ACTION " + command);
                }
                var sessions = (Map<?,?>) read(Class.forName("com.pedrodalben.bigminecraftaddons.wings.WingServer"),null,"ONLINE");
                for (var entry:players.entrySet()) {
                    var p = entry.getValue();
                    Object s = sessions.get(p.method_5667());
                    if (s==null) continue;
                    var chest = p.method_6118(class_1304.field_6174);
                    System.out.printf(Locale.ROOT,"WING_STATE %s skin=%s authorized=%s flying=%s xyz=%.1f,%.1f,%.1f health=%.1f chest=%s damage=%d hand=%s%n",
                        entry.getKey(), read(s.getClass(),s,"selected"), read(s.getClass(),s,"flight"),
                        p.method_6128(), p.method_23317(),p.method_23318(),p.method_23321(),p.method_6032(),chest,chest.method_7919(),p.method_6047());
                }
            } catch (Exception | LinkageError error) {
                System.err.println("WING_ERROR " + error);
                error.printStackTrace();
            }
        });
    }

    private Object read(Class<?> type, Object object, String key) throws Exception {
        var f=type.getDeclaredField(key);
        f.setAccessible(true);
        return f.get(object);
    }

    private void apply(MinecraftServer server,class_3222 p,String command) throws Exception {
        UUID id=p.method_5667();
        if (command.startsWith("gate_")) {
            new ActivityChecks(p).test(server,command.substring(5));
            return;
        }
        switch(command) {
            case "mark", "unmark", "inspect" -> {
                String tag = "bma_no_wing_flight";
                if (command.equals("mark")) p.method_5780(tag);
                if (command.equals("unmark")) p.method_5738(tag);
                System.out.println("WING_MARK " + p.method_5752().contains(tag));
            }
            case "forbidden" -> {
                // Run the ordinary vanilla request on the server thread during a restricted fall.
                boolean falling = !p.method_24828() && !p.method_6128();
                boolean started = p.method_23668();
                System.out.println("WING_FORBIDDEN falling=" + falling + " started=" + started
                    + " flying=" + p.method_6128());
            }
            case "invalid_ground", "invalid_glide" -> {
                // Fixed local regression fixture. No client mod or network sender.
                double x = p.method_23317();
                boolean flying = p.method_6128();
                p.field_13987.method_12063(new class_2828.class_2829(
                    x + 256.0, p.method_23318(), p.method_23321(), p.method_24828()));
                System.out.println("WING_INVALID " + command + " flying=" + flying
                    + " rejected=" + (Math.abs(p.method_23317() - x) < 0.01));
            }
            case "journey_profile" -> {
                // Synthetic licensed survivor, created before registration in a disposable world.
                // No edits to arena membership, Gyms restrictions, wallet, wing choice or receipt.
                var missions=Class.forName("com.pedrodalben.bigminecraftaddons.mission.Missions");
                var type=Class.forName("com.pedrodalben.bigminecraftaddons.mission.MissionState");
                var progress=Class.forName(type.getName()+"$Progress").getDeclaredConstructor(int.class,boolean.class);
                progress.setAccessible(true);
                var constructor=type.getDeclaredConstructor(Map.class,Optional.class);
                constructor.setAccessible(true);
                var profile=constructor.newInstance(Map.of("licenca_porto",progress.newInstance(1,true)),Optional.empty());
                var target=Class.forName("net.fabricmc.fabric.api.attachment.v1.AttachmentTarget");
                var attachment=Class.forName("net.fabricmc.fabric.api.attachment.v1.AttachmentType");
                target.getMethod("setAttached",attachment,Object.class).invoke(p,read(missions,null,"PROGRESS"),profile);
                System.out.println("WING_PROFILE "+missions.getMethod("journeyProgress",class_3222.class).invoke(null,p));
            }
            case "arena_status" -> {
                var arena=Class.forName("com.pedrodalben.bigbangeventos.fabric.arena.EventArena");
                var permitted=arena.getMethod("allowsCommand",class_3222.class,String.class);
                System.out.println("WING_ARENA active="+arena.getMethod("inRun",net.minecraft.class_1657.class).invoke(null,p)
                    +" shop="+permitted.invoke(null,p,"gemas asas")+" exit="+permitted.invoke(null,p,"bingo sair")
                    +" menu="+(p.field_7512!=p.field_7498)+" world="+p.method_37908().method_27983().method_29177());
            }
            case "region" -> {
                var area=new RegionBounds("minecraft:overworld",-32,-64,-32,32,300,150);
                var region=new Region("wingtest","Wing Test",RegionType.ADMIN_REGION,area,99,null,id,1,1,"ACTIVE");
                region.setFlag("visitor-flight","ALLOW");
                region.setFlag("allow-elytra","DENY");
                BigBangRegions.getRegionCache().add(region);
            }
            case "unregion" -> BigBangRegions.getRegionCache().remove("wingtest");
            case "instance" -> {
                var owner=BigBangInstances.service(server).forMod("wingtest");
                session=owner.openSession(new SessionSettings(class_1937.field_25179,
                    new class_238(-64,-64,-64,64,300,160),SessionSettings.PublicEntities.HIDDEN));
                owner.join(session,p);
            }
            case "uninstance" -> BigBangInstances.service(server).forMod("wingtest").closeSession(session);
            case "event" -> {
                var api=BigBangEventos.api();
                var def=new EventDefinition("wingtest","generic","local");
                def.enabled(true);
                def.playerLimits(1,5);
                for(var place: List.of(LocationName.ENTRANCE,LocationName.LOBBY,LocationName.EXIT))
                    def.location(place,new EventLocation("local","minecraft:overworld",.5,130,.5,0,0));
                api.saveEvent(def);
                System.out.println("EVENT_OPEN "+api.openRegistration("wingtest"));
                System.out.println("EVENT_JOIN "+api.joinEvent(id,"wingtest"));
                if(api.getSessionByPlayer(id).isEmpty()) throw new IllegalStateException("registration");
            }
            case "unevent" -> {
                var api=BigBangEventos.api();
                api.leaveEvent(id);
                api.cancelEvent("wingtest","done");
                if(api.getSessionByPlayer(id).isPresent()) throw new IllegalStateException("leave");
            }
            default -> throw new IllegalArgumentException(command);
        }
    }
}
