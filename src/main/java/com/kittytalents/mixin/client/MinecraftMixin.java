package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.InputEvent;
import com.kittytalents.loader.neoforge.client.event.RenderFrameEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    public LocalPlayer player;
    @Shadow
    @Final
    private DeltaTracker.Timer timer;

    /** Posts the attack or use key; true when it was canceled (and swings the arm if a listener still wants that). */
    @Unique
    private boolean kt$keyCanceled(boolean attack, InteractionHand hand) {
        var event = NeoForge.EVENT_BUS.post(new InputEvent.InteractionKeyMappingTriggered(attack, true));
        if (!event.isCanceled()) return false;
        if (event.getSwingHand()) player.swing(hand);
        return true;
    }

    @Inject(method = "startAttack", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getType()Lnet/minecraft/world/phys/HitResult$Type;", ordinal = 0))
    private void kt$attack(CallbackInfoReturnable<Boolean> cir) {
        if (kt$keyCanceled(true, InteractionHand.MAIN_HAND)) cir.setReturnValue(false);
    }

    /** Holding the attack key on a block. */
    @Inject(method = "continueAttack", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/BlockHitResult;getDirection()Lnet/minecraft/core/Direction;"))
    private void kt$keepAttacking(boolean held, CallbackInfo ci) {
        if (kt$keyCanceled(true, InteractionHand.MAIN_HAND)) ci.cancel();
    }

    @Inject(method = "startUseItem", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private void kt$use(CallbackInfo ci, @Local InteractionHand hand) {
        if (kt$keyCanceled(false, hand)) ci.cancel();
    }

    @Inject(method = "runTick", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
    private void kt$frame(boolean renderLevel, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new RenderFrameEvent.Post(timer));
    }
}
