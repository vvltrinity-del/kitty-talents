package com.kittytalents.ai.goal;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Close combat (claws, bite, mouth weapon) after the pounce opener. Gun-wielding cats use CatGunAttackGoal. */
public class CatMeleeGoal extends MeleeAttackGoal {
    private final TalentedCat cat;

    private final CatPounceGoal pounce;
    private final CatStalkGoal stalk;

    public CatMeleeGoal(TalentedCat cat, CatPounceGoal pounce, CatStalkGoal stalk) {
        super(cat, 1.35D, true);
        this.cat = cat;
        this.pounce = pounce;
        this.stalk = stalk;
    }

    private boolean allowed() {
        return !cat.isTwined() && !cat.isIncapacitated() && !cat.isOrderedToSit() && !cat.isRetreating()
                && cat.getCatMode().canAttack() && !cat.canShoot();
    }

    @Override
    public boolean canUse() {
        if (!allowed()) return false;
        // An unsuspecting target is for the stalk and the pounce, but only while one of them can really go for it:
        // round a corner neither can, and the cat stood still.
        LivingEntity t = cat.getTarget();
        if (t != null && CatStalkGoal.isUnaware(cat, t) && cat.distanceTo(t) > 2.5D && (pounce.canUse() || stalk.canUse())) return false;
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return allowed() && super.canContinueToUse(); // stalk and pounce outrank this goal and take over by themselves
    }
}
