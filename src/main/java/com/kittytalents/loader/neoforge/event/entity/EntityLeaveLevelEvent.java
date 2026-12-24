package com.kittytalents.loader.neoforge.event.entity;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity that left its level. */
public class EntityLeaveLevelEvent extends Event {
    private final Entity entity;
    private final Level level;

    public EntityLeaveLevelEvent(Entity entity, Level level) {
        this.entity = entity;
        this.level = level;
    }

    public Entity getEntity() { return entity; }

    public Level getLevel() { return level; }
}
