package com.kittytalents.loader.api.distmarker;

public enum Dist {
    CLIENT, DEDICATED_SERVER;

    public boolean isClient() { return this == CLIENT; }
}
