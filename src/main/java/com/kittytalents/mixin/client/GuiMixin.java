package com.kittytalents.mixin.client;

import com.kittytalents.loader.client.event.RegisterGuiOverlaysEvent;
import com.kittytalents.loader.client.event.RenderGuiOverlayEvent;
import com.kittytalents.loader.client.gui.overlay.IGuiOverlay;
import com.kittytalents.loader.client.gui.overlay.VanillaGuiOverlay;
import com.kittytalents.loader.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the mod's HUD between vanilla's parts, so chat and the debug screen stay on top. F1 hides it like the rest. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "renderCrosshair", at = @At("RETURN"))
    private void kt$afterCrosshair(GuiGraphics graphics, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Post(graphics, Minecraft.getInstance().getFrameTime(), VanillaGuiOverlay.CROSSHAIR));
    }

    @Inject(method = "renderHotbar", at = @At("RETURN"))
    private void kt$afterHotbar(float partialTick, GuiGraphics graphics, CallbackInfo ci) {
        for (IGuiOverlay overlay : RegisterGuiOverlaysEvent.OVERLAYS) overlay.render(null, graphics, partialTick, graphics.guiWidth(), graphics.guiHeight());
    }
}
