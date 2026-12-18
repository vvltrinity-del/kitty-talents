package com.kittytalents.platform.event;

import net.minecraft.world.entity.LivingEntity;

/** An entity landing. Distance and damage multiplier can be changed; cancel = no fall damage. */
public class LivingFallEvent {
    private final LivingEntity entity;
    private double distance;
    private float damageMultiplier;

    public LivingFallEvent(LivingEntity entity, double distance, float damageMultiplier) {
        this.entity = entity;
        this.distance = distance;
        this.damageMultiplier = damageMultiplier;
    }

    public LivingEntity getEntity() { return entity; }
    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }
    public float getDamageMultiplier() { return damageMultiplier; }
    public void setDamageMultiplier(float m) { this.damageMultiplier = m; }
}
