package com.kittytalents.mixin.client;

import com.kittytalents.client.gui.PawPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Taps on the paw panel, before vanilla captures the mouse again. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void kt$pawPanel(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (window == minecraft.getWindow().handle() && PawPanel.mouse(info.button(), action != 0)) ci.cancel();
    }
}
