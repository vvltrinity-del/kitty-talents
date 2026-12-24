package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public class RegisterClientCommandsEvent extends Event {
    private final CommandDispatcher<FabricClientCommandSource> dispatcher;

    public RegisterClientCommandsEvent(CommandDispatcher<FabricClientCommandSource> dispatcher) { this.dispatcher = dispatcher; }

    public CommandDispatcher<FabricClientCommandSource> getDispatcher() { return dispatcher; }
}
