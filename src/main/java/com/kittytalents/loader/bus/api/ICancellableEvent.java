package com.kittytalents.loader.bus.api;

/** An {@link Event} that can be canceled; canceled events skip the remaining listeners that didn't ask for them. */
public interface ICancellableEvent {
    default void setCanceled(boolean canceled) {
        ((Event) this).canceled = canceled;
    }

    default boolean isCanceled() {
        return ((Event) this).canceled;
    }
}
