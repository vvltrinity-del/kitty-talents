package com.kittytalents.entity.ai;

import com.kittytalents.block.CatBedBlock;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class CatRestOnBedGoal extends Goal {
    private final TalentedCat cat;
    private int restTicks = 0;
    private int checkCooldown = 0;
    private int navThrottle = 0;
    private boolean wasOrderedToSitBeforeResting = false;

    public CatRestOnBedGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static final double SITTING_REACH_SQR = 9.0D;

    /** Is the cat lying on (or right beside) its own bed? */
    public static boolean isAtBed(TalentedCat cat, double reachSqr) {
        BlockPos bed = cat.getHomeBedPos();
        return bed != null && com.kittytalents.util.CatTeleport.isHomeBedHere(cat)
                && cat.distanceToSqr(bed.getX() + 0.5D, bed.getY(), bed.getZ() + 0.5D) <= reachSqr
                && cat.level().getBlockState(bed).getBlock() instanceof CatBedBlock;
    }

    /** A sitting cat goes to sleep in the bed right beside it, at night or hurt. The sit goal steps aside for that. */
    public static boolean sleepsWhileSitting(TalentedCat cat) {
        return cat.isOrderedToSit() && !cat.isIncapacitated() && !cat.isTwined() && !cat.isPassenger()
                && (cat.level().isNight() || cat.getHealth() < cat.getMaxHealth()) && isAtBed(cat, SITTING_REACH_SQR);
    }

    @Override
    public boolean canUse() {
        if (cat.isTwined()) return false;
        if (!com.kittytalents.util.CatTeleport.isHomeBedHere(cat)) return false; // 5.1.1: no bed, or it's in another dimension

        BlockPos bedPos = cat.getHomeBedPos();
        double distSq = cat.distanceToSqr(bedPos.getX() + 0.5D, bedPos.getY(), bedPos.getZ() + 0.5D);
        if (cat.isIncapacitated()) return false; // nursed by CatDownedSafetyGoal

        // Told to sit: only the bed right beside it will do
        if (cat.isOrderedToSit() && distSq > SITTING_REACH_SQR) return false;

        if (checkCooldown > 0) {
            checkCooldown--;
            return false;
        }
        checkCooldown = 40;

        // Bed rest trigger conditions:
        // 1. Injured (needs healing)
        // 2. Nighttime
        // 3. RETURN_HOME mode
        // 4. DOCILE / STAY mode near bed when dusk/night or damaged
        boolean needsHealing = cat.getHealth() < cat.getMaxHealth();
        boolean isNight = cat.level().isNight();
        boolean isHomeMode = cat.getCatMode() == CatMode.RETURN_HOME;
        boolean shouldRest = needsHealing || isNight || isHomeMode ||
                ((cat.getCatMode() == CatMode.DOCILE || cat.getCatMode() == CatMode.STAY) && (isNight || needsHealing));

        if (shouldRest && distSq < 400.0D) {
            return cat.level().getBlockState(bedPos).getBlock() instanceof CatBedBlock;
        }

        return false;
    }

    @Override
    public void start() {
        this.wasOrderedToSitBeforeResting = cat.isOrderedToSit();
        BlockPos bedPos = cat.getHomeBedPos();
        if (bedPos != null && !cat.isIncapacitated()) {
            cat.getNavigation().moveTo(bedPos.getX() + 0.5D, bedPos.getY(), bedPos.getZ() + 0.5D, 1.2D);
            restTicks = 0;
            navThrottle = 0;
        }
    }

    @Override
    public void tick() {
        BlockPos bedPos = cat.getHomeBedPos();
        if (bedPos == null) return;

        double distSqr = cat.distanceToSqr(bedPos.getX() + 0.5D, bedPos.getY(), bedPos.getZ() + 0.5D);
        if (distSqr < 2.5D) {
            cat.getNavigation().stop();
            // Curl up on the bed (synced; drives the lie-down animation). Not "ordered to sit": that started the
            // higher-priority SitWhenOrderedToGoal, which pre-empted this goal and cut the sleep off immediately.
            cat.setLying(true);
            restTicks++;

            // Rest & Healing bonus
            if (restTicks % 40 == 0) {
                cat.heal(1.5F);
                cat.playSound(com.kittytalents.registry.ModSounds.CAT_PURR_DEEP.get(), 0.8F, 1.0F);
                if (cat.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.4D, cat.getZ(), 2, 0.2D, 0.1D, 0.2D, 0.02D);
                }
            }
        } else if (!cat.isIncapacitated()) {
            navThrottle++;
            if (navThrottle >= 20 || cat.getNavigation().isDone()) {
                navThrottle = 0;
                cat.getNavigation().moveTo(bedPos.getX() + 0.5D, bedPos.getY(), bedPos.getZ() + 0.5D, 1.2D);
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (cat.isTwined()) return false;
        BlockPos bedPos = cat.getHomeBedPos();
        if (bedPos == null) return false;
        if (!(cat.level().getBlockState(bedPos).getBlock() instanceof CatBedBlock)) return false;

        if (cat.isIncapacitated()) return false;

        // Needs healing
        if (cat.getHealth() < cat.getMaxHealth()) return true;

        // Nighttime sleeping
        if (cat.level().isNight()) return true;

        // RETURN_HOME mode stays at home
        if (cat.getCatMode() == CatMode.RETURN_HOME) return true;

        // Docile loop fix: Do NOT stay in bed during daytime once healthy!
        // If daytime, full health, and mode is DOCILE or FOLLOW, cat should wake up and stand.
        return false;
    }

    @Override
    public void stop() {
        restTicks = 0;
        navThrottle = 0;

        cat.setLying(false);
        // Bed resting sit-lock fix:
        // If the cat was NOT originally ordered to sit by the player, and mode is not DOCILE/STAY,
        // restore standing state so the cat can resume following or normal activity.
        if (!wasOrderedToSitBeforeResting && !cat.isIncapacitated() &&
                cat.getCatMode() != CatMode.DOCILE && cat.getCatMode() != CatMode.STAY) {
            cat.setOrderedToSit(false);
        }
    }
}
