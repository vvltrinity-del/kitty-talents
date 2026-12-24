package com.kittytalents.loader.network;

import com.kittytalents.loader.network.simple.SimpleChannel;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Predicate;
import java.util.function.Supplier;

public final class NetworkRegistry {
    private NetworkRegistry() {}

    /** The version is part of the channel's name, so two sides with different packet formats never send to each other. */
    public static SimpleChannel newSimpleChannel(ResourceLocation name, Supplier<String> version, Predicate<String> client, Predicate<String> server) {
        return new SimpleChannel(new ResourceLocation(name.getNamespace(), name.getPath() + "_v" + version.get()));
    }
}
