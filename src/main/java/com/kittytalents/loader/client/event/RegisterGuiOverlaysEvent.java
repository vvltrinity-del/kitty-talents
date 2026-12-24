package com.kittytalents.loader.client.event;

import com.kittytalents.loader.client.gui.overlay.IGuiOverlay;
import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class RegisterGuiOverlaysEvent extends Event {
    /** Drawn right after the hotbar, under chat (GuiMixin). */
    public static final List<IGuiOverlay> OVERLAYS = new ArrayList<>();

    public void registerAbove(ResourceLocation other, String id, IGuiOverlay overlay) { OVERLAYS.add(overlay); }
}
