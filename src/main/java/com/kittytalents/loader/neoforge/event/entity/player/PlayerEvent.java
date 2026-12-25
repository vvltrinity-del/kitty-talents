package com.kittytalents.loader.neoforge.event.entity.player;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PlayerEvent extends Event {
    private final Player entity;

    public PlayerEvent(Player entity) {
        this.entity = entity;
    }

    public Player getEntity() { return entity; }

    public static class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player entity) {
            super(entity);
        }
    }

    public static class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player entity) {
            super(entity);
        }
    }

    public static class PlayerRespawnEvent extends PlayerEvent {
        private final boolean endConquered;

        public PlayerRespawnEvent(Player entity, boolean endConquered) {
            super(entity);
            this.endConquered = endConquered;
        }

        /** Not a death: the player left the End through the exit portal. */
        public boolean isEndConquered() { return endConquered; }
    }

    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        private final ResourceKey<Level> from;
        private final ResourceKey<Level> to;

        public PlayerChangedDimensionEvent(Player entity, ResourceKey<Level> from, ResourceKey<Level> to) {
            super(entity);
            this.from = from;
            this.to = to;
        }

        public ResourceKey<Level> getFrom() { return from; }

        public ResourceKey<Level> getTo() { return to; }
    }

    /** The player's client now has the entity: the place to send its extra data. */
    public static class StartTracking extends PlayerEvent {
        private final Entity target;

        public StartTracking(Player entity, Entity target) {
            super(entity);
            this.target = target;
        }

        public Entity getTarget() { return target; }
    }
}
