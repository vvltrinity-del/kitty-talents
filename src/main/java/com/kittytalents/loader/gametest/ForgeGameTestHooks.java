package com.kittytalents.loader.gametest;

public final class ForgeGameTestHooks {
    private ForgeGameTestHooks() {}

    /** True on the server that runs the game tests ({@code -Dfabric-api.gametest}). */
    public static boolean isGametestServer() {
        return System.getProperty("fabric-api.gametest") != null;
    }
}
