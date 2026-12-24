package com.kittytalents.loader.neoforge.event.tick;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.level.Level;

public class LevelTickEvent extends Event {
    private final Level level;

    public LevelTickEvent(Level level) {
        this.level = level;
    }

    public Level getLevel() { return level; }

    public static class Post extends LevelTickEvent {
        public Post(Level level) {
            super(level);
        }
    }
}
