package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModBlockEntities;
import com.kittytalents.registry.ModEntities;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@net.neoforged.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public class ModCommonEvents {

    @SubscribeEvent
    public static void entityAttributeEvent(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TALENTED_CAT.get(), TalentedCat.createAttributes().build());
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.TALENTED_CAT.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules,
                net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.OR
        );
    }

    /** Inventories and energy other mods can reach (hoppers, pipes, guns). */
    @SubscribeEvent
    public static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        var items = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
        var energy = net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK;
        event.registerBlockEntity(items, ModBlockEntities.CAT_FOOD_BOWL.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.CAT_RICE_MILL.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTEN_INCUBATOR.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.FEEDING_STATION.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTY_HABITAT.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.KITTY_WORK_STATION.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(items, ModBlockEntities.TREAT_OVEN.get(), (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(energy, ModBlockEntities.KITTY_HABITAT.get(), (be, side) -> be.energy());
        event.registerBlockEntity(energy, ModBlockEntities.TREAT_OVEN.get(), (be, side) -> be.energy());
        event.registerEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ENTITY,
                ModEntities.TALENTED_CAT.get(), (cat, unused) -> cat.itemHandler());
        event.registerEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ENTITY_AUTOMATION,
                ModEntities.TALENTED_CAT.get(), (cat, side) -> cat.itemHandler());
    }
}
