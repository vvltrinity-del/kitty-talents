package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.loader.event.entity.EntityAttributeCreationEvent;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import com.kittytalents.loader.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KittyTalents.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModCommonEvents {

    @SubscribeEvent
    public static void entityAttributeEvent(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TALENTED_CAT.get(), TalentedCat.createAttributes().build());
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(com.kittytalents.loader.event.entity.SpawnPlacementRegisterEvent event) {
        event.register(
                ModEntities.TALENTED_CAT.get(),
                net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules,
                com.kittytalents.loader.event.entity.SpawnPlacementRegisterEvent.Operation.OR
        );
    }
}
