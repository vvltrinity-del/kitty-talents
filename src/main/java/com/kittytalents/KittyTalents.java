package com.kittytalents;

import com.kittytalents.block.KittyHabitatBlockEntity;
import com.kittytalents.block.TreatOvenBlockEntity;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.event.NeoForgeHooks;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.platform.Attachments;
import com.kittytalents.platform.energy.EnergyResources;
import com.kittytalents.platform.items.HandlerResources;
import com.kittytalents.platform.items.IItemHandlerModifiable;
import com.kittytalents.registry.*;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(KittyTalents.MODID)
public final class KittyTalents {
    public static final String MODID = "kittytalents";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public KittyTalents(IEventBus modBus, ModContainer container) {
        ModSounds.SOUND_EVENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modBus);
        ModGameRules.GAME_RULES.register(modBus);
        Attachments.TYPES.register(modBus);

        container.registerConfig(ModConfig.Type.LOCAL, KittyTalentsConfig.COMMON_SPEC, "kittytalents-common.toml");
        container.registerConfig(ModConfig.Type.CLIENT, KittyTalentsClientConfig.SPEC);

        modBus.addListener(this::commonSetup);
        modBus.addListener(KittyTalents::attributes);
        modBus.addListener(KittyTalents::spawnPlacements); // where they spawn: data/kittytalents/neoforge/biome_modifier
        modBus.addListener(KittyTalents::capabilities);
        modBus.addListener(PacketHandler::onRegisterPayloads);
        NeoForgeHooks.init();
        com.kittytalents.test.GameTestRegistration.register(modBus); // game test servers and dev runs only
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.kittytalents.compat.tacz.TacZCompat.isLoaded();
            com.kittytalents.compat.curios.CuriosCompat.init();
        });
        LOGGER.info("Kitty Talents initialized successfully!");
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TALENTED_CAT.get(), TalentedCat.createAttributes().build());
    }

    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.TALENTED_CAT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR);
    }

    /** Inventories and energy other mods' pipes and cables can reach. Hoppers use the blocks as vanilla containers. */
    private static void capabilities(RegisterCapabilitiesEvent event) {
        items(event, ModBlockEntities.CAT_FOOD_BOWL.get());
        items(event, ModBlockEntities.CAT_RICE_MILL.get());
        items(event, ModBlockEntities.KITTEN_INCUBATOR.get());
        items(event, ModBlockEntities.FEEDING_STATION.get());
        items(event, ModBlockEntities.KITTY_HABITAT.get());
        items(event, ModBlockEntities.KITTY_WORK_STATION.get());
        items(event, ModBlockEntities.TREAT_OVEN.get());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.KITTY_HABITAT.get(),
                (KittyHabitatBlockEntity be, net.minecraft.core.Direction side) -> new EnergyResources(be.getEnergyStorage(), be::setChanged));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.TREAT_OVEN.get(),
                (TreatOvenBlockEntity be, net.minecraft.core.Direction side) -> new EnergyResources(be.getEnergyStorage(), be::setChanged));
        event.registerEntity(Capabilities.Item.ENTITY, ModEntities.TALENTED_CAT.get(), (cat, unused) -> catItems(cat));
        event.registerEntity(Capabilities.Item.ENTITY_AUTOMATION, ModEntities.TALENTED_CAT.get(), (cat, side) -> catItems(cat));
    }

    private static HandlerResources catItems(TalentedCat cat) {
        return cat.getItemHandler() instanceof IItemHandlerModifiable inv ? new HandlerResources(inv) : null;
    }

    private static <T extends BlockEntity & WorldlyContainer> void items(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, type, (be, side) -> new WorldlyContainerWrapper(be, side));
    }
}
