package com.kittytalents.mixin;

import com.kittytalents.platform.event.KTEvents;
import com.kittytalents.platform.event.LivingDamageEvent;
import com.kittytalents.platform.event.LivingHurtEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Player overrides actuallyHurt without calling super: the hurt and damage events again. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
        LivingHurtEvent event = new LivingHurtEvent((Player) (Object) this, source, dmg);
        if (KTEvents.LIVING_HURT.post(event) || event.getAmount() <= 0.0F) return;
        original.call(level, source, event.getAmount());
    }

    @ModifyVariable(method = "actuallyHurt", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"))
    private float kt$damage(float dmg, ServerLevel level, DamageSource source) {
        LivingDamageEvent event = new LivingDamageEvent((Player) (Object) this, source, dmg);
        if (KTEvents.LIVING_DAMAGE.post(event)) return 0.0F;
        return Math.max(0.0F, event.getAmount());
    }
}
