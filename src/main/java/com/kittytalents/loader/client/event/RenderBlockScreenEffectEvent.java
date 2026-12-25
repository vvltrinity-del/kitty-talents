package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;
import com.kittytalents.loader.eventbus.api.Cancelable;

/** The block, water or fire the player is in is about to be drawn over the view. Canceled: it isn't. */
@Cancelable
public class RenderBlockScreenEffectEvent extends Event {}
