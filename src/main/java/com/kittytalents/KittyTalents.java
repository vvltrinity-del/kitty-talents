package com.kittytalents;

import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.loader.Attachments;
import com.kittytalents.loader.GameEvents;
import com.kittytalents.loader.Subscribers;
import com.kittytalents.loader.neoforge.capabilities.RegisterCapabilitiesEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.EntityAttributeCreationEvent;
import com.kittytalents.loader.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import com.kittytalents.loader.neoforge.gametest.GameTestHooks;
import com.kittytalents.loader.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.kittytalents.registry.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.stream.Stream;

/** Fabric entry point: does what NeoForge does for a mod at startup, in the same order. */
public class KittyTalents implements ModInitializer {
    public static final String MODID = "kittytalents";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Override
    public void onInitialize() {
        ModGameRules.init();

        // Blocks and entities before the items made from them.
        ModSounds.SOUND_EVENTS.register();
        ModBlocks.BLOCKS.register();
        ModEntities.ENTITIES.register();
        ModItems.ITEMS.register();
        ModBlockEntities.BLOCK_ENTITIES.register();
        ModMenus.MENUS.register();
        ModRecipes.TYPES.register();
        ModRecipes.SERIALIZERS.register();
        ModCreativeTabs.CREATIVE_MODE_TABS.register();
        Attachments.init();

        KittyTalentsConfig.COMMON_SPEC.load("kittytalents-common.toml");

        Subscribers.registerCommon();
        if (GameTestHooks.isGametestServer()) Subscribers.registerTests();
        NeoForge.MOD_BUS.post(new EntityAttributeCreationEvent());
        NeoForge.MOD_BUS.post(new RegisterSpawnPlacementsEvent());
        NeoForge.MOD_BUS.post(new RegisterCapabilitiesEvent());
        NeoForge.MOD_BUS.post(new RegisterPayloadHandlersEvent());
        GameEvents.init();
        registerSpawns();

        com.kittytalents.cinematics.CinematicTriggers.init();
        com.kittytalents.core.living.CaptainSquadCombos.init();
        com.kittytalents.compat.tacz.TacZCompat.isLoaded();
        com.kittytalents.compat.curios.CuriosCompat.init();
        // GameTest server only: a stand-in addon that adds a mode and a job through the API, and the tests.
        if (GameTestHooks.isGametestServer()) {
            com.kittytalents.test.TestAddon.register();
            com.kittytalents.test.FabricGameTests.register();
        }
        LOGGER.info("Kitty Talents initialized successfully!");
    }

    /** Wild Talented Cats: jungles, and the village biomes. The NeoForge build has these as biome modifier files. */
    private static void registerSpawns() {
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), MobCategory.CREATURE, ModEntities.TALENTED_CAT.get(), 16, 1, 3);
        List<ResourceKey<Biome>> village = Stream.of("plains", "sunflower_plains", "meadow", "savanna", "taiga", "forest", "flower_forest",
                        "birch_forest", "old_growth_birch_forest", "dark_forest")
                .map(n -> ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(n))).toList();
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(village), MobCategory.CREATURE, ModEntities.TALENTED_CAT.get(), 12, 1, 2);
    }
}
