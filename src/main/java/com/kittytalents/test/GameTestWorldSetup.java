package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.world.level.GameRules;
import com.kittytalents.loader.event.server.ServerStartedEvent;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import com.kittytalents.loader.fml.common.Mod;

/**
 * Keeps the GameTest world deterministic: no natural mob spawns or mob loot (a stray witch or zombie walking into an AI test made
 * target assertions flaky) and a fixed daytime. Only applies to the GameTest server, never to real worlds.
 */
@Mod.EventBusSubscriber(modid = KittyTalents.MODID)
public final class GameTestWorldSetup {
    private GameTestWorldSetup() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!(event.getServer() instanceof GameTestServer server)) return;
        GameRules rules = server.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        // Mobs killed in one test (e.g. the stress test) must not leave loot that FETCH cats in other tests chase.
        rules.getRule(GameRules.RULE_DOMOBLOOT).set(false, server);
        server.overworld().setDayTime(6000L);
        KittyTalents.LOGGER.info("[GameTest] mob spawning off, time fixed at noon");
    }

    /**
     * The GameTest world is a generated flat world with villages. Loose gravel and sand from them fell into test
     * arenas and buried a cat's path (testStalksUnawareTargetThenPounces failed about once in 100 attempts with the
     * cat standing inside gravel). Nothing falls in the test world.
     */
    @SubscribeEvent
    public static void onEntityJoin(com.kittytalents.loader.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.item.FallingBlockEntity
                && event.getLevel().getServer() instanceof GameTestServer) {
            event.setCanceled(true);
        }
    }
}
