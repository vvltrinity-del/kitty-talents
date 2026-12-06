package com.kittytalents.ai.goal;

import com.kittytalents.block.CatTreeBlock;
import com.kittytalents.core.base.BaseAreas;
import com.kittytalents.core.base.BasePatrol;
import com.kittytalents.core.base.BaseTerrainSafety;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.ai.CatCliffSafetyHelper;
import com.kittytalents.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * STAY and GUARD: keeps the cat at the anchor set when the mode was chosen (saved with the cat).
 * STAY returns to the spot; GUARD patrols its post or base area on dry land, investigates approximate
 * in-base intruder alerts, and returns after chasing.
 */
public class CatHoldAnchorGoal extends Goal {
    private final TalentedCat cat;
    private int patrolAngle;
    private long nextPatrol;
    private boolean investigating;

    public CatHoldAnchorGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isPostOnCatTree() {
        BlockPos post = cat.getGuardPost();
        return post != null && cat.level().getBlockState(post).is(ModBlocks.CAT_TREE.get())
                && cat.level().getBlockState(post).getBlock() instanceof CatTreeBlock;
    }

    private boolean blocked() {
        if (cat.isTwined() || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()
                || !cat.getCatMode().usesAnchor() || cat.getModeAnchor() == null) {
            return true;
        }
        if (cat.getTarget() == null && (cat.perchedOnCatTree || cat.getPriorityCatTree() != null || isPostOnCatTree())) {
            return true;
        }
        return false;
    }

    private double distToAnchor() {
        BlockPos a = cat.getModeAnchor();
        return Math.sqrt(cat.distanceToSqr(a.getX() + 0.5D, a.getY(), a.getZ() + 0.5D));
    }

    /** How far a cat may chase from its anchor before giving up and returning. */
    private double leash() {
        return cat.getCatMode().anchorRadius() + 8.0D;
    }

    @Override
    public boolean canUse() {
        if (blocked()) return false;

        BaseAreas.Area area = BasePatrol.guardedAreaOf(cat);
        LivingEntity target = cat.getTarget();
        if (target != null) {
            if (area != null) {
                String dim = cat.level().dimension().location().toString();
                if ((!area.contains(dim, target.blockPosition()) && area.distSqrTo(target.blockPosition()) > 64.0D)
                        || BaseTerrainSafety.isEntityInWater(target)) {
                    cat.setTarget(null);
                    return true;
                }
                return false;
            }
            if (distToAnchor() <= leash()) return false; // let combat goals work inside the leash
            cat.setTarget(null);           // chased too far: give up and come back
            return true;
        }

        if (cat.getCatMode() == CatMode.GUARD) {
            BlockPos inv = cat.getBaseInvestigatePos();
            if (inv != null) {
                if (cat.distanceToSqr(inv.getX() + 0.5D, inv.getY(), inv.getZ() + 0.5D) <= 9.0D) {
                    cat.clearBaseInvestigatePos();
                } else {
                    investigating = true;
                    return true;
                }
            }
        }
        investigating = false;

        double d = distToAnchor();
        if (d > Math.max(1.5D, cat.getCatMode().anchorRadius())) return true;
        return cat.getCatMode() == CatMode.GUARD && cat.level().getGameTime() >= nextPatrol;
    }

    @Override
    public boolean canContinueToUse() {
        if (blocked() || cat.getTarget() != null) return false;
        if (investigating) {
            BlockPos inv = cat.getBaseInvestigatePos();
            if (inv == null || cat.distanceToSqr(inv.getX() + 0.5D, inv.getY(), inv.getZ() + 0.5D) <= 9.0D) {
                cat.clearBaseInvestigatePos();
                return false;
            }
        }
        return !cat.getNavigation().isDone();
    }

    @Override
    public void start() {
        if (investigating) {
            BlockPos inv = cat.getBaseInvestigatePos();
            if (inv != null) {
                Path p = BaseTerrainSafety.createDryPath(cat, inv, 1);
                if (p != null) {
                    cat.getNavigation().moveTo(p, 1.25D);
                    return;
                }
                cat.clearBaseInvestigatePos();
            }
            investigating = false;
        }

        BlockPos a = cat.getModeAnchor();
        Vec3 dest = new Vec3(a.getX() + 0.5D, a.getY(), a.getZ() + 0.5D);
        if (cat.getCatMode() == CatMode.GUARD && distToAnchor() <= cat.getCatMode().anchorRadius()) {
            patrolAngle = (patrolAngle + 70) % 360;
            double r = cat.getCatMode().anchorRadius() * 0.7D;
            Vec3 point = dest.add(Math.cos(Math.toRadians(patrolAngle)) * r, 0, Math.sin(Math.toRadians(patrolAngle)) * r);
            BlockPos pointBlock = BlockPos.containing(point);
            if (CatCliffSafetyHelper.isSafeToLeap(cat, point) && BaseTerrainSafety.isDryStandable(cat.level(), pointBlock)) {
                dest = point;
            }
            nextPatrol = cat.level().getGameTime() + 80 + cat.getRandom().nextInt(60);
        }

        BlockPos destBlock = BlockPos.containing(dest);
        if (cat.getCatMode() == CatMode.GUARD) {
            Path dryPath = BaseTerrainSafety.createDryPath(cat, destBlock, 1);
            if (dryPath != null) {
                cat.getNavigation().moveTo(dryPath, 1.1D);
                return;
            }
            if (!destBlock.equals(a)) {
                Path anchorPath = BaseTerrainSafety.createDryPath(cat, a, 1);
                if (anchorPath != null) {
                    cat.getNavigation().moveTo(anchorPath, 1.1D);
                }
            }
            return;
        }

        if (!BaseTerrainSafety.isWaterAtOrBelow(cat.level(), destBlock)) {
            cat.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.1D);
        }
    }

    @Override
    public void stop() {
        investigating = false;
        cat.getNavigation().stop();
    }
}
