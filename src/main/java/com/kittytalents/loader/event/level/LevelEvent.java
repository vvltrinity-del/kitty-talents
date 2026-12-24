package com.kittytalents.loader.event.level;

import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.world.level.LevelAccessor;

public class LevelEvent extends Event {
    private final LevelAccessor level;

    public LevelEvent(LevelAccessor level) {
        this.level = level;
    }

    public LevelAccessor getLevel() { return level; }

    /** A server level was saved. */
    public static class Save extends LevelEvent {
        public Save(LevelAccessor level) {
            super(level);
        }
    }
}
