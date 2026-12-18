package com.pedrodalben.bigminecraftaddons.mission;

import java.lang.reflect.Method;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Reads the same live NPC service used by /npc movehere. Essentials is optional. */
public final class PortoNpcLocations {
    private static final String PACKAGE = "com.pedrodalben.bigbangessentials.npcs.";
    private static Access access;
    private static boolean unavailable;

    private PortoNpcLocations() {}

    public record Location(ResourceLocation dimension, Vec3 pos, String name) {}

    public static boolean nearby(ServerPlayer player, String guide, double maxDistanceSquared, boolean fallback) {
        return find(guide).map(location -> location.dimension().equals(player.level().dimension().location())
                && player.distanceToSqr(location.pos()) <= maxDistanceSquared).orElse(fallback);
    }

    public static Vec3 position(ServerPlayer player, String guide) {
        return find(guide).filter(location -> location.dimension().equals(player.level().dimension().location()))
                .map(Location::pos).orElse(null);
    }

    public static String name(String guide, String fallback) {
        return find(guide).map(Location::name).filter(name -> !name.isBlank()).orElse(fallback);
    }

    static Optional<Location> find(String guide) {
        if (unavailable || !FabricLoader.getInstance().isModLoaded("bigbangessentials")) return Optional.empty();
        try {
            if (access == null) access = Access.connect();
            var npc = (Optional<?>) access.find.invoke(access.manager, "bmc_ruinas_" + guide);
            if (npc.isEmpty()) return Optional.empty();
            var loc = access.location.invoke(npc.get());
            return Optional.of(new Location((ResourceLocation) access.dimension.invoke(loc), new Vec3(
                    (double) access.x.invoke(loc), (double) access.y.invoke(loc), (double) access.z.invoke(loc)),
                    (String) access.name.invoke(npc.get())));
        } catch (ReflectiveOperationException | LinkageError error) {
            unavailable = true;
            LoggerFactory.getLogger(PortoNpcLocations.class).warn("Não foi possível consultar os NPCs do Essentials", error);
            return Optional.empty();
        }
    }

    private record Access(Object manager, Method find, Method location, Method name, Method dimension, Method x, Method y, Method z) {
        private static Access connect() throws ReflectiveOperationException {
            var manager = Class.forName(PACKAGE + "service.NpcManager");
            var definition = Class.forName(PACKAGE + "api.NpcDefinition");
            var location = Class.forName(PACKAGE + "api.NpcLocation");
            return new Access(manager.getMethod("getInstance").invoke(null), manager.getMethod("find", String.class),
                    definition.getMethod("location"), definition.getMethod("displayName"),
                    location.getMethod("dimension"), location.getMethod("x"),
                    location.getMethod("y"), location.getMethod("z"));
        }
    }
}
