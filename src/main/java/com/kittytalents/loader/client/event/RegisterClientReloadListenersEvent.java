package com.kittytalents.loader.client.event;

import com.kittytalents.loader.ReloadListeners;
import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

public class RegisterClientReloadListenersEvent extends Event {
    public void registerReloadListener(PreparableReloadListener listener) {
        ReloadListeners.add(PackType.CLIENT_RESOURCES, listener);
    }
}
