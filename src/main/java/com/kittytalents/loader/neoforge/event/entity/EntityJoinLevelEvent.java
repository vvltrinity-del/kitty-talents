package com.kittytalents.loader.neoforge.event.entity;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity about to be added to a level: spawned, or loaded with its chunk. Canceling keeps it out. */
public class EntityJoinLevelEvent extends Event implements ICancellableEvent {
    private final Entity entity;
    private final Level level;
    private final boolean loadedFromDisk;

    public EntityJoinLevelEvent(Entity entity, Level level, boolean loadedFromDisk) {
        this.entity = entity;
        this.level = level;
        this.loadedFromDisk = loadedFromDisk;
    }

    public Entity getEntity() { return entity; }

    public Level getLevel() { return level; }

    public boolean loadedFromDisk() { return loadedFromDisk; }
}
