package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.living.LivingDropsEvent;
import com.kittytalents.loader.event.entity.living.LivingFallEvent;
import com.kittytalents.loader.event.entity.living.LivingAttackEvent;
import com.kittytalents.loader.event.entity.living.LivingEvent;
import com.kittytalents.loader.event.entity.living.LivingKnockBackEvent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Fires Forge's living entity events from the same places in the code. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements LivingHooks.Living {
    @Unique
    private List<ItemEntity> kt$drops;
    @Override @Nullable public List<ItemEntity> kt$drops() { return kt$drops; }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void kt$tick(CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingTickEvent((LivingEntity) (Object) this))) ci.cancel();
    }

    /** Players have their own hurt method, which posts this before its own checks. */
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void kt$attack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player) && MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(self, source, amount))) cir.setReturnValue(false);
    }

    /** Past the invulnerability check, before armor. */
    @ModifyExpressionValue(method = "actuallyHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean kt$hurt(boolean invulnerable, DamageSource source, float amount, @Local(argsOnly = true) LocalFloatRef ref) {
        if (invulnerable) return true;
        // Here and not at the armor call: by then the old amount is already on the stack, and a change would be lost.
        ref.set(LivingHooks.hurt((LivingEntity) (Object) this, source, ref.get()));
        return ref.get() <= 0.0F;
    }

    /** Past armor, effects and absorption hearts, before the health is taken. Not posted when absorption took it all. */
    @Inject(method = "actuallyHurt", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"))
    private void kt$damage(DamageSource source, float amount, CallbackInfo ci, @Local(argsOnly = true) LocalFloatRef ref) {
        float left = LivingHooks.damage((LivingEntity) (Object) this, source, ref.get());
        if (left <= 0.0F) ci.cancel();
        else ref.set(left);
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean kt$fall(float distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        var event = MinecraftForge.EVENT_BUS.fire(new LivingFallEvent((LivingEntity) (Object) this, distance, multiplier));
        return !event.isCanceled() && original.call(event.getDistance(), event.getDamageMultiplier(), source);
    }

    @WrapMethod(method = "knockback")
    private void kt$knockback(double strength, double x, double z, Operation<Void> original) {
        var event = MinecraftForge.EVENT_BUS.fire(new LivingKnockBackEvent((LivingEntity) (Object) this, (float) strength, x, z));
        if (!event.isCanceled()) original.call((double) event.getStrength(), event.getRatioX(), event.getRatioZ());
    }

    @WrapMethod(method = "die")
    private void kt$die(DamageSource source, Operation<Void> original) {
        if (!LivingHooks.death((LivingEntity) (Object) this, source)) original.call(source);
    }

    @WrapMethod(method = "dropAllDeathLoot")
    private void kt$dropLoot(DamageSource source, Operation<Void> original) {
        List<ItemEntity> outer = kt$drops, drops = new ArrayList<>();
        kt$drops = drops;
        try {
            original.call(source);
        } finally {
            kt$drops = outer;
        }
        if (MinecraftForge.EVENT_BUS.post(new LivingDropsEvent((LivingEntity) (Object) this, source, drops))) return;
        for (ItemEntity drop : drops) drop.level().addFreshEntity(drop);
    }
}
