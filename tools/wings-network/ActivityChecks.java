package wingtest;

import java.util.*;
import java.lang.reflect.*;
import net.minecraft.class_3222;
import net.minecraft.class_1657;
import net.minecraft.server.MinecraftServer;

/** One tick, isolated lab. Install temporary restrictive membership in real module collections,
 * sample the production decision, then restore before the module ticks. Never alter Addons rights. */
final class ActivityChecks {
    private final class_3222 player;
    private final UUID id;
    private final Method status;
    private final Object session;

    ActivityChecks(class_3222 p) throws Exception {
        player=p;
        id=p.method_5667();
        var server=Class.forName("com.pedrodalben.bigminecraftaddons.wings.WingServer");
        session=((Map<?,?>)field(server,"ONLINE").get(null)).get(id);
        if (session==null) throw new IllegalStateException("missing wing session");
        status=server.getDeclaredMethod("flightStatus",class_3222.class,session.getClass());
        status.setAccessible(true);
    }

    private int sample() throws Exception { return (int)status.invoke(null,player,session); }

    private static Field field(Class<?> type,String name) throws Exception {
        var f=type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object get(Object instance,String key) throws Exception {
        if (instance instanceof String type) return field(Class.forName(type),key).get(null);
        return field(instance.getClass(),key).get(instance);
    }

    private static Object create(String type,Object... params) throws Exception {
        var ctor=Class.forName(type).getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        return ctor.newInstance(params);
    }

    private void measure(String name, Runnable undo) throws Exception {
        int blocked;
        try { blocked=sample(); } finally { undo.run(); }
        System.out.println("WING_GATE "+name+" blocked="+blocked+" restored="+sample());
    }

    @SuppressWarnings("unchecked")
    private void member(String name,Object collection,Object key,Object value) throws Exception {
        Map<Object,Object> map=(Map<Object,Object>)collection;
        if (map.containsKey(key)) throw new IllegalStateException(name);
        map.put(key,value);
        measure(name,()->map.remove(key));
    }

    @SuppressWarnings("unchecked")
    private void add(String name,Object collection,Object value) throws Exception {
        Collection<Object> entries=(Collection<Object>)collection;
        if(!entries.add(value)) throw new IllegalStateException(name);
        measure(name,()->entries.remove(value));
    }

    void test(MinecraftServer server,String name) throws Exception {
        if (sample()!=0) throw new IllegalStateException("baseline " + sample());
        String gym="com.bigbangcraft.gyms.";
        String ranked="de.blackovergod.mirrortrainers.ranked.RankedManager";
        String tour="com.bigbang_tournaments.service.";
        switch(name) {
            case "dungeon" -> add(name,get(get("com.bigbangcraft.dungeon.Dungeon","live"),"blocked"),id);
            case "safari" -> member(name,get(get("com.bigbangcraft.safari.BigBangSafari","active"),"runs"),id,null);
            case "arena" -> add(name,get("com.pedrodalben.bigbangeventos.fabric.arena.EventArena","RECOVERING"),id);
            case "league" -> {
                if (!player.method_5780("bbg_league_active")) throw new IllegalStateException(name);
                measure(name,()->player.method_5738("bbg_league_active"));
            }
            case "safariArea" -> {
                double x=player.method_23317(), y=player.method_23318(), z=player.method_23321();
                player.method_5814(40.5,130,0.5);
                measure(name,()->player.method_5814(x,y,z));
            }
            case "gym" -> member(name,get(get(get(gym+"Hooks","hub"),"local"),"byPlayer"),
                id,create(gym+"Local$Slot"));
            case "ranked" -> {
                Object entry=create(ranked+"$Entry");
                field(entry.getClass(),"id").set(entry,id);
                add(name,get(ranked,"QUEUE"),entry);
            }
            case "tournament" -> member(name,get(tour+"TournamentBattleService","ACTIVE_SESSION_BY_PLAYER"),id,UUID.randomUUID());
            case "roster" -> {
                var service=Class.forName(tour+"TournamentStateService");
                var roster=service.getMethod("upsertParticipant",class_3222.class).invoke(null,player);
                try {
                    roster.getClass().getMethod("setRosterLocked",boolean.class).invoke(roster,true);
                    System.out.println("WING_ROSTER blocked="+sample());
                } finally {
                    service.getMethod("removeParticipant",MinecraftServer.class,UUID.class).invoke(null,server,id);
                }
                System.out.println("WING_ROSTER restored="+sample());
            }
            case "raid" -> {
                var helper=Class.forName("com.necro.raid.dens.common.raids.helpers.RaidJoinHelper");
                helper.getMethod("addToQueue",class_1657.class,net.minecraft.class_1799.class)
                    .invoke(null,player,net.minecraft.class_1799.field_8037);
                try { System.out.println("WING_RAID blocked="+sample()); }
                finally { helper.getMethod("removeFromQueue",class_1657.class,boolean.class).invoke(null,player,false); }
                System.out.println("WING_RAID restored="+sample());
            }
            case "tower" -> {
                var tracker=Class.forName("battle.tower.data.ActivePlayerTracker");
                tracker.getMethod("updateSession",UUID.class,String.class,int.class,String.class)
                    .invoke(null,id,"AsaSol",1,"lab");
                try { System.out.println("WING_TOWER blocked="+sample()); }
                finally { tracker.getMethod("removeSession",UUID.class).invoke(null,id); }
                System.out.println("WING_TOWER restored="+sample());
            }
            default -> throw new IllegalArgumentException(name);
        }
    }
}
