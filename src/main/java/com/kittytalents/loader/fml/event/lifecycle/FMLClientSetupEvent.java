package com.kittytalents.loader.fml.event.lifecycle;

import com.kittytalents.loader.bus.api.Event;

public class FMLClientSetupEvent extends Event {
    public void enqueueWork(Runnable work) { work.run(); }
}
