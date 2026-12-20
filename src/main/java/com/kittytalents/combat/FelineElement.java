package com.kittytalents.combat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;

public enum FelineElement {
    PHYSICAL,
    FIRE,
    WATER,
    FROST,
    POISON,
    ELECTRIC,
    SHADOW,
    ARCANE,
    NATURE;

    public float getDamageMultiplier(FelineElement target) {
        if (this == PHYSICAL) return 1.0f;
        if (this == FIRE) {
            if (target == NATURE || target == FROST || target == POISON) return 1.5f;
            if (target == FIRE || target == WATER) return 0.75f;
        }
        if (this == WATER) {
            if (target == FIRE) return 1.5f;
            if (target == WATER || target == NATURE) return 0.75f;
        }
        if (this == FROST) {
            if (target == WATER || target == NATURE) return 1.5f;
            if (target == FIRE || target == FROST) return 0.75f;
        }
        if (this == ELECTRIC) {
            if (target == WATER) return 1.5f;
            if (target == NATURE || target == ELECTRIC) return 0.75f;
        }
        if (this == NATURE) {
            if (target == WATER || target == ELECTRIC) return 1.5f;
            if (target == FIRE || target == POISON || target == NATURE) return 0.75f;
        }
        if (this == POISON) {
            if (target == NATURE) return 1.5f;
            if (target == POISON || target == SHADOW) return 0.75f;
        }
        if (this == SHADOW) {
            if (target == ARCANE || target == PHYSICAL) return 1.5f;
            if (target == SHADOW) return 0.75f;
        }
        if (this == ARCANE) {
            if (target == SHADOW || target == PHYSICAL) return 1.5f;
            if (target == ARCANE) return 0.75f;
        }
        return 1.0f;
    }

    public static FelineElement fromDamageSource(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE)) return FIRE;
        if (source.is(DamageTypeTags.IS_FREEZING)) return FROST;
        if (source.is(DamageTypeTags.IS_LIGHTNING)) return ELECTRIC;
        String msgId = source.getMsgId();
        if (msgId != null) {
            if (msgId.contains("magic")) return ARCANE;
            if (msgId.contains("wither") || msgId.contains("shadow")) return SHADOW;
            if (msgId.contains("poison")) return POISON;
            if (msgId.contains("thorns") || msgId.contains("cactus") || msgId.contains("sweetBerry")) return NATURE;
            if (msgId.contains("drown")) return WATER;
        }
        return PHYSICAL;
    }

    public static FelineElement fromEntityType(EntityType<?> type) {
        if (type == net.minecraft.world.entity.EntityTypes.BLAZE || type == net.minecraft.world.entity.EntityTypes.MAGMA_CUBE || type == net.minecraft.world.entity.EntityTypes.GHAST) return FIRE;
        if (type == net.minecraft.world.entity.EntityTypes.STRAY || type == net.minecraft.world.entity.EntityTypes.SNOW_GOLEM || type == net.minecraft.world.entity.EntityTypes.POLAR_BEAR) return FROST;
        if (type == net.minecraft.world.entity.EntityTypes.DROWNED || type == net.minecraft.world.entity.EntityTypes.GUARDIAN || type == net.minecraft.world.entity.EntityTypes.ELDER_GUARDIAN || type == net.minecraft.world.entity.EntityTypes.DOLPHIN || type == net.minecraft.world.entity.EntityTypes.SQUID || type == net.minecraft.world.entity.EntityTypes.GLOW_SQUID) return WATER;
        if (type == net.minecraft.world.entity.EntityTypes.CREEPER) return ELECTRIC;
        if (type == net.minecraft.world.entity.EntityTypes.CAVE_SPIDER || type == net.minecraft.world.entity.EntityTypes.PUFFERFISH) return POISON;
        if (type == net.minecraft.world.entity.EntityTypes.SPIDER || type == net.minecraft.world.entity.EntityTypes.SLIME || type == net.minecraft.world.entity.EntityTypes.SILVERFISH || type == net.minecraft.world.entity.EntityTypes.BEE) return NATURE;
        if (type == net.minecraft.world.entity.EntityTypes.ENDERMAN || type == net.minecraft.world.entity.EntityTypes.ENDERMITE || type == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON || type == net.minecraft.world.entity.EntityTypes.WITHER || type == net.minecraft.world.entity.EntityTypes.WITHER_SKELETON || type == net.minecraft.world.entity.EntityTypes.WARDEN) return SHADOW;
        if (type == net.minecraft.world.entity.EntityTypes.WITCH || type == net.minecraft.world.entity.EntityTypes.ILLUSIONER || type == net.minecraft.world.entity.EntityTypes.EVOKER) return ARCANE;
        return PHYSICAL;
    }
}

