package com.kittytalents.platform.event;

import net.minecraft.world.entity.LivingEntity;

/** An entity being knocked back. Cancel = no knockback. */
public class LivingKnockBackEvent {
    private final LivingEntity entity;
    private double strength;
    private final double ratioX;
    private final double ratioZ;

    public LivingKnockBackEvent(LivingEntity entity, double strength, double ratioX, double ratioZ) {
        this.entity = entity;
        this.strength = strength;
        this.ratioX = ratioX;
        this.ratioZ = ratioZ;
    }

    public LivingEntity getEntity() { return entity; }
    public double getStrength() { return strength; }
    public void setStrength(double strength) { this.strength = strength; }
    public double getRatioX() { return ratioX; }
    public double getRatioZ() { return ratioZ; }
}
