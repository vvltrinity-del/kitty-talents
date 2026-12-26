package com.kittytalents.loader.client;

import com.kittytalents.loader.Subscribers;

/** The client half of {@link Subscribers}. */
public final class ClientSubscribers {
    private ClientSubscribers() {}

    public static void register() {
        Subscribers.register(com.kittytalents.client.ClientModEvents.class);
        Subscribers.register(com.kittytalents.client.debug.PerfScene.class);
        Subscribers.register(com.kittytalents.client.debug.RenderMatrix.class);
        Subscribers.register(com.kittytalents.client.debug.ScreenShots.class);
        Subscribers.register(com.kittytalents.client.debug.TwineShot.class);
        Subscribers.register(com.kittytalents.client.debug.WaterShot.class);
        Subscribers.register(com.kittytalents.client.debug.MorphShot.class);
        Subscribers.register(com.kittytalents.client.gui.TouchButtons.class);
        Subscribers.register(com.kittytalents.client.twine.TwineBodyHider.class);
        Subscribers.register(com.kittytalents.client.twine.TwineCamera.class);
        Subscribers.register(com.kittytalents.client.twine.TwineInput.class);
    }
}
