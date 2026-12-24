package com.kittytalents.loader.neoforge.network.event;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.neoforge.network.registration.PayloadRegistrar;

public class RegisterPayloadHandlersEvent extends Event {
    public PayloadRegistrar registrar(String version) { return new PayloadRegistrar(); }
}
