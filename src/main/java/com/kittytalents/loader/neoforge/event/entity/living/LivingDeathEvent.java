package com.kittytalents.loader.neoforge.event.entity.living;

import com.kittytalents.loader.bus.api.ICancellableEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** An entity about to die. Canceling stops it; the canceller must leave it with health. */
public class LivingDeathEvent extends LivingEvent implements ICancellableEvent {
    private final DamageSource source;

    public LivingDeathEvent(LivingEntity entity, DamageSource source) {
        super(entity);
        this.source = source;
    }

    public DamageSource getSource() { return source; }
}
