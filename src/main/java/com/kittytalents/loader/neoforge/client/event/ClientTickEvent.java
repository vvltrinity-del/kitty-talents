package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;

public abstract class ClientTickEvent extends Event {
    public static class Post extends ClientTickEvent {
    }
}
