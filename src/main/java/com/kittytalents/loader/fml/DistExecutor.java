package com.kittytalents.loader.fml;

import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.fml.loading.FMLEnvironment;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

/** Runs code that only exists on one side. The double lambda keeps the other side from loading its classes. */
public final class DistExecutor {
    private DistExecutor() {}

    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        if (FMLEnvironment.dist == dist) toRun.get().run();
    }

    public static <T> T unsafeCallWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        if (FMLEnvironment.dist != dist) return null;
        try {
            return toRun.get().call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
