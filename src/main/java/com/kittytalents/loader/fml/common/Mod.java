package com.kittytalents.loader.fml.common;

import com.kittytalents.loader.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public final class Mod {
    private Mod() {}

    /**
     * Marks a class whose static handlers are registered at startup. Fabric does not scan for annotations: the class must
     * also be listed in {@link com.kittytalents.loader.Subscribers} (SubscribersTest checks that).
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface EventBusSubscriber {
        enum Bus { FORGE, MOD }

        Dist[] value() default {Dist.CLIENT, Dist.DEDICATED_SERVER};
        String modid() default "";
        Bus bus() default Bus.FORGE;
    }
}
