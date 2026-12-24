package com.kittytalents.loader.eventbus.api;

public abstract class Event {
    private boolean canceled;

    /** Canceled events skip the remaining listeners that didn't ask for them. Only {@link Cancelable} ones do anything with it. */
    public void setCanceled(boolean canceled) { this.canceled = canceled; }
    public boolean isCanceled() { return canceled; }
}
