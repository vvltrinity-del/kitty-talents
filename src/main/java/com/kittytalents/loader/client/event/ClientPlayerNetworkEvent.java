package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;

public abstract class ClientPlayerNetworkEvent extends Event {
    /** The client left a world or server. */
    public static class LoggingOut extends ClientPlayerNetworkEvent {
    }
}
