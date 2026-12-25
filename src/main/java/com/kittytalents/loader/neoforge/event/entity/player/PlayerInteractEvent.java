package com.kittytalents.loader.neoforge.event.entity.player;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PlayerInteractEvent extends Event {
    private final Player entity;

    public PlayerInteractEvent(Player entity) {
        this.entity = entity;
    }

    public Player getEntity() { return entity; }

    public Level getLevel() { return entity.level(); }

    /** A player using the item in its hand, on both sides. */
    public static class RightClickItem extends PlayerInteractEvent implements ICancellableEvent {
        public RightClickItem(Player entity) { super(entity); }
    }

    /** A player using a block, on both sides. */
    public static class RightClickBlock extends PlayerInteractEvent implements ICancellableEvent {
        public RightClickBlock(Player entity) { super(entity); }
    }

    /** A player starting to hit a block, on both sides. */
    public static class LeftClickBlock extends PlayerInteractEvent implements ICancellableEvent {
        public LeftClickBlock(Player entity) { super(entity); }
    }

    /** A player right-clicking an entity, on both sides. Canceled: the entity isn't used and the result is returned. */
    public static class EntityInteract extends PlayerInteractEvent implements ICancellableEvent {
        private final InteractionHand hand;
        private final Entity target;
        private InteractionResult cancellationResult;

        public EntityInteract(Player entity, InteractionHand hand, Entity target, InteractionResult cancellationResult) {
            super(entity);
            this.hand = hand;
            this.target = target;
            this.cancellationResult = cancellationResult;
        }

        public InteractionHand getHand() { return hand; }

        public Entity getTarget() { return target; }

        public InteractionResult getCancellationResult() { return cancellationResult; }

        public void setCancellationResult(InteractionResult cancellationResult) { this.cancellationResult = cancellationResult; }
    }
}
