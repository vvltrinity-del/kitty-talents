package com.kittytalents;

import com.kittytalents.network.PacketHandler;
import com.kittytalents.registry.*;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(KittyTalents.MODID)
public final class KittyTalents {
    public static final String MODID = "kittytalents";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public KittyTalents(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();

        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modBus);
        ModSounds.SOUND_EVENTS.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModGameRules.GAME_RULES.register(modBus);

        context.registerConfig(ModConfig.Type.COMMON, com.kittytalents.config.KittyTalentsConfig.COMMON_SPEC);
        context.registerConfig(ModConfig.Type.CLIENT, com.kittytalents.config.KittyTalentsClientConfig.SPEC);

        PacketHandler.register(); // channels must exist before mod loading finishes
        FMLCommonSetupEvent.getBus(modBus).addListener(this::commonSetup);
        com.kittytalents.test.ForgeGameTestRegistration.register(modBus); // game test servers and dev runs only
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.kittytalents.compat.tacz.TacZCompat.isLoaded();
            com.kittytalents.compat.curios.CuriosCompat.init();
            // GameTest server only: a stand-in addon that adds a mode and a job through the API.
            if (net.minecraftforge.gametest.ForgeGameTestHooks.isGametestServer()) com.kittytalents.test.TestAddon.register();
        });
        LOGGER.info("Kitty Talents initialized successfully!");
    }
}
