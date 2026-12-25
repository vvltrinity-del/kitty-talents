package com.kittytalents.core.base;

import com.kittytalents.ai.CatTargeting;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base-defense intruder detection, reachability caching, and approximate position estimation (5.2+).
 * Base guards gain approximate coordinates of valid enemies inside their Base Pin area, while ignoring
 * out-of-bounds mobs, mobs trapped in unfilled creeper holes/pockets, and mobs across rivers/water.
 */
public final class BaseDefense {
    private BaseDefense() {}

    private static final int REACH_CACHE_TICKS = 30;
    private static final int MAX_CANDIDATE_CHECKS = 6;
    private static final int[][] APPROX_OFFSETS = {
            {3, 2}, {-3, 2}, {2, -3}, {-2, -3},
            {2, 0}, {-2, 0}, {0, 2}, {0, -2}
    };

    private record ReachEntry(boolean reachable, long expiresAt, int tx, int ty, int tz) {}
    private static final Map<Long, ReachEntry> REACH_CACHE = new HashMap<>();
    private static long lastPruneTick = -1L;

    /** The server stopped. */
    public static void clearAll() {
        REACH_CACHE.clear();
        lastPruneTick = -1L;
    }

    private static long cacheKey(TalentedCat cat, LivingEntity target) {
        return (((long) cat.getId()) << 32) ^ (target.getId() & 0xFFFFFFFFL);
    }

    /** Cached dry-land reachability check (30-tick TTL per cat/target pair, invalidated if target moves >2 blocks). */
    public static boolean isCachedDryReachable(TalentedCat cat, LivingEntity target) {
        long now = cat.level().getGameTime();
        if (now - lastPruneTick > 200L || now < lastPruneTick) { // earlier: another, younger world
            lastPruneTick = now;
            REACH_CACHE.values().removeIf(e -> now > e.expiresAt());
        }
        long key = cacheKey(cat, target);
        BlockPos tp = target.blockPosition();
        ReachEntry cached = REACH_CACHE.get(key);
        if (cached != null && now <= cached.expiresAt()) {
            int dx = tp.getX() - cached.tx(), dy = tp.getY() - cached.ty(), dz = tp.getZ() - cached.tz();
            if (dx * dx + dy * dy + dz * dz <= 4) {
                return cached.reachable();
            }
        }
        boolean ok = BaseTerrainSafety.isDryReachable(cat, tp);
        if (ok || cat.onGround()) {
            REACH_CACHE.put(key, new ReachEntry(ok, now + REACH_CACHE_TICKS, tp.getX(), tp.getY(), tp.getZ()));
        }
        return ok;
    }

    /** Fast O(1) eligibility filter before terrain/path checks. */
    private static boolean prefilterEnemy(TalentedCat cat, BaseAreas.Area area, String dim, LivingEntity e) {
        if (e == null || !e.isAlive() || CatTargeting.isFriendly(cat, e)) return false;
        if (!(e instanceof Enemy)) return false;
        if (e instanceof NeutralMob n && !n.isAngryAt(cat) && (cat.getOwner() == null || !n.isAngryAt(cat.getOwner()))) {
            return false;
        }
        if (e instanceof Creeper creeper && (creeper.isIgnited() || creeper.getSwellDir() > 0 || !cat.canShoot())) {
            return false;
        }
        if (!area.containsStrict(dim, e.blockPosition())) return false;
        return !BaseTerrainSafety.isEntityInWater(e);
    }

    /** True if {@code e} is a valid, dry-reachable, non-trapped intruder inside {@code area}. */
    public static boolean isValidBaseTarget(TalentedCat cat, BaseAreas.Area area, LivingEntity e) {
        if (cat == null || area == null || e == null) return false;
        String dim = cat.level().dimension().location().toString();
        if (!prefilterEnemy(cat, area, dim, e)) return false;
        if (BaseTerrainSafety.isTrappedInHoleOrPocket(cat.level(), e, area, cat)) return false;
        return isCachedDryReachable(cat, e);
    }

    /** Closest valid intruder inside {@code area}, or null if none can be reached safely on dry land. */
    public static @Nullable LivingEntity findValidIntruder(ServerLevel level, TalentedCat cat, BaseAreas.Area area) {
        if (cat == null || area == null) return null;
        String dim = level.dimension().location().toString();
        List<LivingEntity> candidates = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                area.toAABB(0.0D, 4.0D), e -> prefilterEnemy(cat, area, dim, e)));
        if (candidates.isEmpty()) return null;
        candidates.sort(Comparator.comparingDouble(cat::distanceToSqr));
        int checks = Math.min(MAX_CANDIDATE_CHECKS, candidates.size());
        for (int i = 0; i < checks; i++) {
            LivingEntity cand = candidates.get(i);
            if (!BaseTerrainSafety.isTrappedInHoleOrPocket(level, cand, area, cat) && isCachedDryReachable(cat, cand)) {
                return cand;
            }
        }
        return null;
    }

    /**
     * Approximate dry-land position inside {@code area} near {@code intruder} (steady for ~4 s),
     * so base guards converge toward intruders within the base without pinpoint wallhack tracking.
     */
    public static @Nullable BlockPos approximatePosition(ServerLevel level, TalentedCat cat,
                                                         BaseAreas.Area area, LivingEntity intruder) {
        if (intruder == null || area == null) return null;
        BlockPos ip = intruder.blockPosition();
        int startIdx = Math.floorMod((int) (intruder.getId() * 31L + (level.getGameTime() / 80L)), APPROX_OFFSETS.length);
        for (int i = 0; i < APPROX_OFFSETS.length; i++) {
            int[] off = APPROX_OFFSETS[(startIdx + i) % APPROX_OFFSETS.length];
            int ax = Math.max(area.min().getX(), Math.min(area.max().getX(), ip.getX() + off[0]));
            int az = Math.max(area.min().getZ(), Math.min(area.max().getZ(), ip.getZ() + off[1]));
            BlockPos dry = BaseTerrainSafety.findDryGround(level, ax, az, area.min().getY(), area.max().getY());
            if (dry != null && BaseTerrainSafety.isDryReachable(cat, dry)) {
                return dry;
            }
        }
        // Fallback: 2 blocks from intruder back toward the cat on dry ground.
        double dx = cat.getX() - intruder.getX();
        double dz = cat.getZ() - intruder.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len > 0.1D) {
            int fx = Math.max(area.min().getX(), Math.min(area.max().getX(), ip.getX() + (int) Math.round((dx / len) * 2.0D)));
            int fz = Math.max(area.min().getZ(), Math.min(area.max().getZ(), ip.getZ() + (int) Math.round((dz / len) * 2.0D)));
            BlockPos dry = BaseTerrainSafety.findDryGround(level, fx, fz, area.min().getY(), area.max().getY());
            if (dry != null && BaseTerrainSafety.isDryReachable(cat, dry)) {
                return dry;
            }
        }
        return null;
    }
}
