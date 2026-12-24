package com.kittytalents.loader.neoforge.server;

import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;

public final class ServerLifecycleHooks {
    private ServerLifecycleHooks() {}

    private static volatile MinecraftServer server;

    /** The running server (integrated or dedicated), or null. */
    @Nullable
    public static MinecraftServer getCurrentServer() { return server; }

    public static void setCurrentServer(@Nullable MinecraftServer s) { server = s; }
}
