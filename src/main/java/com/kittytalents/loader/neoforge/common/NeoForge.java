package com.kittytalents.loader.neoforge.common;

import com.kittytalents.loader.bus.EventBus;

public final class NeoForge {
    private NeoForge() {}

    /** The game's events. */
    public static final EventBus EVENT_BUS = new EventBus();
    /** Startup events (registration), posted once by the Fabric entry points. */
    public static final EventBus MOD_BUS = new EventBus();
}
