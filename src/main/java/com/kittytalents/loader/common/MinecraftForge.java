package com.kittytalents.loader.common;

import com.kittytalents.loader.eventbus.EventBus;

public final class MinecraftForge {
    private MinecraftForge() {}

    /** The game's events. */
    public static final EventBus EVENT_BUS = new EventBus();
    /** Startup events (registration), posted once by the Fabric entry points. */
    public static final EventBus MOD_BUS = new EventBus();
}
