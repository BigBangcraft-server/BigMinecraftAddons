package com.pedrodalben.bigminecraftaddons.raid;

import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Called by the compass once per completed use. It only reads loaded chunks. */
public final class RaidLocator {
    private static final int RADIUS = 80;

    private RaidLocator() {}

    public record Target(Vec3 position, int stars) {}

    public static Optional<Target> find(ServerPlayer player) {
        var level = player.serverLevel();
        var source = player.blockPosition();
        int minX = SectionPos.blockToSectionCoord(source.getX() - RADIUS);
        int maxX = SectionPos.blockToSectionCoord(source.getX() + RADIUS);
        int minZ = SectionPos.blockToSectionCoord(source.getZ() - RADIUS);
        int maxZ = SectionPos.blockToSectionCoord(source.getZ() + RADIUS);
        double nearest = RADIUS * RADIUS;
        Target target = null;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof RaidCrystalBlockEntity crystal)) continue;
                    var point = Vec3.atCenterOf(crystal.getBlockPos());
                    double distance = point.distanceToSqr(player.position());
                    var boss = crystal.getRaidBoss();
                    if (distance > nearest || boss == null || crystal.isRemoved()
                            || !crystal.isActive(crystal.getBlockState()) || crystal.isAtMaxClears()
                            || crystal.isFull() || crystal.hasStartedAdventure()
                            || crystal.getUuid() == null || RaidHelper.hasClearedRaid(crystal.getUuid(), player)) continue;
                    int tier = RaidAccess.tierNumber(boss.getTier());
                    if (tier == 0) continue;
                    nearest = distance;
                    target = new Target(point, tier);
                }
            }
        }
        return Optional.ofNullable(target);
    }
}
