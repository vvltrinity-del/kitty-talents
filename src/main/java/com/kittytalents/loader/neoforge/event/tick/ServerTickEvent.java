package com.kittytalents.loader.neoforge.event.tick;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.server.MinecraftServer;

public class ServerTickEvent extends Event {
    private final MinecraftServer server;

    public ServerTickEvent(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getServer() { return server; }

    public static class Post extends ServerTickEvent {
        public Post(MinecraftServer server) {
            super(server);
        }
    }
}
