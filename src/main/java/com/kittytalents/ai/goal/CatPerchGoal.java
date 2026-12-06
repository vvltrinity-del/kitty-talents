package com.kittytalents.ai.goal;

import com.kittytalents.block.CatTreeBlock;
import com.kittytalents.core.base.BasePatrol;
import com.kittytalents.core.base.BaseTerrainSafety;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Cat Tree perching (4.0, updated 5.2+ for Captain priority and dry-land pathing).
 * A wandering or guarding cat walks to a nearby Cat Tree, hops onto the perch, sits and keeps watch.
 * Captains take priority over normal cats on Cat Trees. Any order, target or mode change ends it.
 */
public class CatPerchGoal extends Goal {
    private static final int SEARCH_RADIUS = 12;
    private static final int CAPTAIN_SEARCH_RADIUS = 20;
    private static final int WATCH_RADIUS = 16;
    /** One search attempt per this many canUse calls on average (tests set it to 1). */
    static int searchChance = 240;

    private final TalentedCat cat;
    private BlockPos treeUpper;
    private Vec3 perch;
    private boolean onPerch;
    private int ticks, duration, cooldownUntil;
    /** Facing locked while perched, so the cat does not spin in place (5.0 fix). */
    private float perchYaw;

    public CatPerchGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    /** For GameTests: make the next canUse search right away (1) or restore the normal rate. */
    public static void setSearchChanceForTests(int chance) {
        searchChance = Math.max(1, chance);
    }

    private boolean allowed() {
        CatMode mode = cat.getCatMode();
        return (mode == CatMode.WANDER || mode == CatMode.GUARD) && !cat.isOrderedToSit() && !cat.isTwined()
                && !cat.isIncapacitated() && !cat.isPassenger() && !cat.isVehicle() && cat.getTarget() == null
                && !cat.isBaby();
    }

    @Override
    public boolean canUse() {
        if (cat.level().isClientSide || !allowed()) return false;
        BlockPos postTree = postTree();
        if (postTree != null) { // 5.0 guard post on a Cat Tree: always perch there
            if (cat.isCaptain() && cat.level() instanceof ServerLevel sl) {
                evictNonCaptainsFrom(sl, postTree, cat);
            }
            treeUpper = postTree;
            perch = CatTreeBlock.perchOf(cat.level().getBlockState(postTree), postTree);
            return true;
        }
        BlockPos priorityTree = cat.getPriorityCatTree();
        if (cat.isCaptain() && priorityTree != null && isTreeUpper(priorityTree) && cat.level() instanceof ServerLevel sl) {
            if (!occupiedByCaptain(priorityTree)) {
                BlockPos stand = BasePatrol.standingSpotNearTree(sl, priorityTree);
                if (stand != null && BaseTerrainSafety.isDryReachable(cat, stand)) {
                    evictNonCaptainsFrom(sl, priorityTree, cat);
                    treeUpper = priorityTree;
                    perch = CatTreeBlock.perchOf(sl.getBlockState(priorityTree), priorityTree);
                    return true;
                }
            }
        }
        if (cat.tickCount < cooldownUntil) return false;
        int chance = cat.isCaptain() ? Math.max(1, searchChance / 6) : searchChance;
        if (chance > 1 && cat.getRandom().nextInt(chance) != 0) return false;
        BlockPos found = findFreeTree();
        if (found == null) {
            cooldownUntil = cat.tickCount + 200;
            return false;
        }
        if (cat.isCaptain() && cat.level() instanceof ServerLevel sl) {
            evictNonCaptainsFrom(sl, found, cat);
        }
        treeUpper = found;
        perch = CatTreeBlock.perchOf(cat.level().getBlockState(found), found);
        return true;
    }

    /** The upper half of the Cat Tree this cat's guard post is on, or null. */
    private BlockPos postTree() {
        BlockPos post = cat.getGuardPost();
        if (post == null) return null;
        BlockState s = cat.level().getBlockState(post);
        if (!s.is(ModBlocks.CAT_TREE.get())) return null;
        return s.getValue(CatTreeBlock.HALF) == DoubleBlockHalf.UPPER ? post : post.above();
    }

