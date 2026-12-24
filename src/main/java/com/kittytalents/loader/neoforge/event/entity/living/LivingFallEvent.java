package com.kittytalents.loader.neoforge.event.entity.living;

import com.kittytalents.loader.bus.api.ICancellableEvent;
import net.minecraft.world.entity.LivingEntity;

/** An entity landing. Canceling means no fall damage. */
public class LivingFallEvent extends LivingEvent implements ICancellableEvent {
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
