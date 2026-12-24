package com.kittytalents.loader.neoforge.event.entity.living;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.entity.LivingEntity;

public class LivingEvent extends Event {
    private final LivingEntity entity;

    public LivingEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public LivingEntity getEntity() { return entity; }
}
