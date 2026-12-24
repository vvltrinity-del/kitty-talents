package com.kittytalents.loader;

/** A block entity that wants NeoForge's onLoad and onChunkUnloaded calls. Server side only; also called when placed or removed. */
public interface LoadAware {
    void onLoad();

    void onChunkUnloaded();
}
