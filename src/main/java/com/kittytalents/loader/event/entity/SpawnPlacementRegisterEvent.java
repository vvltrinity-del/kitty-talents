package com.kittytalents.loader.event.entity;

import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

public class SpawnPlacementRegisterEvent extends Event {
    public enum Operation { AND, OR, REPLACE }

    /** The mod only registers its own entities, which have no earlier rule to combine with. */
    public <T extends Mob> void register(EntityType<T> type, SpawnPlacements.Type placement, Heightmap.Types heightmap,
                                         SpawnPlacements.SpawnPredicate<T> predicate, Operation operation) {
        SpawnPlacements.register(type, placement, heightmap, predicate);
    }
}
