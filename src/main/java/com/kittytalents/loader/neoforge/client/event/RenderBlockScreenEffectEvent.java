package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;

/** The block, water or fire the player is in is about to be drawn over the view. Canceled: it isn't. */
public class RenderBlockScreenEffectEvent extends Event implements ICancellableEvent {}
