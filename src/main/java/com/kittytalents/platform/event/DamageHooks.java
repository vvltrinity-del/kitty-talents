package com.kittytalents.platform.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

/** What the two damage mixins do. */
public final class DamageHooks {
    private DamageHooks() {}

    /** Before armor. The container holds the amount NeoForge goes on with. False = no damage. */
    public static boolean hurt(LivingEntity entity, DamageSource source, DamageContainer container) {
        LivingHurtEvent event = new LivingHurtEvent(entity, source, container.getNewDamage());
        if (KTEvents.LIVING_HURT.post(event) || event.getAmount() <= 0.0F) return false;
        container.setNewDamage(event.getAmount());
        return true;
    }

    /** After armor and absorption: what the entity's health is about to lose. */
    public static float damage(LivingEntity entity, DamageSource source, float amount) {
        LivingDamageEvent event = new LivingDamageEvent(entity, source, amount);
        if (KTEvents.LIVING_DAMAGE.post(event)) return 0.0F;
        return Math.max(0.0F, event.getAmount());
    }
}
