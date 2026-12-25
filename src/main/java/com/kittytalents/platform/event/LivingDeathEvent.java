package com.kittytalents.platform.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** An entity about to die. Cancel = it does not die (the canceller must leave it alive, e.g. with health). */
public class LivingDeathEvent {
    private final LivingEntity entity;
    private final DamageSource source;

    public LivingDeathEvent(LivingEntity entity, DamageSource source) {
        this.entity = entity;
        this.source = source;
    }

    public LivingEntity getEntity() { return entity; }
    public DamageSource getSource() { return source; }
}
