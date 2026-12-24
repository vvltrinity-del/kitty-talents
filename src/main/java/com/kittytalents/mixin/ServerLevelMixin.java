package com.kittytalents.mixin;

import com.kittytalents.loader.LivingHooks;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.level.LevelEvent;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @WrapWithCondition(method = "tickNonPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
    private boolean kt$tick(Entity entity) {
        return LivingHooks.tick(entity);
    }

    @Inject(method = "save", at = @At("TAIL"))
    private void kt$saved(ProgressListener progress, boolean flush, boolean skipSave, CallbackInfo ci) {
        if (!skipSave) NeoForge.EVENT_BUS.post(new LevelEvent.Save((ServerLevel) (Object) this));
    }
}
