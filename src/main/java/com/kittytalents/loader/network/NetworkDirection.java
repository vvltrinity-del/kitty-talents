package com.kittytalents.loader.network;

public enum NetworkDirection {
    PLAY_TO_SERVER, PLAY_TO_CLIENT;

    /** The side that receives packets going this way. */
    public Side getReceptionSide() { return this == PLAY_TO_SERVER ? Side.SERVER : Side.CLIENT; }

    public enum Side {
        CLIENT, SERVER;

        public boolean isServer() { return this == SERVER; }
        public boolean isClient() { return this == CLIENT; }
    }
}
