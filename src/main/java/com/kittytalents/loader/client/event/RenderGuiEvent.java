package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class RenderGuiEvent extends Event {
    private final GuiGraphics guiGraphics;
    private final float partialTick;

    public RenderGuiEvent(GuiGraphics guiGraphics, float partialTick) {
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
    }

    public Window getWindow() { return Minecraft.getInstance().getWindow(); }
    public GuiGraphics getGuiGraphics() { return guiGraphics; }
    public float getPartialTick() { return partialTick; }

    /** The whole HUD was drawn. */
    public static class Post extends RenderGuiEvent {
        public Post(GuiGraphics guiGraphics, float partialTick) { super(guiGraphics, partialTick); }
    }
}
