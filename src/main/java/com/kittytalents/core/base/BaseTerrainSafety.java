package com.kittytalents.core.base;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.ai.CatCliffSafetyHelper;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Terrain safety and dry-land path checks for base defense and patrolling.
 * Keeps base-guarding cats out of rivers/water and away from mobs trapped in unfilled creeper holes or pockets.
 */
public final class BaseTerrainSafety {
    private BaseTerrainSafety() {}

    private static final int[] HEIGHT_OFFSETS = {0, -1, 1, -2, 2, -3, 3, 4}; // the ground before a roof
    private static final int[][] CARDINAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int HOLE_BFS_RADIUS = 4;
    private static final int HOLE_BFS_MAX_VISITED = 80;

    public static boolean isWaterAtOrBelow(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) || level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    public static boolean isEntityInWater(LivingEntity e) {
        return e.isInWater() || isWaterAtOrBelow(e.level(), e.blockPosition());
    }

    /** True if {@code pos} is loaded, dry, non-hazardous, passable with headroom, and has solid ground below. */
    public static boolean isDryStandable(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        if (isWaterAtOrBelow(level, pos)) return false;
        if (CatCliffSafetyHelper.isHazardous(level, pos) || CatCliffSafetyHelper.isHazardous(level, pos.below())) {
            return false;
        }
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        BlockState below = level.getBlockState(pos.below());
        if (!feet.getCollisionShape(level, pos).isEmpty()) return false;
        if (!head.getCollisionShape(level, pos.above()).isEmpty()) return false;
        return !below.getCollisionShape(level, pos.below()).isEmpty();
    }

