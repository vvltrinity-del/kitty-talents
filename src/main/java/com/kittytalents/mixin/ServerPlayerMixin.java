package com.kittytalents.mixin;

import com.kittytalents.platform.event.KTEvents;
import com.kittytalents.platform.event.LivingDeathEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ServerPlayer#die does not call LivingEntity#die: the death event again. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @WrapMethod(method = "die")
    private void kt$die(DamageSource source, Operation<Void> original) {
        if (KTEvents.LIVING_DEATH.post(new LivingDeathEvent((ServerPlayer) (Object) this, source))) return;
        original.call(source);
    }

    /** Forge's PlayerWakeUpEvent (morning gifts): fired with stopSleepInBed's arguments, before the player gets up. */
    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void kt$wakeUp(boolean forcefulWakeUp, boolean updateLevelList, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.isSleeping()) com.kittytalents.event.ForgeEvents.onPlayerWakeUp(self, forcefulWakeUp, updateLevelList);
    }
}
