package com.kittytalents.platform.event;

import net.minecraft.world.entity.LivingEntity;

public class LivingEvent {
    private final LivingEntity entity;

    public LivingEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public LivingEntity getEntity() { return entity; }

    /** Start of every LivingEntity tick, on both sides. */
    public static class LivingTickEvent extends LivingEvent {
        public LivingTickEvent(LivingEntity entity) {
            super(entity);
        }
    }
}