    /** Standable check used by hole escape BFS (also allows thin blocks like slabs/carpets with headroom). */
    private static boolean isWalkableStep(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || isWaterAtOrBelow(level, pos)) return false;
        if (CatCliffSafetyHelper.isHazardous(level, pos) || CatCliffSafetyHelper.isHazardous(level, pos.below())) {
            return false;
        }
        VoxelShape feetShape = level.getBlockState(pos).getCollisionShape(level, pos);
        if (!feetShape.isEmpty() && feetShape.max(net.minecraft.core.Direction.Axis.Y) > 0.55D) return false;
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return false;
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() || !feetShape.isEmpty();
    }

    /** Finds dry standable ground at (x, z) near the heightmap within [minY - 2, maxY + 4], or null. */
    public static @Nullable BlockPos findDryGround(ServerLevel level, int x, int z, int minY, int maxY) {
        if (!level.hasChunkAt(new BlockPos(x, minY, z))) return null;
        int hm = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int base = Math.max(minY, Math.min(maxY + 1, hm));
        int lo = minY - 2;
        int hi = maxY + 4;
        for (int dy : HEIGHT_OFFSETS) {
            int y = base + dy;
            if (y < lo || y > hi) continue;
            BlockPos p = new BlockPos(x, y, z);
            if (isDryStandable(level, p)) return p;
        }
        return null;
    }

    /** True if {@code path} is null or any node enters water (dry shoreline WATER_BORDER and bridges are allowed). */
    public static boolean pathCrossesWater(Level level, @Nullable Path path) {
        if (path == null || path.getNodeCount() == 0) return true;
        for (int i = 0; i < path.getNodeCount(); i++) {
            Node n = path.getNode(i);
            if (n.type == BlockPathTypes.WATER || isWaterAtOrBelow(level, n.asBlockPos())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Builds a dry-land path from {@code cat} to {@code targetPos}, or null if no dry path makes progress
     * without crossing water or dropping off an unsafe cliff.
     */
    public static @Nullable Path createDryPath(TalentedCat cat, BlockPos targetPos, int accuracy) {
        if (cat == null || targetPos == null) return null;
        Level level = cat.level();
        if (isWaterAtOrBelow(level, targetPos) || CatCliffSafetyHelper.isHazardous(level, targetPos)) {
            return null;
        }
        if (!cat.onGround() && cat.tickCount <= 1 && isDryStandable(level, cat.blockPosition())) {
            cat.setOnGround(true);
        }
        Path path = cat.getNavigation().createPath(targetPos, accuracy);
        if (path == null || path.getNodeCount() == 0 || pathCrossesWater(level, path)) {
            return null;
        }
        Node end = path.getEndNode();
        if (end == null) return null;

        if (cat.getTalentLevel(Talents.SKY_FELINE) == 0) {
            for (int i = 1; i < path.getNodeCount(); i++) {
                if (path.getNode(i - 1).y - path.getNode(i).y > CatCliffSafetyHelper.MAX_SAFE_DROP_BLOCKS) {
                    return null;
                }
            }
        }

        double dx = end.x - targetPos.getX();
        double dz = end.z - targetPos.getZ();
        boolean nearEnd = (dx * dx + dz * dz) <= 6.25D && Math.abs(end.y - targetPos.getY()) <= 2;
        if (nearEnd) return path;

        // For large bases beyond FOLLOW_RANGE (~32), allow a partial dry-land path if it genuinely advances toward targetPos.
        double startDistSq = cat.blockPosition().distSqr(targetPos);
        if (startDistSq > 26.0D * 26.0D && path.getNodeCount() >= 3) {
            double endDistSq = end.asBlockPos().distSqr(targetPos);
            if (endDistSq < startDistSq - 16.0D) {
                return path;
            }
        }
        return null;
    }

    /** True if {@code cat} can path to {@code targetPos} over dry land without crossing water. */
    public static boolean isDryReachable(TalentedCat cat, BlockPos targetPos) {
        return createDryPath(cat, targetPos, 1) != null;
    }

    /**
     * Detects mobs stuck in unfilled creeper holes, narrow shafts, or poorly covered underground pockets
     * where a base-guarding cat should not waste time staring or pathing.
     */
    public static boolean isTrappedInHoleOrPocket(Level level, LivingEntity target,
                                                  @Nullable BaseAreas.Area area, @Nullable TalentedCat cat) {
        if (target == null) return false;
        BlockPos pos = target.blockPosition();
        if (area != null && pos.getY() < area.min().getY() - 2) return true;
        if (cat != null && cat.getBlockY() - pos.getY() > 4 && !level.canSeeSky(pos.above())) return true;

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = pos.immutable();
        visited.add(start);
        queue.add(start);

        boolean reachedOuterRing = false;
        int maxYReached = pos.getY();

        while (!queue.isEmpty() && visited.size() < HOLE_BFS_MAX_VISITED) {
            BlockPos cur = queue.poll();
            if (cur.getY() > maxYReached) maxYReached = cur.getY();
            if (Math.abs(cur.getX() - pos.getX()) >= HOLE_BFS_RADIUS
                    || Math.abs(cur.getZ() - pos.getZ()) >= HOLE_BFS_RADIUS) {
                reachedOuterRing = true;
                break;
            }
            for (int[] d : CARDINAL) {
                int nx = cur.getX() + d[0];
                int nz = cur.getZ() + d[1];
                if (Math.abs(nx - pos.getX()) > HOLE_BFS_RADIUS || Math.abs(nz - pos.getZ()) > HOLE_BFS_RADIUS) {
                    continue;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos next = new BlockPos(nx, cur.getY() + dy, nz);
                    if (visited.contains(next)) continue;
                    if (dy == 1 && !level.getBlockState(cur.above(2)).getCollisionShape(level, cur.above(2)).isEmpty()) {
                        continue;
                    }
                    if (isWalkableStep(level, next)) {
                        visited.add(next);
                        queue.add(next);
                        break;
                    }
                }
            }
        }

        if (!reachedOuterRing && (cat == null || !visited.contains(cat.blockPosition()))) {
            return true;
        }

        // Local rim check: surrounded on 3+ sides by 2-block-tall solid walls with no upward step out.
        if (maxYReached <= pos.getY() && visited.size() <= 30) {
            int highSides = 0;
            for (int[] d : CARDINAL) {
                int rx = pos.getX() + d[0] * 3;
                int rz = pos.getZ() + d[1] * 3;
                BlockPos wallLow = new BlockPos(rx, pos.getY(), rz);
                BlockPos wallHigh = wallLow.above();
                if (level.hasChunkAt(wallLow)
                        && !level.getBlockState(wallLow).getCollisionShape(level, wallLow).isEmpty()
                        && !level.getBlockState(wallHigh).getCollisionShape(level, wallHigh).isEmpty()) {
                    highSides++;
                }
            }
            if (highSides >= 3) return true;
        }
        return false;
    }
}
