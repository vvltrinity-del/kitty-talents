package com.kittytalents.mixin;

import com.kittytalents.platform.event.DamageHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Player overrides actuallyHurt without calling super: the hurt and damage events again. */
@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {
    private PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
        if (DamageHooks.hurt(this, source, this.damageContainers.peek())) original.call(level, source, dmg);
    }

    @ModifyVariable(method = "actuallyHurt", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"))
    private float kt$damage(float dmg, ServerLevel level, DamageSource source) {
        return DamageHooks.damage(this, source, dmg);
    }
}
