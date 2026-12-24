package com.kittytalents.loader.event.entity.living;

import com.kittytalents.loader.eventbus.api.Cancelable;
import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.world.entity.LivingEntity;

public class LivingEvent extends Event {
    private final LivingEntity entity;

    public LivingEvent(LivingEntity entity) { this.entity = entity; }

    public LivingEntity getEntity() { return entity; }

    /** Before a living entity ticks. Canceling skips the tick. */
    @Cancelable
    public static class LivingTickEvent extends LivingEvent {
        public LivingTickEvent(LivingEntity entity) { super(entity); }
    }
}
