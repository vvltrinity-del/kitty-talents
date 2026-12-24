package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerInteractEvent;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerWakeUpEvent;
import com.kittytalents.loader.neoforge.event.tick.PlayerTickEvent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
    /** Player#actuallyHurt doesn't call LivingEntity's: the damage events again. */
    @ModifyExpressionValue(method = "actuallyHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float kt$damage(float amount, DamageSource source) {
        return LivingHooks.damagePre((Player) (Object) this, source, amount);
    }

    @WrapMethod(method = "actuallyHurt")
    private void kt$hurt(DamageSource source, float amount, Operation<Void> original) {
        LivingHooks.actuallyHurt((Player) (Object) this, source, () -> original.call(source, amount));
    }

    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void kt$wakeUp(boolean wakeImmediately, boolean updateLevel, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent((Player) (Object) this, wakeImmediately, updateLevel));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void kt$tick(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post((Player) (Object) this));
    }

    /** Past the spectator check, before the entity or the held item reacts. */
    @Inject(method = "interactOn", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;", ordinal = 0))
    private void kt$interact(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract((Player) (Object) this, hand, target, InteractionResult.PASS));
        if (event.isCanceled()) cir.setReturnValue(event.getCancellationResult());
    }
}
