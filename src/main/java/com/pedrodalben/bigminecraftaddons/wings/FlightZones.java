package com.pedrodalben.bigminecraftaddons.wings;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;

/** Resolve optional API signatures once. Never cache the result of a position or membership check. */
final class FlightZones {
    private static final String REGIONS = "com.bigbangcraft.regions.";
    private static final String INSTANCES = "br.com.bigbangcraft.instances.api.";
    private Method events, eventOf;
    private Method regions, find, flags, owner, members, service, session;
    private boolean failed;
    private ActivityGates activities;

    FlightZones() {
        try {
            var loader = FabricLoader.getInstance();
            activities = new ActivityGates();
            if (loader.isModLoaded("bigbangeventos")) {
                events = Class.forName("com.pedrodalben.bigbangeventos.BigBangEventos").getMethod("api");
                eventOf = events.getReturnType().getMethod("getSessionByPlayer", UUID.class);
            }
            if (loader.isModLoaded("bigbangregions")) {
                regions = Class.forName(REGIONS + "BigBangRegions").getMethod("getApi");
                find = regions.getReturnType().getMethod("getRegionAt", ServerLevel.class, BlockPos.class);
                Class<?> view = Class.forName(REGIONS + "api.RegionView");
                flags = view.getMethod("flags");
                owner = view.getMethod("ownerUuid");
                members = view.getMethod("members");
            }
            if (loader.isModLoaded("bigbang_instances")) {
                service = Class.forName(INSTANCES + "BigBangInstances").getMethod("service", MinecraftServer.class);
                session = service.getReturnType().getMethod("sessionOf", Entity.class);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            fail(error);
        }
    }

    static boolean permits(Map<?, ?> flags, boolean member) {
        if (!member && !"ALLOW".equalsIgnoreCase(String.valueOf(flags.get("visitor-flight")))) return false;
        for (String key : new String[]{"allow-elytra", "allow-flight-inside"}) {
            if (flags.containsKey(key) && !"ALLOW".equalsIgnoreCase(String.valueOf(flags.get(key)))) return false;
        }
        return true;
    }

    boolean allows(ServerPlayer player) {
        if (failed || player.getTags().contains("bma_no_wing_flight")) return false;
        try {
            if (activities.blocked(player) || player.getTags().contains("bbg_league_active")) return false;
            if (events != null && ((Optional<?>) eventOf.invoke(events.invoke(null), player.getUUID())).isPresent())
                return false;
            if (service != null && ((Optional<?>) session.invoke(service.invoke(null, player.server), player)).isPresent())
                return false;
            if (regions != null) {
                var region = (Optional<?>) find.invoke(regions.invoke(null), player.serverLevel(), player.blockPosition());
                if (region.isPresent()) {
                    var view = region.get();
                    boolean member = player.getUUID().equals(owner.invoke(view))
                            || ((Map<?, ?>) members.invoke(view)).containsKey(player.getUUID());
                    if (!permits((Map<?, ?>) flags.invoke(view), member)) return false;
                }
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            fail(error);
            return false;
        }
    }

    private void fail(Throwable error) {
        failed = true;
        LoggerFactory.getLogger("bigminecraftaddons/wings").warn("Wing flight blocked until reload", error);
    }
}
