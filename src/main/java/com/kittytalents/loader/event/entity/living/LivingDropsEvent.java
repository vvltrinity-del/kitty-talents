package com.kittytalents.loader.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.Collection;

/** What a dying entity drops, before it is in the world. */
public class LivingDropsEvent extends LivingEvent {
    private final DamageSource source;
    private final Collection<ItemEntity> drops;

    public LivingDropsEvent(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops) {
        super(entity);
        this.source = source;
        this.drops = drops;
    }

    public DamageSource getSource() { return source; }

    public Collection<ItemEntity> getDrops() { return drops; }
}
