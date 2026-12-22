package com.kittytalents;

import com.kittytalents.registry.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(KittyTalents.MODID)
public class KittyTalents {
    public static final String MODID = "kittytalents";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public KittyTalents(IEventBus modEventBus, net.neoforged.fml.ModContainer container) {
        com.kittytalents.registry.ModGameRules.init();

        // Register registries
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        ModRecipes.TYPES.register(modEventBus);
        com.kittytalents.combat.status.FelineStatusProvider.ATTACHMENTS.register(modEventBus);

        container.registerConfig(
                net.neoforged.fml.config.ModConfig.Type.COMMON,
                com.kittytalents.config.KittyTalentsConfig.COMMON_SPEC
        );
        container.registerConfig(
                net.neoforged.fml.config.ModConfig.Type.CLIENT,
                com.kittytalents.config.KittyTalentsClientConfig.SPEC
        );

        modEventBus.addListener(this::commonSetup);

    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.kittytalents.cinematics.CinematicTriggers.init();
            com.kittytalents.core.living.CaptainSquadCombos.init();
            com.kittytalents.compat.tacz.TacZCompat.isLoaded();
            com.kittytalents.compat.curios.CuriosCompat.init();
            // GameTest server only: a stand-in addon that adds a mode and a job through the API.
            if (net.neoforged.neoforge.gametest.GameTestHooks.isGametestServer()) com.kittytalents.test.TestAddon.register();
        });
        LOGGER.info("Kitty Talents 6.0 initialized successfully!");
    }
}
