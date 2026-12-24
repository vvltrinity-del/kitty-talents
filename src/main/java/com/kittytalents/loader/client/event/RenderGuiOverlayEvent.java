package com.kittytalents.loader.client.event;

import com.kittytalents.loader.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.client.gui.GuiGraphics;

public class RenderGuiOverlayEvent extends RenderGuiEvent {
    private final VanillaGuiOverlay overlay;

    public RenderGuiOverlayEvent(GuiGraphics guiGraphics, float partialTick, VanillaGuiOverlay overlay) {
        super(guiGraphics, partialTick);
        this.overlay = overlay;
    }

    public VanillaGuiOverlay getOverlay() { return overlay; }

    /** A part of the HUD was drawn. Only posted for the crosshair. */
    public static class Post extends RenderGuiOverlayEvent {
        public Post(GuiGraphics guiGraphics, float partialTick, VanillaGuiOverlay overlay) { super(guiGraphics, partialTick, overlay); }
    }
}
