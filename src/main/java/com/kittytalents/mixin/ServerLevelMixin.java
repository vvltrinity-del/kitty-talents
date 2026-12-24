package com.kittytalents.mixin;

import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.level.LevelEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "save", at = @At("TAIL"))
    private void kt$saved(ProgressListener progress, boolean flush, boolean skipSave, CallbackInfo ci) {
        if (!skipSave) MinecraftForge.EVENT_BUS.fire(new LevelEvent.Save((ServerLevel) (Object) this));
    }
}
