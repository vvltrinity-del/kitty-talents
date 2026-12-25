package com.kittytalents.ability;

import com.kittytalents.combat.FelineElement;
import com.kittytalents.combat.FelineStatusEffects;
import com.kittytalents.combat.FelineStatusType;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Shadow Strike active skill (R4).
 * Ambush teleport behind an enemy dealing burst shadow damage and inflicting Vulnerable.
 */
public class ShadowStrikeAbility extends CatAbility {
    private static final com.kittytalents.core.tuning.Tuning.Key DAMAGE =
            com.kittytalents.core.tuning.Tuning.ability("shadow_strike", "damage_mult", 1.76, "Damage x attack");

    private static final com.kittytalents.core.tuning.Tuning.Key RANGE =
            com.kittytalents.core.tuning.Tuning.ability("shadow_strike", "range", 12.0, "Range");

    public ShadowStrikeAbility() {
        super("shadow_strike", "Shadow Strike", "Steps through the shadows to strike an enemy from behind, dealing burst damage and inflicting Vulnerable.",
                35, 100, FelineElement.SHADOW, Category.SKILL);
    }

    @Override
    public float getAiPriority(TalentedCat cat) {
        if (cat.getTarget() != null && cat.distanceToSqr(cat.getTarget()) < 64.0D) return 1.8f;
        return 0.0f;
    }

    @Override
    protected boolean execute(TalentedCat cat, Player player) {
        LivingEntity target = AbilityTargets.target(cat, RANGE.get());
        net.minecraft.world.phys.Vec3 spot = target == null ? null : ArcaneBlinkAbility.behind(cat, target);
        if (spot != null) {
            cat.teleportTo(spot.x, spot.y, spot.z);
            cat.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());

            cat.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.2F);
            cat.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.4F);

            float dmg = (float) cat.getAttributeValue(Attributes.ATTACK_DAMAGE) * DAMAGE.f();
            target.hurt(com.kittytalents.combat.CatDamage.ability(cat, net.minecraft.world.damagesource.DamageTypes.MAGIC), dmg);

            FelineStatusEffects.applyStatus(target, FelineStatusType.VULNERABLE, 2, 120);
            FelineStatusEffects.applyElementStatus(target, FelineElement.SHADOW, 1, 100, cat);

            if (cat.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 0.5D, target.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.05D);
            }
            return true;
        }
        return false;
    }
}
