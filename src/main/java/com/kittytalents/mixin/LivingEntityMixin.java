package com.kittytalents.mixin;

import com.kittytalents.platform.event.DamageHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Stack;

/**
 * The mod's hurt event (a hit that got past the hurt cooldown, before armor) and damage event (after armor and
 * absorption). NeoForge has no event at either point. {@link PlayerMixin} does the same for players.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected Stack<DamageContainer> damageContainers;

    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
        if (DamageHooks.hurt((LivingEntity) (Object) this, source, this.damageContainers.peek())) original.call(level, source, dmg);
    }

    @ModifyVariable(method = "actuallyHurt", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"))
    private float kt$damage(float dmg, ServerLevel level, DamageSource source) {
        return DamageHooks.damage((LivingEntity) (Object) this, source, dmg);
    }
}
