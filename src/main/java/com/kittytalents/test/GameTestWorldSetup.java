package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Keeps the GameTest world deterministic: no natural mob spawns or mob loot (a stray witch or zombie walking into an AI test made
 * target assertions flaky) and a fixed daytime. Only applies to the GameTest server, never to real worlds.
 */
public final class GameTestWorldSetup {
    private GameTestWorldSetup() {}

    /** From {@code onInitialize}, on game test servers only. */
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!(server instanceof GameTestServer)) return;
            ServerLevel overworld = server.overworld();
            GameRules rules = overworld.getGameRules();
            rules.set(GameRules.SPAWN_MOBS, false, server);
            rules.set(GameRules.ADVANCE_TIME, false, server);
            // Mobs killed in one test (e.g. the stress test) must not leave loot that FETCH cats in other tests chase.
            rules.set(GameRules.MOB_DROPS, false, server);
            Holder<WorldClock> clock = overworld.dimensionType().defaultClock().orElseThrow();
            overworld.clockManager().setTotalTicks(clock, 6000L);
            KittyTalents.LOGGER.info("[GameTest] mob spawning off, time fixed at noon");
        });
        // The GameTest world is a generated flat world with villages. Loose gravel and sand from them fell into test
        // arenas and buried a cat's path (testStalksUnawareTargetThenPounces failed about once in 100 attempts with
        // the cat standing inside gravel). Nothing falls in the test world. Fabric's entity load event cannot cancel,
        // so the block is removed on the next tick, before it has fallen anywhere.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof FallingBlockEntity && level.getServer() instanceof GameTestServer server) {
                server.execute(entity::discard);
            }
        });
    }
}
