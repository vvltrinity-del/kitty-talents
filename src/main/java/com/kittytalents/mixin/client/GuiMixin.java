package com.kittytalents.mixin.client;

import com.kittytalents.loader.neoforge.client.event.RegisterGuiLayersEvent;
import com.kittytalents.loader.neoforge.client.event.RenderGuiLayerEvent;
import com.kittytalents.loader.neoforge.client.gui.VanillaGuiLayers;
import com.kittytalents.loader.neoforge.common.NeoForge;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the mod's HUD between vanilla's layers, so chat and the debug screen stay on top. F1 hides it like the rest. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "renderCrosshair", at = @At("RETURN"))
    private void kt$afterCrosshair(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new RenderGuiLayerEvent.Post(graphics, delta, VanillaGuiLayers.CROSSHAIR));
    }

    @Inject(method = "renderHotbarAndDecorations", at = @At("RETURN"))
    private void kt$afterHotbar(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        for (LayeredDraw.Layer layer : RegisterGuiLayersEvent.LAYERS) layer.render(graphics, delta);
    }
}
