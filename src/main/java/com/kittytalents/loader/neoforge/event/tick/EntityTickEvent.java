package com.kittytalents.loader.neoforge.event.tick;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;
import net.minecraft.world.entity.Entity;

public class EntityTickEvent extends Event {
    private final Entity entity;

    public EntityTickEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() { return entity; }

    /** Before an entity ticks. Canceling skips the tick. */
    public static class Pre extends EntityTickEvent implements ICancellableEvent {
        public Pre(Entity entity) {
            super(entity);
        }
    }
}
