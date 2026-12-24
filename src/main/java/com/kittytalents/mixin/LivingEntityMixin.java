package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDropsEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingFallEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingKnockBackEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Fires NeoForge's living entity events from the same places in the code. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements LivingHooks.Living {
    @Unique
    private List<ItemEntity> kt$drops;
    @Unique
    private float kt$dealt = -1.0F;

    @Override @Nullable public List<ItemEntity> kt$drops() { return kt$drops; }

    @Override public float kt$dealt() { return kt$dealt; }

    @Override public void kt$setDealt(float dealt) { kt$dealt = dealt; }

    /** After the checks for creative mode, death and fire resistance; before shields and the hurt cooldown. */
    @Inject(method = "hurt", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", ordinal = 0))
    private void kt$incoming(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) LocalFloatRef ref) {
        var event = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent((LivingEntity) (Object) this, source, amount));
        if (event.isCanceled()) cir.setReturnValue(false);
        else ref.set(event.getAmount());
    }

    @ModifyExpressionValue(method = "actuallyHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float kt$damage(float amount, DamageSource source) {
        return LivingHooks.damagePre((LivingEntity) (Object) this, source, amount);
    }

    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(DamageSource source, float amount, Operation<Void> original) {
        LivingHooks.actuallyHurt((LivingEntity) (Object) this, source, () -> original.call(source, amount));
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean kt$fall(float distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        var event = NeoForge.EVENT_BUS.post(new LivingFallEvent((LivingEntity) (Object) this, distance, multiplier));
        return !event.isCanceled() && original.call(event.getDistance(), event.getDamageMultiplier(), source);
    }

    @WrapMethod(method = "knockback")
    private void kt$knockback(double strength, double x, double z, Operation<Void> original) {
        var event = NeoForge.EVENT_BUS.post(new LivingKnockBackEvent((LivingEntity) (Object) this, (float) strength, x, z));
        if (!event.isCanceled()) original.call((double) event.getStrength(), event.getRatioX(), event.getRatioZ());
    }

    @WrapMethod(method = "die")
    private void kt$die(DamageSource source, Operation<Void> original) {
        if (!LivingHooks.death((LivingEntity) (Object) this, source)) original.call(source);
    }

    @WrapMethod(method = "dropAllDeathLoot")
    private void kt$dropLoot(ServerLevel level, DamageSource source, Operation<Void> original) {
        List<ItemEntity> outer = kt$drops, drops = new ArrayList<>();
        kt$drops = drops;
        try {
            original.call(level, source);
        } finally {
            kt$drops = outer;
        }
        if (NeoForge.EVENT_BUS.post(new LivingDropsEvent((LivingEntity) (Object) this, source, drops)).isCanceled()) return;
        for (ItemEntity drop : drops) level.addFreshEntity(drop);
    }
}
