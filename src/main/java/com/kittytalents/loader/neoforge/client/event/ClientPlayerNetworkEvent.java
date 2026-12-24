package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;

public abstract class ClientPlayerNetworkEvent extends Event {
    /** The client left a world or server. */
    public static class LoggingOut extends ClientPlayerNetworkEvent {
    }
}
