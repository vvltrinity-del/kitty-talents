package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.kittytalents.item.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import com.kittytalents.platform.registry.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import com.kittytalents.platform.registry.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.ITEM, KittyTalents.MODID);

    // Treat Progression
    public static final RegistryObject<Item> CATNIP = ITEMS.register("catnip",
            () -> new Item(new Item.Properties().setId(ITEMS.key("catnip"))));

    public static final RegistryObject<Item> CATNIP_TREAT = ITEMS.register("catnip_treat",
            () -> new CatTreatItem(new Item.Properties().setId(ITEMS.key("catnip_treat")), 1, 20));

    public static final RegistryObject<Item> SUPER_CATNIP_TREAT = ITEMS.register("super_catnip_treat",
            () -> new CatTreatItem(new Item.Properties().setId(ITEMS.key("super_catnip_treat")).rarity(Rarity.UNCOMMON), 21, 40));

    public static final RegistryObject<Item> MASTER_CATNIP_TREAT = ITEMS.register("master_catnip_treat",
            () -> new CatTreatItem(new Item.Properties().setId(ITEMS.key("master_catnip_treat")).rarity(Rarity.RARE), 41, 60));

    public static final RegistryObject<Item> DIRE_TREAT = ITEMS.register("dire_treat",
            () -> new CatTreatItem(new Item.Properties().setId(ITEMS.key("dire_treat")).rarity(Rarity.EPIC), 61, 100));

    public static final RegistryObject<Item> AMNESIA_TREAT = ITEMS.register("amnesia_treat",
            () -> new AmnesiaTreatItem(new Item.Properties().setId(ITEMS.key("amnesia_treat")).rarity(Rarity.RARE)));

    // Tools & Utility
    public static final RegistryObject<Item> PRODUCER_STICK = ITEMS.register("producer_stick",
            () -> new com.kittytalents.item.ProducerStickItem(new Item.Properties().setId(ITEMS.key("producer_stick"))));

    public static final RegistryObject<Item> KITTY_WHISTLE = ITEMS.register("kitty_whistle",
            () -> new KittyWhistleItem(new Item.Properties().setId(ITEMS.key("kitty_whistle")).stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> KITTY_TRACKER = ITEMS.register("kitty_tracker",
            () -> new KittyTrackerItem(new Item.Properties().setId(ITEMS.key("kitty_tracker")).stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> CAT_CARRIER = ITEMS.register("cat_carrier",
            () -> new CatCarrierItem(new Item.Properties().setId(ITEMS.key("cat_carrier")).stacksTo(1)));

    public static final RegistryObject<Item> CAT_LASER_POINTER = ITEMS.register("cat_laser_pointer",
            () -> new CatLaserPointerItem(new Item.Properties().setId(ITEMS.key("cat_laser_pointer")).stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> WARM_MILK = ITEMS.register("warm_milk",
            () -> new WarmMilkItem(new Item.Properties().setId(ITEMS.key("warm_milk")).stacksTo(16)));

    public static final RegistryObject<Item> CAT_COLLAR = ITEMS.register("cat_collar",
            () -> new CatCollarItem(new Item.Properties().setId(ITEMS.key("cat_collar")).stacksTo(1)));

    public static final RegistryObject<Item> GROOMING_SHEARS = ITEMS.register("grooming_shears",
            () -> new GroomingShearsItem(new Item.Properties().setId(ITEMS.key("grooming_shears")).stacksTo(1)));

    public static final RegistryObject<Item> TREAT_BAG = ITEMS.register("treat_bag",
            () -> new CatnipTreatBagItem(new Item.Properties().setId(ITEMS.key("treat_bag")).stacksTo(1)));

    // Toys
    public static final RegistryObject<Item> YARN_BALL = ITEMS.register("yarn_ball",
            () -> new YarnBallItem(new Item.Properties().setId(ITEMS.key("yarn_ball")).stacksTo(16)));

    public static final RegistryObject<Item> FEATHER_TOY = ITEMS.register("feather_toy",
            () -> new FeatherToyItem(new Item.Properties().setId(ITEMS.key("feather_toy")).stacksTo(1)));

    // Culinary & Nutrition
    public static final RegistryObject<Item> CATNIP_COOKIE = ITEMS.register("catnip_cookie",
            () -> new CatFoodItem(new Item.Properties().setId(ITEMS.key("catnip_cookie")), 20, 2.0F, "A tasty biscuit baked with fresh catnip."));

    public static final RegistryObject<Item> SALMON_SUSHI = ITEMS.register("salmon_sushi",
            () -> new CatFoodItem(new Item.Properties().setId(ITEMS.key("salmon_sushi")), 40, 5.0F, "Delicate salmon sushi roll beloved by cats."));

    public static final RegistryObject<Item> TUNA_BOWL = ITEMS.register("tuna_bowl",
            () -> new CatFoodItem(new Item.Properties().setId(ITEMS.key("tuna_bowl")), 60, 8.0F, "Hearty bowl of fresh tuna chunks in broth."));

    public static final RegistryObject<Item> PREMIUM_FEAST = ITEMS.register("premium_feast",
            () -> new CatFoodItem(new Item.Properties().setId(ITEMS.key("premium_feast")).rarity(Rarity.EPIC), 100, 15.0F, "The ultimate gourmet feast for champion battle cats."));

    public static final RegistryObject<Item> DEEP_FRIED_CHICKEN = ITEMS.register("deep_fried_chicken",
            () -> new DeepFriedChickenItem(new Item.Properties().setId(ITEMS.key("deep_fried_chicken"))));
    /** 5.0: marks bases and gives cats guard posts. */
    public static final RegistryObject<Item> BASE_PIN = ITEMS.register("base_pin",
            () -> new com.kittytalents.item.BasePinItem(new Item.Properties().setId(ITEMS.key("base_pin"))));
    /** 5.0: the top meal (Deep Fried Chicken + Steamed Rice Bowl). */
    public static final RegistryObject<Item> CHICKEN_AND_RICE = ITEMS.register("chicken_and_rice",
            () -> new DeepFriedChickenItem(new Item.Properties().setId(ITEMS.key("chicken_and_rice")), DeepFriedChickenItem.CHICKEN_AND_RICE));
    /** Six servings of Deep Fried Chicken. */
    public static final RegistryObject<Item> DEEP_FRIED_CHICKEN_BUCKET = ITEMS.register("deep_fried_chicken_bucket",
            () -> new com.kittytalents.item.ChickenBucketItem(new Item.Properties().setId(ITEMS.key("deep_fried_chicken_bucket"))));

    // Milk Buckets
    public static final RegistryObject<Item> CATNIP_BUCKET = ITEMS.register("catnip_bucket",
            () -> new CatnipBucketItem(new Item.Properties().setId(ITEMS.key("catnip_bucket")).stacksTo(16)));

    public static final RegistryObject<Item> CATNIP_MILK_BUCKET = ITEMS.register("catnip_milk_bucket",
            () -> new CatnipMilkBucketItem(new Item.Properties().setId(ITEMS.key("catnip_milk_bucket")).stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CATNIP_RESPEC_ELIXIR = ITEMS.register("catnip_respec_elixir",
            () -> new CatnipRespecElixirItem(new Item.Properties().setId(ITEMS.key("catnip_respec_elixir"))));

    // Wearable Accessories
    public static final RegistryObject<Item> WITCH_HAT = ITEMS.register("witch_hat",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("witch_hat")).stacksTo(1), CatAccessoryItem.AccessoryType.HAT));

    public static final RegistryObject<Item> TOP_HAT = ITEMS.register("top_hat",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("top_hat")).stacksTo(1), CatAccessoryItem.AccessoryType.HAT));

    public static final RegistryObject<Item> BOWTIE = ITEMS.register("bowtie",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("bowtie")).stacksTo(1), CatAccessoryItem.AccessoryType.BOW));

    public static final RegistryObject<Item> HERO_CAPE = ITEMS.register("hero_cape",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("hero_cape")).stacksTo(1), CatAccessoryItem.AccessoryType.CAPE));

    public static final RegistryObject<Item> FELINE_GOGGLES = ITEMS.register("feline_goggles",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("feline_goggles")).stacksTo(1), CatAccessoryItem.AccessoryType.GLASSES));

    public static final RegistryObject<Item> CROWN = ITEMS.register("crown",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("crown")).stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.HAT));

    public static final RegistryObject<Item> HALO = ITEMS.register("halo",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("halo")).stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.HAT));

    public static final RegistryObject<Item> ANGEL_WINGS = ITEMS.register("angel_wings",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("angel_wings")).stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.CAPE));

    public static final RegistryObject<Item> CAT_SCARF = ITEMS.register("cat_scarf",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("cat_scarf")).stacksTo(1), CatAccessoryItem.AccessoryType.BOW));

    public static final RegistryObject<Item> PHANTOM_MASK = ITEMS.register("phantom_mask",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("phantom_mask")).stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.GLASSES));

    // Additional Toys & Interactive Items
    public static final RegistryObject<Item> TOY_MOUSE = ITEMS.register("toy_mouse",
            () -> new YarnBallItem(new Item.Properties().setId(ITEMS.key("toy_mouse")).stacksTo(16)));

    public static final RegistryObject<Item> CAT_BALL = ITEMS.register("cat_ball",
            () -> new YarnBallItem(new Item.Properties().setId(ITEMS.key("cat_ball")).stacksTo(16)));

    public static final RegistryObject<Item> TOY_FISH = ITEMS.register("toy_fish",
            () -> new YarnBallItem(new Item.Properties().setId(ITEMS.key("toy_fish")).stacksTo(16)));

    public static final RegistryObject<Item> FRISBEE = ITEMS.register("frisbee",
            () -> new YarnBallItem(new Item.Properties().setId(ITEMS.key("frisbee")).stacksTo(16)));

    // Locator & Care Items
    public static final RegistryObject<Item> EMPTY_LOCATOR_ORB = ITEMS.register("empty_locator_orb",
            () -> new EmptyLocatorOrbItem(new Item.Properties().setId(ITEMS.key("empty_locator_orb")).stacksTo(16)));

    public static final RegistryObject<Item> FELINE_LOCATOR_ORB = ITEMS.register("feline_locator_orb",
            () -> new FelineLocatorOrbItem(new Item.Properties().setId(ITEMS.key("feline_locator_orb")).stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BREEDING_CATNIP = ITEMS.register("breeding_catnip",
            () -> new BreedingCatnipItem(new Item.Properties().setId(ITEMS.key("breeding_catnip")).stacksTo(16)));

    public static final RegistryObject<Item> SPIRIT_CATNIP = ITEMS.register("spirit_catnip",
            () -> new SpiritCatnipItem(new Item.Properties().setId(ITEMS.key("spirit_catnip")).stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FELINE_WRAP = ITEMS.register("feline_wrap",
            () -> new FelineWrapItem(new Item.Properties().setId(ITEMS.key("feline_wrap")).stacksTo(16)));

    public static final RegistryObject<Item> HEALING_TREAT = ITEMS.register("healing_treat",
            () -> new HealingTreatItem(new Item.Properties().setId(ITEMS.key("healing_treat")).stacksTo(64)));

    public static final RegistryObject<Item> GENDER_RIBBON = ITEMS.register("gender_ribbon",
            () -> new GenderRibbonItem(new Item.Properties().setId(ITEMS.key("gender_ribbon")).stacksTo(1)));

    public static final RegistryObject<Item> KITTY_WORK_CLIPBOARD = ITEMS.register("kitty_work_clipboard",
            () -> new com.kittytalents.item.KittyWorkClipboardItem(new Item.Properties().setId(ITEMS.key("kitty_work_clipboard"))));

    public static final RegistryObject<Item> VARIANT_CHART = ITEMS.register("variant_chart",
            () -> new com.kittytalents.item.VariantChartItem(new Item.Properties().setId(ITEMS.key("variant_chart"))));
    public static final RegistryObject<Item> CAT_FIELD_GUIDE = ITEMS.register("cat_field_guide",
            () -> new com.kittytalents.item.CatFieldGuideItem(new Item.Properties().setId(ITEMS.key("cat_field_guide"))));

    // Culinary & Crafting Items
    public static final RegistryObject<Item> RICE_GRAIN = ITEMS.register("rice_grain",
            () -> new Item(new Item.Properties().setId(ITEMS.key("rice_grain"))));

    public static final RegistryObject<Item> RICE_BOWL = ITEMS.register("rice_bowl",
            () -> new Item(new Item.Properties().setId(ITEMS.key("rice_bowl")).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build()).stacksTo(16)));

    // Productive Cats System Items & Upgrades
    public static final RegistryObject<Item> RESOURCE_CATALYST = ITEMS.register("resource_catalyst",
            () -> new Item(new Item.Properties().setId(ITEMS.key("resource_catalyst")).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> CATNIP_CATALYST = ITEMS.register("catnip_catalyst",
            () -> new Item(new Item.Properties().setId(ITEMS.key("catnip_catalyst")).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ORE_ESSENCE = ITEMS.register("ore_essence",
            () -> new Item(new Item.Properties().setId(ITEMS.key("ore_essence")).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_1 = ITEMS.register("upgrade_productivity_1",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_1")), ProductivityUpgradeItem.Tier.BASIC));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_2 = ITEMS.register("upgrade_productivity_2",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_2")), ProductivityUpgradeItem.Tier.IMPROVED));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_3 = ITEMS.register("upgrade_productivity_3",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_3")), ProductivityUpgradeItem.Tier.ADVANCED));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_4 = ITEMS.register("upgrade_productivity_4",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_4")), ProductivityUpgradeItem.Tier.SUPERIOR));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_5 = ITEMS.register("upgrade_productivity_5",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_5")), ProductivityUpgradeItem.Tier.MASTER));

    public static final RegistryObject<Item> UPGRADE_PRODUCTIVITY_6 = ITEMS.register("upgrade_productivity_6",
            () -> new ProductivityUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_productivity_6")), ProductivityUpgradeItem.Tier.DIRE));

    public static final RegistryObject<Item> UPGRADE_SMELTER = ITEMS.register("upgrade_smelter",
            () -> new SmelterUpgradeItem(new Item.Properties().setId(ITEMS.key("upgrade_smelter")).stacksTo(1).rarity(Rarity.UNCOMMON)));

    // 6.0 Tactical & Cosmetic Accessories
    public static final RegistryObject<Item> TACTICAL_VISOR = ITEMS.register("tactical_visor",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("tactical_visor")).stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.GLASSES));

    public static final RegistryObject<Item> KITSUNE_MASK = ITEMS.register("kitsune_mask",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("kitsune_mask")).stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.GLASSES));

    public static final RegistryObject<Item> COMBAT_BANDANA = ITEMS.register("combat_bandana",
            () -> new CatAccessoryItem(new Item.Properties().setId(ITEMS.key("combat_bandana")).stacksTo(1).rarity(Rarity.UNCOMMON), CatAccessoryItem.AccessoryType.BOW));

    // Craftable Production Tier Upgrade Treats
    public static final RegistryObject<Item> COAL_CAT_TREAT = ITEMS.register("coal_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("coal_cat_treat")), com.kittytalents.entity.ProductionTier.STANDARD, com.kittytalents.entity.ProductionTier.COAL, Rarity.COMMON));

    public static final RegistryObject<Item> COPPER_CAT_TREAT = ITEMS.register("copper_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("copper_cat_treat")), com.kittytalents.entity.ProductionTier.COAL, com.kittytalents.entity.ProductionTier.COPPER, Rarity.COMMON));

    public static final RegistryObject<Item> IRON_CAT_TREAT = ITEMS.register("iron_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("iron_cat_treat")), com.kittytalents.entity.ProductionTier.COPPER, com.kittytalents.entity.ProductionTier.IRON, Rarity.UNCOMMON));

    public static final RegistryObject<Item> GOLD_CAT_TREAT = ITEMS.register("gold_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("gold_cat_treat")), com.kittytalents.entity.ProductionTier.IRON, com.kittytalents.entity.ProductionTier.GOLD, Rarity.UNCOMMON));

    public static final RegistryObject<Item> LAPIS_CAT_TREAT = ITEMS.register("lapis_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("lapis_cat_treat")), com.kittytalents.entity.ProductionTier.GOLD, com.kittytalents.entity.ProductionTier.LAPIS, Rarity.UNCOMMON));

    public static final RegistryObject<Item> REDSTONE_CAT_TREAT = ITEMS.register("redstone_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("redstone_cat_treat")), com.kittytalents.entity.ProductionTier.LAPIS, com.kittytalents.entity.ProductionTier.REDSTONE, Rarity.UNCOMMON));

    public static final RegistryObject<Item> EMERALD_CAT_TREAT = ITEMS.register("emerald_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("emerald_cat_treat")), com.kittytalents.entity.ProductionTier.REDSTONE, com.kittytalents.entity.ProductionTier.EMERALD, Rarity.RARE));

    public static final RegistryObject<Item> DIAMOND_CAT_TREAT = ITEMS.register("diamond_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("diamond_cat_treat")), com.kittytalents.entity.ProductionTier.EMERALD, com.kittytalents.entity.ProductionTier.DIAMOND, Rarity.RARE));

    public static final RegistryObject<Item> NETHERITE_CAT_TREAT = ITEMS.register("netherite_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties().setId(ITEMS.key("netherite_cat_treat")), com.kittytalents.entity.ProductionTier.DIAMOND, com.kittytalents.entity.ProductionTier.NETHERITE, Rarity.EPIC));

    // Blocks
    /** Placed as a pair (upper half too), like a door. */
    public static final RegistryObject<Item> CAT_TREE = ITEMS.register("cat_tree",
            () -> new net.minecraft.world.item.DoubleHighBlockItem(ModBlocks.CAT_TREE.get(), new Item.Properties().setId(ITEMS.key("cat_tree")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> CAT_FOOD_BOWL = ITEMS.register("cat_food_bowl",
            () -> new ItemFoodBowl(ModBlocks.CAT_FOOD_BOWL.get(), new Item.Properties().setId(ITEMS.key("cat_food_bowl")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> CAT_SCRATCHER = ITEMS.register("cat_scratcher",
            () -> new BlockItem(ModBlocks.CAT_SCRATCHER.get(), new Item.Properties().setId(ITEMS.key("cat_scratcher")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> CAT_BED = ITEMS.register("cat_bed",
            () -> new BlockItem(ModBlocks.CAT_BED.get(), new Item.Properties().setId(ITEMS.key("cat_bed")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> CAT_BATH = ITEMS.register("cat_bath",
            () -> new BlockItem(ModBlocks.CAT_BATH.get(), new Item.Properties().setId(ITEMS.key("cat_bath")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> CAT_RICE_MILL = ITEMS.register("cat_rice_mill",
            () -> new BlockItem(ModBlocks.CAT_RICE_MILL.get(), new Item.Properties().setId(ITEMS.key("cat_rice_mill")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> KITTY_HABITAT = ITEMS.register("kitty_habitat",
            () -> new BlockItem(ModBlocks.KITTY_HABITAT.get(), new Item.Properties().setId(ITEMS.key("kitty_habitat")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> FEEDING_STATION = ITEMS.register("feeding_station",
            () -> new BlockItem(ModBlocks.FEEDING_STATION.get(), new Item.Properties().setId(ITEMS.key("feeding_station")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> KITTY_WORK_STATION = ITEMS.register("kitty_work_station",
            () -> new BlockItem(ModBlocks.KITTY_WORK_STATION.get(), new Item.Properties().setId(ITEMS.key("kitty_work_station")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> TREAT_OVEN = ITEMS.register("treat_oven",
            () -> new BlockItem(ModBlocks.TREAT_OVEN.get(), new Item.Properties().setId(ITEMS.key("treat_oven")).useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> KITTEN_INCUBATOR = ITEMS.register("kitten_incubator",
            () -> new BlockItem(ModBlocks.KITTEN_INCUBATOR.get(), new Item.Properties().setId(ITEMS.key("kitten_incubator")).useBlockDescriptionPrefix()));

    // Spawn Egg
    public static final RegistryObject<Item> TALENTED_CAT_SPAWN_EGG = ITEMS.register("talented_cat_spawn_egg",
            () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key("talented_cat_spawn_egg")).spawnEgg(ModEntities.TALENTED_CAT.get())));
}
