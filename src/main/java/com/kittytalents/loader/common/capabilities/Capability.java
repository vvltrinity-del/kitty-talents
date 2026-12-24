package com.kittytalents.loader.common.capabilities;

/** Names a kind of thing a block or entity can offer: an item inventory, an energy store, the feline statuses. */
public final class Capability<T> {
    private final String name;

    public Capability(String name) { this.name = name; }

    @Override public String toString() { return name; }
}
