package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Keeps the GameTest world deterministic: no natural mob spawns or mob loot (a stray witch or zombie walking into an AI test made
 * target assertions flaky) and a fixed daytime. Only applies to the GameTest server, never to real worlds.
 */
public final class GameTestWorldSetup {
    private GameTestWorldSetup() {}

    /** From {@link GameTestRegistration}; does nothing outside a game test server. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, e -> {
            if (!(e.getServer() instanceof GameTestServer)) return;
            TestAddon.register(); // the stand-in addon: a mode and a job through the API
            KittyRegressionGameTests.ApiListener.register(); // the API test's addon-style goal listener
        });
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> {
            var server = e.getServer();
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
        // the cat standing inside gravel). Nothing falls in the test world.
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, e -> {
            if (e.getEntity() instanceof FallingBlockEntity && e.getLevel() instanceof ServerLevel level
                    && level.getServer() instanceof GameTestServer) e.setCanceled(true);
        });
    }
}
