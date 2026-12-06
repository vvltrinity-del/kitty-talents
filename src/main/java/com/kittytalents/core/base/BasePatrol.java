package com.kittytalents.core.base;

import com.kittytalents.ai.goal.CatPerchGoal;
import com.kittytalents.block.CatTreeBlock;
import com.kittytalents.core.living.CaptainRally;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModBlocks;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.util.BlockSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Guard posts and base patrols (5.0 Base Pin, updated 5.2+).
 *
 * <p>A Guard cat with a guard post holds it. A Guard cat protecting a Base Pin area without a post:</p>
 * <ul>
 *   <li>If it is a Captain and a dry-reachable Cat Tree is in/near the base, it takes priority on that Cat Tree
 *       (evicting normal cats if needed) and rallies from there.</li>
 *   <li>Otherwise it patrols in pairs of 2 ({@link #TEAM_SIZE}) around the dry perimeter of the base and any
 *       Cat Trees within immediate vision and a bit beyond, avoiding rivers/water.</li>
 *   <li>While patrolling without an active target, it tracks an approximate dry-land position for valid in-base
 *       enemies (ignoring out-of-bounds mobs, hole-trapped mobs, and mobs across water).</li>
 * </ul>
 */
public final class BasePatrol {
    private BasePatrol() {}

    public static final int TEAM_SIZE = 2, STEP_TICKS = 200;
    public static final int CAT_TREE_VISION = 24;
    public static final int BASE_TREE_MARGIN = 12;

    private static final int[][] CARDINAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] NEARBY_OFFSETS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1},
            {2, 0}, {-2, 0}, {0, 2}, {0, -2}
    };

    /** Returns the Base Pin area this cat is guarding (explicitly via Guard Base or by standing inside one), or null. */
    public static @Nullable BaseAreas.Area guardedAreaOf(TalentedCat cat) {
        if (cat == null || !(cat.level() instanceof ServerLevel sl)) return null;
        if (cat.getCatMode() != CatMode.GUARD || cat.getGuardPost() != null || cat.getOwnerUUID() == null) {
            return null;
        }
        String dim = sl.dimension().location().toString();
        BaseAreas bases = BaseAreas.get(sl.getServer());
        int id = cat.getGuardedBaseId();
        if (id >= 0) {
            BaseAreas.Area explicit = bases.byId(dim, id);
            if (explicit != null) return explicit;
            cat.setGuardedBaseId(-1);
        }
        BlockPos here = cat.getModeAnchor() != null ? cat.getModeAnchor() : cat.blockPosition();
        BaseAreas.Area area = bases.at(cat.getOwnerUUID(), dim, here);
        if (area == null) area = bases.at(cat.getOwnerUUID(), dim, cat.blockPosition());
        return area;
    }

    /** Assigns {@code cat} to guard {@code area} (called by the Guard Base whistle command). */
    public static void assignGuardBase(ServerLevel level, TalentedCat cat, BaseAreas.Area area) {
        cat.setOrderedToSit(false);
        cat.setGuardPost(null);
        cat.setGuardedBaseId(area.id());
        cat.setCatMode(CatMode.GUARD);
        cat.clearBaseInvestigatePos();
        cat.setModeAnchor(entryPointFor(level, cat, area));
    }

    /** Picks a dry standable entry point inside {@code area} for a cat coming from outside or inside. */
    public static BlockPos entryPointFor(ServerLevel level, TalentedCat cat, BaseAreas.Area area) {
        int cx = Math.max(area.min().getX(), Math.min(area.max().getX(), cat.getBlockX()));
        int cz = Math.max(area.min().getZ(), Math.min(area.max().getZ(), cat.getBlockZ()));
        BlockPos clamped = BaseTerrainSafety.findDryGround(level, cx, cz, area.min().getY(), area.max().getY());
        if (clamped != null && BaseTerrainSafety.isDryReachable(cat, clamped)) {
            return clamped;
        }
        List<BlockPos> border = waypoints(level, area);
        for (BlockPos wp : border) {
            if (BaseTerrainSafety.isDryReachable(cat, wp)) return wp;
        }
        BlockPos center = BaseTerrainSafety.findDryGround(level, area.center().getX(), area.center().getZ(),
                area.min().getY(), area.max().getY());
        if (center != null) return center;
        return !border.isEmpty() ? border.get(0) : area.center();
    }

    /** Server, every 40 ticks per Guard cat. */
    public static void tick(TalentedCat cat) {
        if (!(cat.level() instanceof ServerLevel sl) || cat.getOwnerUUID() == null || cat.getCatMode() != CatMode.GUARD) {
            cat.setPriorityCatTree(null);
            cat.clearBaseInvestigatePos();
            stopRally(cat);
            return;
        }
        BlockPos post = cat.getGuardPost();
        if (post != null) {
            if (!post.equals(cat.getModeAnchor())) cat.setModeAnchor(post);
            cat.setPriorityCatTree(null);
            cat.clearBaseInvestigatePos();
            stopRally(cat);
            return;
        }
        BaseAreas.Area area = guardedAreaOf(cat);
        if (area == null) {
            cat.setPriorityCatTree(null);
            cat.clearBaseInvestigatePos();
            stopRally(cat);
            return;
        }

        List<BlockPos> trees = findNearbyCatTrees(sl, area, cat);
        if (cat.isCaptain() && !trees.isEmpty()) {
            BlockPos bestTree = pickCaptainTree(sl, cat, area, trees);
            if (bestTree != null) {
                cat.setPriorityCatTree(bestTree);
                cat.setModeAnchor(bestTree.below());
                cat.clearBaseInvestigatePos();
                CatPerchGoal.evictNonCaptainsFrom(sl, bestTree, cat);
                return;
            }
        }
        cat.setPriorityCatTree(null);

        List<TalentedCat> patrol = patrollers(sl, cat, area);
        int index = patrol.indexOf(cat);
        if (index < 0) return;

        int teams = (patrol.size() + TEAM_SIZE - 1) / TEAM_SIZE;
        int team = index / TEAM_SIZE;
        int slot = index % TEAM_SIZE;

        List<BlockPos> points = patrolWaypoints(sl, area, cat);
        if (!points.isEmpty()) {
            int step = (int) (sl.getGameTime() / STEP_TICKS);
            int offset = team * points.size() / Math.max(1, teams);
            int startIdx = Math.floorMod(step + offset, points.size());

            BlockPos chosen = null;
            for (int i = 0; i < points.size(); i++) {
                BlockPos cand = points.get((startIdx + i) % points.size());
                if (BaseTerrainSafety.isDryReachable(cat, cand)) {
                    chosen = cand;
                    break;
                }
            }
            if (chosen == null) {
                BlockPos fallback = points.get(startIdx);
                if (BaseTerrainSafety.isDryStandable(sl, fallback) && !BaseTerrainSafety.isEntityInWater(cat)) {
                    chosen = fallback;
                }
            }
            if (chosen != null) {
                BlockPos assigned = (slot == 0) ? chosen : partnerSpot(sl, cat, area, chosen);
                cat.setModeAnchor(assigned);
            }
        }

        // A Captain leading a patrol pair (when no Cat Tree was free) rallies it.
        if (cat.isCaptain()) {
            CaptainRally.set(cat, true);
            cat.patrolRally = true;
        }

        // Approximate position of valid in-base intruders when idle.
        if (cat.getTarget() == null) {
            LivingEntity intruder = BaseDefense.findValidIntruder(sl, cat, area);
            if (intruder != null) {
                BlockPos approx = BaseDefense.approximatePosition(sl, cat, area, intruder);
                if (approx != null) {
                    cat.setBaseInvestigatePos(approx, sl.getGameTime() + 140L);
                }
            } else {
                cat.clearBaseInvestigatePos();
            }
        }
    }

    private static @Nullable BlockPos pickCaptainTree(ServerLevel level, TalentedCat captain,
                                                      BaseAreas.Area area, List<BlockPos> trees) {
        String dim = level.dimension().location().toString();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        BlockPos center = area.center();
        for (BlockPos treeUpper : trees) {
            if (hasOtherCaptainNear(level, treeUpper, captain)) continue;
            BlockPos stand = standingSpotNearTree(level, treeUpper);
            if (stand == null || !BaseTerrainSafety.isDryReachable(captain, stand)) continue;
            boolean inside = area.contains(dim, treeUpper);
            double d = treeUpper.distSqr(center) + (inside ? 0.0D : 10000.0D);
            if (d < bestScore) {
                bestScore = d;
                best = treeUpper;
            }
        }
        return best;
    }

    private static boolean hasOtherCaptainNear(ServerLevel level, BlockPos treeUpper, TalentedCat self) {
        Vec3 perch = CatTreeBlock.perchOf(level.getBlockState(treeUpper), treeUpper);
        return !level.getEntitiesOfClass(TalentedCat.class, new AABB(perch, perch).inflate(1.2D),
                c -> c != self && c.isCaptain() && !c.isIncapacitated()).isEmpty();
    }

    private static BlockPos partnerSpot(ServerLevel level, TalentedCat cat, BaseAreas.Area area, BlockPos primary) {
        String dim = level.dimension().location().toString();
        boolean primaryInside = area.contains(dim, primary);
        for (int[] off : NEARBY_OFFSETS) {
            int px = primary.getX() + off[0];
            int pz = primary.getZ() + off[1];
            BlockPos dry = BaseTerrainSafety.findDryGround(level, px, pz, area.min().getY(), area.max().getY());
            if (dry == null) continue;
            if (primaryInside && !area.contains(dim, dry)) continue;
            if (BaseTerrainSafety.isDryReachable(cat, dry)) return dry;
        }
        return primary;
    }

    private static void stopRally(TalentedCat cat) {
        if (cat.patrolRally) {
            cat.patrolRally = false;
            CaptainRally.set(cat, false);
        }
    }

    /** The owner's Guard cats without a post guarding {@code area} (not held on a Captain Cat Tree), sorted by UUID. */
    public static List<TalentedCat> patrollers(ServerLevel level, TalentedCat any, BaseAreas.Area area) {
        AABB box = area.toAABB(24.0D, 8.0D);
        List<TalentedCat> list = new ArrayList<>(level.getEntities(ModEntities.TALENTED_CAT.get(), box, c -> {
            if (!any.getOwnerUUID().equals(c.getOwnerUUID())) return false;
            if (c.getCatMode() != CatMode.GUARD || c.getGuardPost() != null || c.isIncapacitated()) return false;
            if (c.getPriorityCatTree() != null) return false;
            return c.getGuardedBaseId() < 0 || c.getGuardedBaseId() == area.id();
        }));
        list.sort(Comparator.comparing(TalentedCat::getUUID));
        return list;
    }

    /** Upper block positions of dry-accessible Cat Trees inside/near {@code area} or within {@code cat}'s extended vision. */
    public static List<BlockPos> findNearbyCatTrees(ServerLevel level, BaseAreas.Area area, TalentedCat cat) {
        int minX = Math.min(area.min().getX() - BASE_TREE_MARGIN, cat.getBlockX() - CAT_TREE_VISION);
        int minY = Math.min(area.min().getY(), cat.getBlockY()) - 6;
        int minZ = Math.min(area.min().getZ() - BASE_TREE_MARGIN, cat.getBlockZ() - CAT_TREE_VISION);
        int maxX = Math.max(area.max().getX() + BASE_TREE_MARGIN, cat.getBlockX() + CAT_TREE_VISION);
        int maxY = Math.max(area.max().getY(), cat.getBlockY()) + 6;
        int maxZ = Math.max(area.max().getZ() + BASE_TREE_MARGIN, cat.getBlockZ() + CAT_TREE_VISION);

        List<BlockPos> trees = new ArrayList<>();
        BlockSearch.forEach(level, new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ),
                s -> s.is(ModBlocks.CAT_TREE.get()) && s.getValue(CatTreeBlock.HALF) == DoubleBlockHalf.UPPER,
                (p, s) -> {
                    boolean nearArea = area.distSqrTo(p) <= BASE_TREE_MARGIN * BASE_TREE_MARGIN;
                    boolean inVision = cat.distanceToSqr(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D) <= CAT_TREE_VISION * CAT_TREE_VISION
                            && area.distSqrTo(p) <= CAT_TREE_VISION * CAT_TREE_VISION;
                    if ((nearArea || inVision) && standingSpotNearTree(level, p) != null) {
                        trees.add(p);
                    }
                });
        trees.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
        return trees;
    }

    /** Dry standable ground beside the base of {@code treeUpper}, or null if surrounded by water/hazards. */
    public static @Nullable BlockPos standingSpotNearTree(ServerLevel level, BlockPos treeUpper) {
        BlockPos base = treeUpper.below();
        for (int dy : new int[]{0, -1, 1}) {
            for (int[] d : CARDINAL) {
                BlockPos cand = base.offset(d[0], dy, d[1]);
                if (BaseTerrainSafety.isDryStandable(level, cand)) return cand;
            }
        }
        for (int[] off : NEARBY_OFFSETS) {
            BlockPos cand = base.offset(off[0], 0, off[1]);
            if (BaseTerrainSafety.isDryStandable(level, cand)) return cand;
        }
        return null;
    }

    /** Eight dry points around the border (corners and side middles), one block in, nudged inland off water. */
    public static List<BlockPos> waypoints(ServerLevel level, BaseAreas.Area a) {
        int x0 = a.min().getX() + 1, x1 = Math.max(x0, a.max().getX() - 1);
        int z0 = a.min().getZ() + 1, z1 = Math.max(z0, a.max().getZ() - 1);
        int xm = (x0 + x1) / 2, zm = (z0 + z1) / 2;
        int[][] xz = {{x0, z0}, {xm, z0}, {x1, z0}, {x1, zm}, {x1, z1}, {xm, z1}, {x0, z1}, {x0, zm}};
        BlockPos center = a.center();
        List<BlockPos> out = new ArrayList<>();
        for (int[] p : xz) {
            BlockPos dry = BaseTerrainSafety.findDryGround(level, p[0], p[1], a.min().getY(), a.max().getY());
            if (dry == null) {
                int stepX = Integer.compare(center.getX(), p[0]);
                int stepZ = Integer.compare(center.getZ(), p[1]);
                for (int inset : new int[]{2, 4, 6}) {
                    int nx = Math.max(a.min().getX(), Math.min(a.max().getX(), p[0] + stepX * inset));
                    int nz = Math.max(a.min().getZ(), Math.min(a.max().getZ(), p[1] + stepZ * inset));
                    dry = BaseTerrainSafety.findDryGround(level, nx, nz, a.min().getY(), a.max().getY());
                    if (dry != null) break;
                }
            }
            if (dry != null) out.add(dry);
        }
        if (out.isEmpty()) {
            BlockPos c = BaseTerrainSafety.findDryGround(level, center.getX(), center.getZ(), a.min().getY(), a.max().getY());
            out.add(c != null ? c : center);
        }
        return out;
    }

    /** Base perimeter waypoints combined with dry standing spots at Cat Trees in/near the base and vision. */
    public static List<BlockPos> patrolWaypoints(ServerLevel level, BaseAreas.Area a, TalentedCat cat) {
        List<BlockPos> out = new ArrayList<>(waypoints(level, a));
        boolean addedTree = false;
        for (BlockPos treeUpper : findNearbyCatTrees(level, a, cat)) {
            BlockPos spot = standingSpotNearTree(level, treeUpper);
            if (spot == null) continue;
            boolean alreadyCovered = false;
            for (BlockPos existing : out) {
                int dx = existing.getX() - spot.getX();
                int dz = existing.getZ() - spot.getZ();
                if (dx * dx + dz * dz <= 9) {
                    alreadyCovered = true;
                    break;
                }
            }
            if (!alreadyCovered) {
                out.add(spot);
                addedTree = true;
            }
        }
        if (addedTree) {
            double cx = a.center().getX(), cz = a.center().getZ();
            out.sort(Comparator.comparingDouble(p -> Math.atan2(p.getZ() - cz, p.getX() - cx)));
        }
        return out;
    }

    /** Guard cats of {@code owner} in an area (for the Base Pin menu). */
    public static int guardsIn(ServerLevel level, UUID owner, BaseAreas.Area area) {
        AABB box = area.toAABB(0.0D, 8.0D);
        return level.getEntities(ModEntities.TALENTED_CAT.get(), box,
                c -> owner.equals(c.getOwnerUUID()) && c.getCatMode() == CatMode.GUARD).size();
    }
}
