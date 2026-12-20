package com.kittytalents.mixin;

import com.kittytalents.platform.event.KTEvents;
import com.kittytalents.platform.KTDropCapture;
import com.kittytalents.platform.event.LivingAttackEvent;
import com.kittytalents.platform.event.LivingDamageEvent;
import com.kittytalents.platform.event.LivingDeathEvent;
import com.kittytalents.platform.event.LivingDropsEvent;
import com.kittytalents.platform.event.LivingEvent;
import com.kittytalents.platform.event.LivingFallEvent;
import com.kittytalents.platform.event.LivingHurtEvent;
import com.kittytalents.platform.event.LivingKnockBackEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Fires the living-entity events the Forge build got from Forge (attack, hurt, damage, fall, knockback, death, drops, tick). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements KTDropCapture {
    @Shadow
    protected boolean dead;

    @Unique
    private @Nullable List<ItemEntity> kt$drops;

    @Override
    public @Nullable List<ItemEntity> kt$capturedDrops() {
        return kt$drops;
    }

    @Unique
    private LivingEntity kt$self() {
        return (LivingEntity) (Object) this;
    }

    @WrapMethod(method = "hurtServer")
    private boolean kt$attack(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
        if (KTEvents.LIVING_ATTACK.post(new LivingAttackEvent(kt$self(), source, damage))) return false;
        return original.call(level, source, damage);
    }

    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(ServerLevel level, DamageSource source, float dmg, Operation<Void> original) {
        LivingHurtEvent event = new LivingHurtEvent(kt$self(), source, dmg);
        if (KTEvents.LIVING_HURT.post(event) || event.getAmount() <= 0.0F) return;
        original.call(level, source, event.getAmount());
    }

    @ModifyVariable(method = "actuallyHurt", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"))
    private float kt$damage(float dmg, ServerLevel level, DamageSource source) {
        LivingDamageEvent event = new LivingDamageEvent(kt$self(), source, dmg);
        if (KTEvents.LIVING_DAMAGE.post(event)) return 0.0F;
        return Math.max(0.0F, event.getAmount());
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean kt$fall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
        LivingFallEvent event = new LivingFallEvent(kt$self(), distance, multiplier);
        if (KTEvents.LIVING_FALL.post(event)) return false;
        return original.call(event.getDistance(), event.getDamageMultiplier(), source);
    }

    @WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
    private void kt$knockback(double power, double xd, double zd, DamageSource source, float damage, boolean fromEffect,
                              Operation<Void> original) {
        LivingKnockBackEvent event = new LivingKnockBackEvent(kt$self(), power, xd, zd);
        if (KTEvents.LIVING_KNOCKBACK.post(event)) return;
        original.call(event.getStrength(), xd, zd, source, damage, fromEffect);
    }

    @WrapMethod(method = "die")
    private void kt$die(DamageSource source, Operation<Void> original) {
        LivingEntity self = kt$self();
        if (!self.isRemoved() && !this.dead && KTEvents.LIVING_DEATH.post(new LivingDeathEvent(self, source))) return;
        original.call(source);
    }

    @WrapMethod(method = "dropAllDeathLoot")
    private void kt$drops(ServerLevel level, DamageSource source, Operation<Void> original) {
        List<ItemEntity> outer = kt$drops;
        List<ItemEntity> drops = new ArrayList<>();
        kt$drops = drops;
        try {
            original.call(level, source);
        } finally {
            kt$drops = outer;
        }
        if (KTEvents.LIVING_DROPS.post(new LivingDropsEvent(kt$self(), source, drops))) return;
        for (ItemEntity drop : drops) level.addFreshEntity(drop);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void kt$tick(CallbackInfo ci) {
        KTEvents.LIVING_TICK.post(new LivingEvent.LivingTickEvent(kt$self()));
    }
}
