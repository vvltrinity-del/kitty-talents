package com.kittytalents.loader.neoforge.event.entity.player;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.world.entity.player.Player;

/** A player leaving a bed, with the arguments of Player#stopSleepInBed. */
public class PlayerWakeUpEvent extends Event {
    private final Player entity;
    private final boolean wakeImmediately;
    private final boolean updateLevel;

    public PlayerWakeUpEvent(Player entity, boolean wakeImmediately, boolean updateLevel) {
        this.entity = entity;
        this.wakeImmediately = wakeImmediately;
        this.updateLevel = updateLevel;
    }

    public Player getEntity() { return entity; }

    public boolean wakeImmediately() { return wakeImmediately; }

    public boolean updateLevel() { return updateLevel; }
}
