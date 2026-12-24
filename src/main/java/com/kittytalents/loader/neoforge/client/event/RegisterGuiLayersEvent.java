package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class RegisterGuiLayersEvent extends Event {
    /** Drawn right after the hotbar and hearts, under chat (GuiMixin). */
    public static final List<LayeredDraw.Layer> LAYERS = new ArrayList<>();

    public void registerAbove(ResourceLocation other, ResourceLocation id, LayeredDraw.Layer layer) { LAYERS.add(layer); }
}
