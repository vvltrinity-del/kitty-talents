package com.kittytalents.loader.neoforge.event.entity;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

public class RegisterSpawnPlacementsEvent extends Event {
    public enum Operation { AND, OR, REPLACE }

    public <T extends Mob> void register(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap,
                                         SpawnPlacements.SpawnPredicate<T> predicate, Operation operation) {
        SpawnPlacements.register(type, placement, heightmap, predicate);
    }
}
