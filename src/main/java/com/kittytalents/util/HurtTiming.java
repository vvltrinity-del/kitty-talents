package com.kittytalents.util;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Forge 1.20.1's LivingHurtEvent fired only for hits that got past the hurt cooldown and the shield. NeoForge's
 * LivingIncomingDamageEvent fires before both, so handlers with side effects (combos, statuses, XP) ask here first.
 */
public final class HurtTiming {
    private HurtTiming() {}

    /** Health this hit is about to cost: after armor and effects, minus what absorption hearts will take. */
    public static float healthLoss(com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        return Math.max(0.0F, event.getNewDamage() - event.getEntity().getAbsorptionAmount());
    }

    /** False when vanilla is about to ignore this hit: still in the hurt cooldown, or stopped by a shield. */
    public static boolean lands(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.invulnerableTime > 10 && !event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN)
                && event.getAmount() <= victim.lastHurt) return false;
        return !victim.isDamageSourceBlocked(event.getSource());
    }
}
