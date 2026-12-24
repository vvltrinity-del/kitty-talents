package com.kittytalents.loader;

import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDeathEvent;
import com.kittytalents.loader.neoforge.event.tick.EntityTickEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

import javax.annotation.Nullable;
import java.util.List;

/** What the entity mixins share. */
public final class LivingHooks {
    private LivingHooks() {}

    /** Added to LivingEntity by a mixin. */
    public interface Living {
        /** The drop list while the entity drops its death loot, else null. */
        @Nullable List<ItemEntity> kt$drops();

        /** Health the running hit will take, or -1 when no hit got past armor. */
        float kt$dealt();

        void kt$setDealt(float dealt);
    }

    /** The damage after armor and effects; returns what is left of it. */
    public static float damagePre(LivingEntity entity, DamageSource source, float amount) {
        float left = Math.max(0.0F, NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(entity, source, amount)).getNewDamage());
        ((Living) entity).kt$setDealt(Math.max(0.0F, left - entity.getAbsorptionAmount()));
        return left;
    }

    /** Runs actuallyHurt and reports what it dealt. Hits can nest: a handler may hurt the same entity again. */
    public static void actuallyHurt(LivingEntity entity, DamageSource source, Runnable original) {
        Living living = (Living) entity;
        float outer = living.kt$dealt(), dealt;
        living.kt$setDealt(-1.0F);
        try {
            original.run();
        } finally {
            dealt = living.kt$dealt();
            living.kt$setDealt(outer);
        }
        if (dealt >= 0.0F) NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(entity, source, dealt));
    }

    /** True when something stopped the death. */
    public static boolean death(LivingEntity entity, DamageSource source) {
        return NeoForge.EVENT_BUS.post(new LivingDeathEvent(entity, source)).isCanceled();
    }

    /** Whether the entity's tick should run. */
    public static boolean tick(Entity entity) {
        return !NeoForge.EVENT_BUS.hasListeners(EntityTickEvent.Pre.class)
                || !NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(entity)).isCanceled();
    }

    /** Puts a death drop in its owner's list; false when the owner isn't dropping its death loot. */
    public static boolean capture(Entity owner, Entity drop) {
        if (!(owner instanceof Living living) || !(drop instanceof ItemEntity item)) return false;
        List<ItemEntity> drops = living.kt$drops();
        return drops != null && drops.add(item);
    }
}
