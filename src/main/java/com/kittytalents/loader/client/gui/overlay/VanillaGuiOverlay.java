package com.kittytalents.loader.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;

public enum VanillaGuiOverlay {
    HOTBAR("hotbar"), CROSSHAIR("crosshair");

    private final ResourceLocation id;

    VanillaGuiOverlay(String id) { this.id = new ResourceLocation(id); }

    public ResourceLocation id() { return id; }
}
