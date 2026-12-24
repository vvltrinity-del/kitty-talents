package com.kittytalents.loader.event;

import com.kittytalents.loader.eventbus.api.Event;
import com.kittytalents.loader.ReloadListeners;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Posted once at startup: the listeners run on every datapack load. */
public class AddReloadListenerEvent extends Event {
    public void addListener(PreparableReloadListener listener) {
        ReloadListeners.add(PackType.SERVER_DATA, listener);
    }
}
