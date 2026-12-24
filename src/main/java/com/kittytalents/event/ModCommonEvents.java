package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModBlockEntities;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.loader.neoforge.event.entity.EntityAttributeCreationEvent;
import com.kittytalents.loader.bus.api.SubscribeEvent;

@com.kittytalents.loader.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, bus = com.kittytalents.loader.fml.common.EventBusSubscriber.Bus.MOD)
public class ModCommonEvents {

    @SubscribeEvent
    public static void entityAttributeEvent(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TALENTED_CAT.get(), TalentedCat.createAttributes().build());
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(com.kittytalents.loader.neoforge.event.entity.RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.TALENTED_CAT.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules,
                com.kittytalents.loader.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.OR
        );
    }

    /** Inventories and energy other mods can reach (hoppers, pipes, guns). */
    @SubscribeEvent
    public static void registerCapabilities(com.kittytalents.loader.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        var items = com.kittytalents.loader.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
        var energy = com.kittytalents.loader.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK;
        event.registerBlockEntity(items, ModBlockEntities.CAT_FOOD_BOWL.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.CAT_RICE_MILL.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTEN_INCUBATOR.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.FEEDING_STATION.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTY_HABITAT.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTY_WORK_STATION.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.TREAT_OVEN.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(energy, ModBlockEntities.KITTY_HABITAT.get(), (be, side) -> be.energy());
        event.registerBlockEntity(energy, ModBlockEntities.TREAT_OVEN.get(), (be, side) -> be.energy());
        event.registerEntity(com.kittytalents.loader.neoforge.capabilities.Capabilities.ItemHandler.ENTITY,
                ModEntities.TALENTED_CAT.get(), (cat, unused) -> cat.itemHandler());
        event.registerEntity(com.kittytalents.loader.neoforge.capabilities.Capabilities.ItemHandler.ENTITY_AUTOMATION,
                ModEntities.TALENTED_CAT.get(), (cat, side) -> cat.itemHandler());
    }
}
