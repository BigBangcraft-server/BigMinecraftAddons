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
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_1304;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

/** Disposable test fixture. Observe the real mod without modifying rights, state or movement. */
public final class LabServer implements ModInitializer {
    private static final Path COMMAND = Path.of("test-action");
    private SessionId session;
    private int tick;

    public void onInitialize() {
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

    private void apply(MinecraftServer server,class_3222 p,String command) {
        UUID id=p.method_5667();
        switch(command) {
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
