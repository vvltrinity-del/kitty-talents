package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public class RenderGuiLayerEvent extends Event {
    private final GuiGraphics guiGraphics;
    private final DeltaTracker partialTick;
    private final ResourceLocation name;

    public RenderGuiLayerEvent(GuiGraphics guiGraphics, DeltaTracker partialTick, ResourceLocation name) {
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
        this.name = name;
    }

    public GuiGraphics getGuiGraphics() { return guiGraphics; }

    public DeltaTracker getPartialTick() { return partialTick; }

    public ResourceLocation getName() { return name; }

    /** A HUD layer was drawn. Only posted for the crosshair. */
    public static class Post extends RenderGuiLayerEvent {
        public Post(GuiGraphics guiGraphics, DeltaTracker partialTick, ResourceLocation name) {
            super(guiGraphics, partialTick, name);
        }
    }
}
