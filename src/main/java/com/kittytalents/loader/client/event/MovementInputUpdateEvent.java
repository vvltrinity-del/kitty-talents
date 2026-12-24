package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;

/** The local player's movement keys, just read. */
public class MovementInputUpdateEvent extends Event {
    private final Player entity;
    private final Input input;

    public MovementInputUpdateEvent(Player entity, Input input) {
        this.entity = entity;
        this.input = input;
    }

    public Player getEntity() { return entity; }

    public Input getInput() { return input; }
}
