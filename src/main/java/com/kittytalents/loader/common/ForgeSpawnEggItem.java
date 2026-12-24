package com.kittytalents.loader.common;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

/** A spawn egg for a mod entity. Entities register before items here, so the type is already there. */
public class ForgeSpawnEggItem extends SpawnEggItem {
    public ForgeSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int background, int highlight, Properties properties) {
        super(type.get(), background, highlight, properties);
    }
}
