package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.kittytalents.block.CatFoodBowlBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, KittyTalents.MODID);

    public static final RegistryObject<BlockEntityType<CatFoodBowlBlockEntity>> CAT_FOOD_BOWL =
            BLOCK_ENTITIES.register("cat_food_bowl",
                    () -> new BlockEntityType<>(CatFoodBowlBlockEntity::new, java.util.Set.of(ModBlocks.CAT_FOOD_BOWL.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.CatBedBlockEntity>> CAT_BED =
            BLOCK_ENTITIES.register("cat_bed",
                    () -> new BlockEntityType<>(com.kittytalents.block.CatBedBlockEntity::new, java.util.Set.of(ModBlocks.CAT_BED.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.CatBathBlockEntity>> CAT_BATH =
            BLOCK_ENTITIES.register("cat_bath",
                    () -> new BlockEntityType<>(com.kittytalents.block.CatBathBlockEntity::new, java.util.Set.of(ModBlocks.CAT_BATH.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.CatRiceMillBlockEntity>> CAT_RICE_MILL =
            BLOCK_ENTITIES.register("cat_rice_mill",
                    () -> new BlockEntityType<>(com.kittytalents.block.CatRiceMillBlockEntity::new, java.util.Set.of(ModBlocks.CAT_RICE_MILL.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.KittyHabitatBlockEntity>> KITTY_HABITAT =
            BLOCK_ENTITIES.register("kitty_habitat",
                    () -> new BlockEntityType<>(com.kittytalents.block.KittyHabitatBlockEntity::new, java.util.Set.of(ModBlocks.KITTY_HABITAT.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.KittyFeedingStationBlockEntity>> FEEDING_STATION =
            BLOCK_ENTITIES.register("feeding_station",
                    () -> new BlockEntityType<>(com.kittytalents.block.KittyFeedingStationBlockEntity::new, java.util.Set.of(ModBlocks.FEEDING_STATION.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.KittenIncubatorBlockEntity>> KITTEN_INCUBATOR =
            BLOCK_ENTITIES.register("kitten_incubator",
                    () -> new BlockEntityType<>(com.kittytalents.block.KittenIncubatorBlockEntity::new, java.util.Set.of(ModBlocks.KITTEN_INCUBATOR.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.KittyWorkStationBlockEntity>> KITTY_WORK_STATION =
            BLOCK_ENTITIES.register("kitty_work_station",
                    () -> new BlockEntityType<>(com.kittytalents.block.KittyWorkStationBlockEntity::new, java.util.Set.of(ModBlocks.KITTY_WORK_STATION.get())));

    public static final RegistryObject<BlockEntityType<com.kittytalents.block.TreatOvenBlockEntity>> TREAT_OVEN =
            BLOCK_ENTITIES.register("treat_oven",
                    () -> new BlockEntityType<>(com.kittytalents.block.TreatOvenBlockEntity::new, java.util.Set.of(ModBlocks.TREAT_OVEN.get())));
}
