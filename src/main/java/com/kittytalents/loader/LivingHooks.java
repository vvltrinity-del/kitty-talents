package com.kittytalents.loader;

import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.living.LivingDamageEvent;
import com.kittytalents.loader.event.entity.living.LivingDeathEvent;
import com.kittytalents.loader.event.entity.living.LivingHurtEvent;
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
    }

    /** Damage left before armor; 0 or less stops the hit. */
    public static float hurt(LivingEntity entity, DamageSource source, float amount) {
        var event = new LivingHurtEvent(entity, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0.0F : event.getAmount();
    }

    /** Damage left of what is about to come off the entity's health; 0 or less takes nothing. */
    public static float damage(LivingEntity entity, DamageSource source, float amount) {
        var event = new LivingDamageEvent(entity, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0.0F : event.getAmount();
    }

    /** True when something stopped the death. */
    public static boolean death(LivingEntity entity, DamageSource source) {
        return MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(entity, source));
    }

    /** Puts a death drop in its owner's list; false when the owner isn't dropping its death loot. */
    public static boolean capture(Entity owner, Entity drop) {
        if (!(owner instanceof Living living) || !(drop instanceof ItemEntity item)) return false;
        List<ItemEntity> drops = living.kt$drops();
        return drops != null && drops.add(item);
    }
}
