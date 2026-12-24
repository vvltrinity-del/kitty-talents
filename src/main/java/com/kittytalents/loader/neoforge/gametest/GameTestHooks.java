package com.kittytalents.loader.neoforge.gametest;

public final class GameTestHooks {
    private GameTestHooks() {}

    /** True on the server that runs the game tests ({@code -Dfabric-api.gametest}). */
    public static boolean isGametestServer() {
        return System.getProperty("fabric-api.gametest") != null;
    }
}
