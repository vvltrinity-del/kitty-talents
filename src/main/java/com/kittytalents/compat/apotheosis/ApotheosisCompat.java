package com.kittytalents.compat.apotheosis;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;

public class ApotheosisCompat {
    private static Boolean loaded = null;

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = com.kittytalents.platform.Platform.isModLoaded("apotheosis") || com.kittytalents.platform.Platform.isModLoaded("attributeslib");
        }
        return loaded;
    }

    private static final String[] ATTRIBUTES = new String[] {
            "crit_chance",
            "crit_damage",
            "cold_damage",
            "fire_damage",
            "life_steal",
            "armor_pierce",
            "armor_shred",
            "dodge_chance",
            "overheal",
            "healing_received"
    };

    /**
     * The attributes are all a cat needs: Apothic Attributes applies crits, fire and cold damage, life steal, armor pierce
     * and dodge to every living attacker itself. (Doing it here as well counted everything twice.)
     */
    public static void registerAttributes(AttributeSupplier.Builder builder) {
        if (!isLoaded()) return;
        for (String name : ATTRIBUTES) {
            var attr = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("attributeslib", name)).orElse(null);
            if (attr != null) {
                double base = "crit_damage".equals(name) ? 1.5D : 0.0D;
                builder.add(attr, base);
            }
        }
    }

    public static double getAttributeValue(TalentedCat cat, String attributeName) {
        if (!isLoaded()) return 0.0D;
        var attr = net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("attributeslib", attributeName)).orElse(null);
        if (attr != null && cat.getAttributes().hasAttribute(attr)) {
            return cat.getAttributeValue(attr);
        }
        return 0.0D;
    }
}
