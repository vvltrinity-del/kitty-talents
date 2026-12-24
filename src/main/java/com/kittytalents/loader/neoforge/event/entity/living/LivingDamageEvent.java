package com.kittytalents.loader.neoforge.event.entity.living;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public class LivingDamageEvent extends Event {
    private final LivingEntity entity;
    private final DamageSource source;
    private float newDamage;

    public LivingDamageEvent(LivingEntity entity, DamageSource source, float newDamage) {
        this.entity = entity;
        this.source = source;
        this.newDamage = newDamage;
    }

    public LivingEntity getEntity() { return entity; }

    public DamageSource getSource() { return source; }

    public float getNewDamage() { return newDamage; }

    public void setNewDamage(float newDamage) { this.newDamage = newDamage; }

    /** After armor and effects, before absorption hearts. */
    public static class Pre extends LivingDamageEvent {
        public Pre(LivingEntity entity, DamageSource source, float newDamage) {
            super(entity, source, newDamage);
        }
    }

    /** After the health was taken; the amount no longer changes anything. */
    public static class Post extends LivingDamageEvent {
        public Post(LivingEntity entity, DamageSource source, float newDamage) {
            super(entity, source, newDamage);
        }
    }
}
