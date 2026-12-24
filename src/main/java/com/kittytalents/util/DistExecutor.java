package com.kittytalents.util;

import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.fml.loading.FMLEnvironment;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

/**
 * Runs code on one physical side only. NeoForge dropped Forge's class of this name; the nested suppliers still keep
 * client classes from loading on a dedicated server.
 */
public final class DistExecutor {
    private DistExecutor() {}

    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        if (FMLEnvironment.dist == dist) toRun.get().run();
    }

    /** The result, or null on the other side. */
    public static <T> T unsafeCallWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        if (FMLEnvironment.dist != dist) return null;
        try {
            return toRun.get().call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
