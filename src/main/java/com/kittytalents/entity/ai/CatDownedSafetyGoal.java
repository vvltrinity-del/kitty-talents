package com.kittytalents.entity.ai;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Priority 0 Safety Goal: Downed / Incapacitated Cat Lock.
 * Completely halts and zeroes movement, pathfinding, and combat targeting while
 * the cat is incapacitated, guaranteeing 100% resolution of the downed cat pathing bug.
 */
public class CatDownedSafetyGoal extends Goal {
    private final TalentedCat cat;
    private int ticks;

    public CatDownedSafetyGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP, Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        return cat.isIncapacitated() || cat.isTwined();
    }

    @Override
    public boolean canContinueToUse() {
        return cat.isIncapacitated() || cat.isTwined();
    }

    @Override
    public void start() {
        cat.getNavigation().stop();
        cat.setTarget(null);
        if (cat.isIncapacitated()) {
            cat.setOrderedToSit(true);
            Vec3 motion = cat.getDeltaMovement();
            cat.setDeltaMovement(0.0D, motion.y, 0.0D);
        } else if (cat.isTwined()) {
            cat.setOrderedToSit(false);
            cat.setInSittingPose(false);
        }
    }

    @Override
    public void tick() {
        if (!cat.getNavigation().isDone()) {
            cat.getNavigation().stop();
        }
        if (cat.getTarget() != null) {
            cat.setTarget(null);
        }
        if (cat.isIncapacitated()) {
            // On its own bed a downed cat recovers. (A goal of its own could never start: this one holds every flag.)
            if (++ticks % 20 == 0 && CatRestOnBedGoal.isAtBed(cat, 2.5D)) {
                cat.heal(1.5F);
                cat.playSound(net.minecraft.sounds.SoundEvents.CAT_PURR, 0.8F, 1.0F);
                if (cat.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, cat.getX(), cat.getY() + 0.4D, cat.getZ(), 2, 0.2D, 0.1D, 0.2D, 0.02D);
                }
                if (cat.getHealth() >= Math.min(8.0F, cat.getMaxHealth())) {
                    cat.setIncapacitated(false);
                    cat.playSound(net.minecraft.sounds.SoundEvents.CAT_PURREOW, 1.0F, 1.0F);
                    return;
                }
            }
            Vec3 motion = cat.getDeltaMovement();
            if (Math.abs(motion.x) > 0.001D || Math.abs(motion.z) > 0.001D) {
                cat.setDeltaMovement(0.0D, motion.y, 0.0D);
            }
        }
    }
}