    private boolean isTreeUpper(BlockPos p) {
        BlockState state = cat.level().getBlockState(p);
        return state.is(ModBlocks.CAT_TREE.get()) && state.getValue(CatTreeBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    private BlockPos findFreeTree() {
        BlockPos origin = cat.blockPosition();
        int radius = cat.isCaptain() ? CAPTAIN_SEARCH_RADIUS : SEARCH_RADIUS;
        BlockPos[] best = {null};
        double[] bestScore = {Double.MAX_VALUE};
        ServerLevel sl = cat.level() instanceof ServerLevel s ? s : null;
        com.kittytalents.util.BlockSearch.forEach(cat.level(), origin.offset(-radius, -3, -radius),
                origin.offset(radius, 4, radius),
                s -> s.is(ModBlocks.CAT_TREE.get()) && s.getValue(CatTreeBlock.HALF) == DoubleBlockHalf.UPPER,
                (p, state) -> {
                    Vec3 spot = CatTreeBlock.perchOf(state, p);
                    if (cat.isCaptain()) {
                        if (occupiedByCaptain(p)) return;
                    } else {
                        if (occupied(spot) || claimedByCaptain(p)) return;
                    }
                    if (sl != null) {
                        BlockPos stand = BasePatrol.standingSpotNearTree(sl, p);
                        if (stand == null || !BaseTerrainSafety.isDryReachable(cat, stand)) return;
                    }
                    double d = cat.distanceToSqr(spot);
                    if (cat.isCaptain() && occupied(spot)) {
                        d += 25.0D; // Prefer empty tree if nearby, otherwise displace normal cat.
                    }
                    if (d < bestScore[0]) {
                        bestScore[0] = d;
                        best[0] = p;
                    }
                });
        if (best[0] != null && !cat.isCaptain() && shouldYieldSoleTreeToCaptain(best[0], radius)) {
            return null;
        }
        return best[0];
    }

    /** True if a same-owner Captain nearby needs this tree and no other free tree is available. */
    private boolean shouldYieldSoleTreeToCaptain(BlockPos tree, int radius) {
        if (cat.getOwnerUUID() == null) return false;
        List<TalentedCat> captains = cat.level().getEntitiesOfClass(TalentedCat.class,
                cat.getBoundingBox().inflate(24.0D),
                c -> c != cat && c.isCaptain() && !c.perchedOnCatTree && !c.isOrderedToSit() && !c.isIncapacitated()
                        && cat.getOwnerUUID().equals(c.getOwnerUUID())
                        && (c.getCatMode() == CatMode.GUARD || c.getCatMode() == CatMode.WANDER));
        if (captains.isEmpty()) return false;
        // Only yield proactively when no other free tree is visible here.
        BlockPos origin = cat.blockPosition();
        boolean[] anotherFree = {false};
        com.kittytalents.util.BlockSearch.forEach(cat.level(), origin.offset(-radius, -3, -radius),
                origin.offset(radius, 4, radius),
                s -> s.is(ModBlocks.CAT_TREE.get()) && s.getValue(CatTreeBlock.HALF) == DoubleBlockHalf.UPPER,
                (p, state) -> {
                    if (!p.equals(tree) && !occupied(CatTreeBlock.perchOf(state, p))) {
                        anotherFree[0] = true;
                    }
                });
        return !anotherFree[0];
    }

    private boolean occupied(Vec3 spot) {
        return !cat.level().getEntitiesOfClass(TalentedCat.class, new AABB(spot, spot).inflate(0.6D, 0.8D, 0.6D), c -> c != cat).isEmpty();
    }

    private boolean occupiedByCaptain(BlockPos tree) {
        Vec3 spot = CatTreeBlock.perchOf(cat.level().getBlockState(tree), tree);
        return !cat.level().getEntitiesOfClass(TalentedCat.class, new AABB(spot, spot).inflate(1.0D, 1.0D, 1.0D),
                c -> c != cat && c.isCaptain() && !c.isIncapacitated()).isEmpty();
    }

    private boolean claimedByCaptain(BlockPos tree) {
        if (occupiedByCaptain(tree)) return true;
        return !cat.level().getEntitiesOfClass(TalentedCat.class,
                new AABB(tree).inflate(24.0D),
                c -> c != cat && c.isCaptain() && !c.isIncapacitated()
                        && (tree.equals(c.getPriorityCatTree()) || tree.equals(c.claimedCatTree))).isEmpty();
    }

    private boolean treeStillThere() {
        return treeUpper != null && isTreeUpper(treeUpper);
    }

    private boolean isPriorityHold() {
        return treeUpper != null && (postTree() != null
                || (cat.isCaptain() && treeUpper.equals(cat.getPriorityCatTree())));
    }

    /** Evicts any non-Captain currently perched on or walking to {@code treeUpper}. */
    public static void evictNonCaptainsFrom(ServerLevel level, BlockPos treeUpper, TalentedCat captain) {
        if (treeUpper == null) return;
        Vec3 perch = CatTreeBlock.perchOf(level.getBlockState(treeUpper), treeUpper);
        List<TalentedCat> others = level.getEntitiesOfClass(TalentedCat.class, new AABB(perch, perch).inflate(16.0D),
                c -> c != captain && !c.isCaptain()
                        && (treeUpper.equals(c.claimedCatTree) || c.distanceToSqr(perch) < 1.44D));
        for (TalentedCat other : others) {
            for (WrappedGoal wg : other.goalSelector.getAvailableGoals()) {
                if (wg.getGoal() instanceof CatPerchGoal perchGoal) {
                    perchGoal.evict();
                }
            }
        }
    }

    /** Immediately vacates the Cat Tree (used when a Captain claims priority over a normal cat). */
    public void evict() {
        com.kittytalents.core.living.CaptainRally.set(cat, false);
        BlockPos oldTree = this.treeUpper;
        if (onPerch && oldTree != null && cat.level() instanceof ServerLevel sl) {
            cat.setLying(false);
            cat.setInSittingPose(false);
            BlockPos drop = BasePatrol.standingSpotNearTree(sl, oldTree);
            if (drop != null) {
                cat.moveTo(drop.getX() + 0.5D, drop.getY(), drop.getZ() + 0.5D, cat.getYRot(), 0.0F);
            }
        }
        onPerch = false;
        treeUpper = null;
        cat.perchedOnCatTree = false;
        cat.claimedCatTree = null;
        cooldownUntil = cat.tickCount + 300;
        cat.getNavigation().stop();
    }

    @Override
    public void start() {
        ticks = 0;
        onPerch = false;
        cat.perchedOnCatTree = false;
        cat.claimedCatTree = treeUpper;
        duration = 600 + cat.getRandom().nextInt(600);
        navigateToTreeBase();
    }

    private void navigateToTreeBase() {
        if (treeUpper == null) return;
        BlockPos target = null;
        if (cat.level() instanceof ServerLevel sl) {
            target = BasePatrol.standingSpotNearTree(sl, treeUpper);
        }
        if (target == null) target = treeUpper.below();
        Path p = BaseTerrainSafety.createDryPath(cat, target, 0);
        if (p != null) {
            cat.getNavigation().moveTo(p, 1.0D);
        } else {
            cat.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, 1.0D);
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (isPriorityHold()) return allowed() && treeStillThere();
        return allowed() && treeStillThere() && ticks < duration && (onPerch || ticks < 240);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (!cat.isCaptain() && ticks % 10 == 0 && treeUpper != null && claimedByCaptain(treeUpper)) {
            evict();
            return;
        }
        if (!onPerch) {
            double dx = cat.getX() - perch.x, dz = cat.getZ() - perch.z;
            if (dx * dx + dz * dz < 2.6D && Math.abs(cat.getY() - (perch.y - 1)) < 2.5D) {
                hopUp();
            } else if (ticks % 20 == 0 && cat.getNavigation().isDone()) {
                navigateToTreeBase();
            }
            return;
        }
        // Stay put on the perch.
        cat.getNavigation().stop();
        if (cat.distanceToSqr(perch) > 0.09D) cat.moveTo(perch.x, perch.y, perch.z, perchYaw, 0.0F);
        cat.setYRot(perchYaw);
        cat.yBodyRot = perchYaw;
        cat.setYHeadRot(perchYaw);
        cat.setDeltaMovement(0.0D, Math.min(0.0D, cat.getDeltaMovement().y), 0.0D);
        if (ticks % 200 == 100) cat.setLying(true);
        if (ticks % 40 == 0) keepWatch();
    }

    private void hopUp() {
        if (cat.isCaptain() && cat.level() instanceof ServerLevel sl) {
            if (occupiedByCaptain(treeUpper)) {
                ticks = duration;
                return;
            }
            evictNonCaptainsFrom(sl, treeUpper, cat);
        } else if (occupied(perch)) {
            ticks = duration; // someone took it; give up
            return;
        }
        onPerch = true;
        cat.perchedOnCatTree = true;
        cat.claimedCatTree = treeUpper;
        perchYaw = cat.getYRot();
        if (cat.isCaptain()) com.kittytalents.core.living.CaptainRally.set(cat, true); // Captain's Rally (5.0)
        cat.getNavigation().stop();
        cat.moveTo(perch.x, perch.y, perch.z, perchYaw, 0.0F);
        cat.setInSittingPose(true);
        cat.playSound(SoundEvents.CAT_PURR, 0.6F, 1.0F);
    }

    /** "Watching over the base": hostiles nearby glow for a few seconds. */
    private void keepWatch() {
        for (LivingEntity e : cat.level().getEntitiesOfClass(LivingEntity.class, cat.getBoundingBox().inflate(WATCH_RADIUS),
                e -> e instanceof Enemy && e.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false));
        }
    }

    public boolean isPerched() {
        return onPerch;
    }

    @Override
    public void stop() {
        com.kittytalents.core.living.CaptainRally.set(cat, false);
        if (onPerch) {
            cat.setLying(false);
            cat.setInSittingPose(false);
        }
        onPerch = false;
        cat.perchedOnCatTree = false;
        cat.claimedCatTree = null;
        treeUpper = null;
        cooldownUntil = cat.tickCount + (cat.isCaptain() ? 200 : 1200);
    }
}
