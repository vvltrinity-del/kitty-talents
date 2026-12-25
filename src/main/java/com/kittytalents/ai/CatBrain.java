package com.kittytalents.ai;

import com.kittytalents.ai.goal.*;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.ai.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;

/**
 * The ONE place a TalentedCat's AI is assembled (Phase 3). Called from TalentedCat#registerGoals on every construction.
 *
 * <h2>Priority bands (lower runs first; a goal can only take MOVE/LOOK/JUMP from a higher-numbered one)</h2>
 * <ol start="0">
 *   <li>{@link #SAFETY}: swimming, downed lock</li>
 *   <li>{@link #ORDERS}: explicit sit, low-health retreat</li>
 *   <li>{@link #COMBAT}: pounce opener, gun combat</li>
 *   <li>{@link #MELEE}: close combat; ability casting (claims no controls, runs alongside)</li>
 *   <li>{@link #COMMAND}: follow owner, hold anchor (stay/guard), return home, fetch</li>
 *   <li>{@link #WORK}: assigned jobs (WORK mode only)</li>
 *   <li>{@link #NEEDS}: food bowl, bed, scratcher, breeding</li>
 *   <li>{@link #IDLE}: wandering, grooming, torch placing, looking around</li>
 * </ol>
 * Goals with no control flags (backpack feeding, comfort, creeper warding, grooming look) never block anything.
 * Targeting is a single goal: {@link CatTargetGoal}.
 */
public final class CatBrain {
    public static final int SAFETY = 0;
    public static final int ORDERS = 1;
    public static final int POUNCE = 2;
    public static final int COMBAT = 3;
    public static final int MELEE = 4;
    public static final int COMMAND = 5;
    public static final int WORK = 6;
    public static final int NEEDS = 7;
    public static final int IDLE = 8;

    private CatBrain() {}

    public static void install(TalentedCat cat) {
        GoalSelector g = cat.goalSelector;

        g.addGoal(SAFETY, new FloatGoal(cat));
        g.addGoal(SAFETY, new CatDownedSafetyGoal(cat));

        g.addGoal(ORDERS, new SitWhenOrderedToGoal(cat) {
            // The vanilla goal also sits a cat down whose owner is offline or in another dimension; guards and workers have to go on.
            @Override public boolean canUse() { return cat.isOrderedToSit() && super.canUse() && !cat.isTwined() && !CatRestOnBedGoal.sleepsWhileSitting(cat); }
            @Override public boolean canContinueToUse() { return super.canContinueToUse() && !cat.isTwined() && !CatRestOnBedGoal.sleepsWhileSitting(cat); }
        });
        g.addGoal(ORDERS, new CatRetreatGoal(cat));

        CatPounceGoal pounce = new CatPounceGoal(cat);
        CatStalkGoal stalk = new CatStalkGoal(cat);
        g.addGoal(POUNCE, pounce);
        g.addGoal(COMBAT, stalk);   // creep up on unaware targets until in pounce range
        g.addGoal(COMBAT, new CatDodgeGoal(cat));   // no control flags: instant dodge impulse
        g.addGoal(COMBAT, new CatGunAttackGoal(cat, 1.25D, 8.0F, 22.0F));

        g.addGoal(MELEE, new CatMeleeGoal(cat, pounce, stalk));
        g.addGoal(MELEE, new UseAbilityGoal(cat));

        g.addGoal(COMMAND, new CatFollowGoal(cat));
        g.addGoal(COMMAND, new CatHoldAnchorGoal(cat));
        g.addGoal(COMMAND, new CatReturnHomeGoal(cat));
        g.addGoal(COMMAND, new CatFetchToyGoal(cat));

        // One goal per registered job (built-in and addon); each only runs while its job is the cat's job.
        for (com.kittytalents.work.CatJob job : com.kittytalents.work.CatJob.values()) {
            net.minecraft.world.entity.ai.goal.Goal jobGoal = job.createGoal(cat);
            if (jobGoal != null) g.addGoal(WORK, jobGoal);
        }

        g.addGoal(NEEDS, new CatEatFromBowlGoal(cat));
        g.addGoal(NEEDS, new CatBackpackFeedGoal(cat));
        g.addGoal(NEEDS, new CatRestOnBedGoal(cat));
        g.addGoal(NEEDS, new CatUseScratcherGoal(cat));
        g.addGoal(NEEDS, new BreedGoal(cat, 1.0D));

        g.addGoal(IDLE, new com.kittytalents.ai.goal.CatTraitGoal(cat)); // 4.0: personality habits
        g.addGoal(IDLE, new com.kittytalents.ai.goal.CatPerchGoal(cat)); // 4.0: rest on a Cat Tree and keep watch
        g.addGoal(IDLE, new CatWanderGoal(cat));
        g.addGoal(IDLE, new CatPlaceTorchGoal(cat));
        g.addGoal(IDLE, new CatGroomGoal(cat));
        g.addGoal(IDLE, new CatComfortGoal(cat));
        g.addGoal(IDLE, new CatCreeperWardenGoal(cat));
        g.addGoal(IDLE + 1, new LookAtPlayerGoal(cat, Player.class, 8.0F) {
            @Override public boolean canUse() { return super.canUse() && !cat.isTwined(); }
        });
        g.addGoal(IDLE + 1, new RandomLookAroundGoal(cat) {
            @Override public boolean canUse() { return super.canUse() && !cat.isTwined(); }
        });

        cat.targetSelector.addGoal(1, new CatTargetGoal(cat));

        // Addons (e.g. KittyTalentsCompat) add their goals into the same bands.
        com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.post(new com.kittytalents.api.event.RegisterCatGoalsEvent(cat));
    }
}
