package com.kittytalents.loader.neoforge.event.level;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;
import com.kittytalents.loader.neoforge.common.util.BlockSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEvent extends Event {
    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState state;

    public BlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
        this.level = level;
        this.pos = pos;
        this.state = state;
    }

    public LevelAccessor getLevel() { return level; }

    public BlockPos getPos() { return pos; }

    public BlockState getState() { return state; }

    public static class BreakEvent extends BlockEvent implements ICancellableEvent {
        private final Player player;

        public BreakEvent(LevelAccessor level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() { return player; }
    }

    public static class EntityPlaceEvent extends BlockEvent implements ICancellableEvent {
        private final BlockState placedAgainst;
        private final Entity entity;

        public EntityPlaceEvent(BlockSnapshot snapshot, BlockState placedAgainst, Entity entity) {
            super(snapshot.level(), snapshot.pos(), snapshot.state());
            this.placedAgainst = placedAgainst;
            this.entity = entity;
        }

        public BlockState getPlacedAgainst() { return placedAgainst; }

        public Entity getEntity() { return entity; }
    }
}
