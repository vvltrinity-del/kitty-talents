package com.kittytalents.loader.neoforge.event;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

/** Datapack contents going to a player who joined, or to everyone after /reload (player null). */
public class OnDatapackSyncEvent extends Event {
    private final PlayerList playerList;
    private final ServerPlayer player;

    public OnDatapackSyncEvent(PlayerList playerList, ServerPlayer player) {
        this.playerList = playerList;
        this.player = player;
    }

    public PlayerList getPlayerList() { return playerList; }

    public ServerPlayer getPlayer() { return player; }
}
