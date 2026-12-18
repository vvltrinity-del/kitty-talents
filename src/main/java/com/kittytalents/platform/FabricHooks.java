package com.kittytalents.platform;

import com.kittytalents.platform.event.EntityJoinLevelEvent;
import com.kittytalents.platform.event.KTEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.util.function.BooleanSupplier;

/** Fabric-side plumbing for the mod's own events. */
public final class FabricHooks {
    private FabricHooks() {}

    private static final ThreadLocal<Integer> ADDING_FRESH = ThreadLocal.withInitial(() -> 0);

    /** Runs an add-entity call with the "spawned, not loaded" mark set (ServerLevelMixin). */
    public static boolean addingFresh(BooleanSupplier add) {
        ADDING_FRESH.set(ADDING_FRESH.get() + 1);
        try {
            return add.getAsBoolean();
        } finally {
            ADDING_FRESH.set(ADDING_FRESH.get() - 1);
        }
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(Platform::setCurrentServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> Platform.setCurrentServer(null));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) ->
                KTEvents.ENTITY_JOIN.post(new EntityJoinLevelEvent(entity, level, ADDING_FRESH.get() == 0)));
    }
}
