package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.entity.player.PlayerInteractEvent;
import com.kittytalents.loader.event.entity.player.PlayerWakeUpEvent;
import com.kittytalents.loader.event.TickEvent;
import com.kittytalents.loader.event.entity.living.LivingAttackEvent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /** Before the checks for creative mode and difficulty. */
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void kt$attack(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (MinecraftForge.EVENT_BUS.post(new LivingAttackEvent((Player) (Object) this, source, amount))) cir.setReturnValue(false);
    }

    /** Player#actuallyHurt doesn't call LivingEntity's: the damage events again. */
    @ModifyExpressionValue(method = "actuallyHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean kt$hurt(boolean invulnerable, DamageSource source, float amount, @Local(argsOnly = true) LocalFloatRef ref) {
        if (invulnerable) return true;
        // Here and not at the armor call: by then the old amount is already on the stack, and a change would be lost.
        ref.set(LivingHooks.hurt((Player) (Object) this, source, ref.get()));
        return ref.get() <= 0.0F;
    }

    @Inject(method = "actuallyHurt", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;getFoodExhaustion()F"))
    private void kt$damage(DamageSource source, float amount, CallbackInfo ci, @Local(argsOnly = true) LocalFloatRef ref) {
        float left = LivingHooks.damage((Player) (Object) this, source, ref.get());
        if (left <= 0.0F) ci.cancel();
        else ref.set(left);
    }

    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void kt$wakeUp(boolean wakeImmediately, boolean updateLevel, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.fire(new PlayerWakeUpEvent((Player) (Object) this, wakeImmediately, updateLevel));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void kt$tick(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.fire(new TickEvent.PlayerTickEvent((Player) (Object) this, TickEvent.Phase.END));
    }

    /** Past the spectator check, before the entity or the held item reacts. */
    @Inject(method = "interactOn", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;", ordinal = 0))
    private void kt$interact(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var event = MinecraftForge.EVENT_BUS.fire(new PlayerInteractEvent.EntityInteract((Player) (Object) this, hand, target, InteractionResult.PASS));
        if (event.isCanceled()) cir.setReturnValue(event.getCancellationResult());
    }
}
