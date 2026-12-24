package com.kittytalents.loader.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

/** An entity landing. Canceling means no fall damage. */
public class LivingFallEvent extends LivingEvent {
    private float distance;
    private float damageMultiplier;

    public LivingFallEvent(LivingEntity entity, float distance, float damageMultiplier) {
        super(entity);
        this.distance = distance;
        this.damageMultiplier = damageMultiplier;
    }

    public float getDistance() { return distance; }

    public void setDistance(float distance) { this.distance = distance; }

    public float getDamageMultiplier() { return damageMultiplier; }

    public void setDamageMultiplier(float damageMultiplier) { this.damageMultiplier = damageMultiplier; }
}
