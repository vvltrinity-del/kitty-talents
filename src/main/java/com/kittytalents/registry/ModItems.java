package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.kittytalents.item.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import com.kittytalents.loader.neoforge.common.DeferredSpawnEggItem;
import com.kittytalents.loader.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import com.kittytalents.loader.neoforge.registries.DeferredHolder;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, KittyTalents.MODID);

    // Treat Progression
    public static final DeferredHolder<Item, Item> CATNIP = ITEMS.register("catnip",
            () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> CATNIP_TREAT = ITEMS.register("catnip_treat",
            () -> new CatTreatItem(new Item.Properties(), 1, 20));

    public static final DeferredHolder<Item, Item> SUPER_CATNIP_TREAT = ITEMS.register("super_catnip_treat",
            () -> new CatTreatItem(new Item.Properties().rarity(Rarity.UNCOMMON), 21, 40));

    public static final DeferredHolder<Item, Item> MASTER_CATNIP_TREAT = ITEMS.register("master_catnip_treat",
            () -> new CatTreatItem(new Item.Properties().rarity(Rarity.RARE), 41, 60));

    public static final DeferredHolder<Item, Item> DIRE_TREAT = ITEMS.register("dire_treat",
            () -> new CatTreatItem(new Item.Properties().rarity(Rarity.EPIC), 61, 100));

    public static final DeferredHolder<Item, Item> AMNESIA_TREAT = ITEMS.register("amnesia_treat",
            () -> new AmnesiaTreatItem(new Item.Properties().rarity(Rarity.RARE)));

    // Tools & Utility
    public static final DeferredHolder<Item, Item> PRODUCER_STICK = ITEMS.register("producer_stick",
            () -> new com.kittytalents.item.ProducerStickItem(new Item.Properties()));

    public static final DeferredHolder<Item, Item> KITTY_WHISTLE = ITEMS.register("kitty_whistle",
            () -> new KittyWhistleItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> KITTY_TRACKER = ITEMS.register("kitty_tracker",
            () -> new KittyTrackerItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> CAT_CARRIER = ITEMS.register("cat_carrier",
            () -> new CatCarrierItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> CAT_LASER_POINTER = ITEMS.register("cat_laser_pointer",
            () -> new CatLaserPointerItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> WARM_MILK = ITEMS.register("warm_milk",
            () -> new WarmMilkItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> CAT_COLLAR = ITEMS.register("cat_collar",
            () -> new CatCollarItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> GROOMING_SHEARS = ITEMS.register("grooming_shears",
            () -> new GroomingShearsItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> TREAT_BAG = ITEMS.register("treat_bag",
            () -> new CatnipTreatBagItem(new Item.Properties().stacksTo(1)));

    // Toys
    public static final DeferredHolder<Item, Item> YARN_BALL = ITEMS.register("yarn_ball",
            () -> new YarnBallItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> FEATHER_TOY = ITEMS.register("feather_toy",
            () -> new FeatherToyItem(new Item.Properties().stacksTo(1)));

    // Culinary & Nutrition
    public static final DeferredHolder<Item, Item> CATNIP_COOKIE = ITEMS.register("catnip_cookie",
            () -> new CatFoodItem(new Item.Properties(), 20, 2.0F, "A tasty biscuit baked with fresh catnip."));

    public static final DeferredHolder<Item, Item> SALMON_SUSHI = ITEMS.register("salmon_sushi",
            () -> new CatFoodItem(new Item.Properties(), 40, 5.0F, "Delicate salmon sushi roll beloved by cats."));

    public static final DeferredHolder<Item, Item> TUNA_BOWL = ITEMS.register("tuna_bowl",
            () -> new CatFoodItem(new Item.Properties(), 60, 8.0F, "Hearty bowl of fresh tuna chunks in broth."));

    public static final DeferredHolder<Item, Item> PREMIUM_FEAST = ITEMS.register("premium_feast",
            () -> new CatFoodItem(new Item.Properties().rarity(Rarity.EPIC), 100, 15.0F, "The ultimate gourmet feast for champion battle cats."));

    public static final DeferredHolder<Item, Item> DEEP_FRIED_CHICKEN = ITEMS.register("deep_fried_chicken",
            () -> new DeepFriedChickenItem(new Item.Properties()));
    /** 5.0: marks bases and gives cats guard posts. */
    public static final DeferredHolder<Item, Item> BASE_PIN = ITEMS.register("base_pin",
            () -> new com.kittytalents.item.BasePinItem(new Item.Properties()));
    /** 5.0: the top meal (Deep Fried Chicken + Steamed Rice Bowl). */
    public static final DeferredHolder<Item, Item> CHICKEN_AND_RICE = ITEMS.register("chicken_and_rice",
            () -> new DeepFriedChickenItem(new Item.Properties(), DeepFriedChickenItem.CHICKEN_AND_RICE));
    /** Six servings of Deep Fried Chicken. */
    public static final DeferredHolder<Item, Item> DEEP_FRIED_CHICKEN_BUCKET = ITEMS.register("deep_fried_chicken_bucket",
            () -> new com.kittytalents.item.ChickenBucketItem(new Item.Properties()));

    // Milk Buckets
    public static final DeferredHolder<Item, Item> CATNIP_BUCKET = ITEMS.register("catnip_bucket",
            () -> new CatnipBucketItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> CATNIP_MILK_BUCKET = ITEMS.register("catnip_milk_bucket",
            () -> new CatnipMilkBucketItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, Item> CATNIP_RESPEC_ELIXIR = ITEMS.register("catnip_respec_elixir",
            () -> new CatnipRespecElixirItem(new Item.Properties()));

    // Wearable Accessories
    public static final DeferredHolder<Item, Item> WITCH_HAT = ITEMS.register("witch_hat",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.HAT));

    public static final DeferredHolder<Item, Item> TOP_HAT = ITEMS.register("top_hat",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.HAT));

    public static final DeferredHolder<Item, Item> BOWTIE = ITEMS.register("bowtie",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.BOW));

    public static final DeferredHolder<Item, Item> HERO_CAPE = ITEMS.register("hero_cape",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.CAPE));

    public static final DeferredHolder<Item, Item> FELINE_GOGGLES = ITEMS.register("feline_goggles",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.GLASSES));

    public static final DeferredHolder<Item, Item> CROWN = ITEMS.register("crown",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.HAT));

    public static final DeferredHolder<Item, Item> HALO = ITEMS.register("halo",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.HAT));

    public static final DeferredHolder<Item, Item> ANGEL_WINGS = ITEMS.register("angel_wings",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.CAPE));

    public static final DeferredHolder<Item, Item> CAT_SCARF = ITEMS.register("cat_scarf",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1), CatAccessoryItem.AccessoryType.BOW));

    public static final DeferredHolder<Item, Item> PHANTOM_MASK = ITEMS.register("phantom_mask",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.GLASSES));

    // 6.0 Wearable Accessories
    public static final DeferredHolder<Item, Item> TACTICAL_VISOR = ITEMS.register("tactical_visor",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), CatAccessoryItem.AccessoryType.GLASSES));

    public static final DeferredHolder<Item, Item> KITSUNE_MASK = ITEMS.register("kitsune_mask",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), CatAccessoryItem.AccessoryType.GLASSES));

    public static final DeferredHolder<Item, Item> COMBAT_BANDANA = ITEMS.register("combat_bandana",
            () -> new CatAccessoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), CatAccessoryItem.AccessoryType.BOW));

    // Additional Toys & Interactive Items
    public static final DeferredHolder<Item, Item> TOY_MOUSE = ITEMS.register("toy_mouse",
            () -> new YarnBallItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> CAT_BALL = ITEMS.register("cat_ball",
            () -> new YarnBallItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> TOY_FISH = ITEMS.register("toy_fish",
            () -> new YarnBallItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> FRISBEE = ITEMS.register("frisbee",
            () -> new YarnBallItem(new Item.Properties().stacksTo(16)));

    // Locator & Care Items
    public static final DeferredHolder<Item, Item> EMPTY_LOCATOR_ORB = ITEMS.register("empty_locator_orb",
            () -> new EmptyLocatorOrbItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> FELINE_LOCATOR_ORB = ITEMS.register("feline_locator_orb",
            () -> new FelineLocatorOrbItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, Item> BREEDING_CATNIP = ITEMS.register("breeding_catnip",
            () -> new BreedingCatnipItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> SPIRIT_CATNIP = ITEMS.register("spirit_catnip",
            () -> new SpiritCatnipItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final DeferredHolder<Item, Item> FELINE_WRAP = ITEMS.register("feline_wrap",
            () -> new FelineWrapItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> HEALING_TREAT = ITEMS.register("healing_treat",
            () -> new HealingTreatItem(new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Item, Item> GENDER_RIBBON = ITEMS.register("gender_ribbon",
            () -> new GenderRibbonItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> KITTY_WORK_CLIPBOARD = ITEMS.register("kitty_work_clipboard",
            () -> new com.kittytalents.item.KittyWorkClipboardItem(new Item.Properties()));

    public static final DeferredHolder<Item, Item> VARIANT_CHART = ITEMS.register("variant_chart",
            () -> new com.kittytalents.item.VariantChartItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CAT_FIELD_GUIDE = ITEMS.register("cat_field_guide",
            () -> new com.kittytalents.item.CatFieldGuideItem(new Item.Properties()));

    // Culinary & Crafting Items
    public static final DeferredHolder<Item, Item> RICE_GRAIN = ITEMS.register("rice_grain",
            () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> RICE_BOWL = ITEMS.register("rice_bowl",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build()).stacksTo(16)));

    // Productive Cats System Items & Upgrades
    public static final DeferredHolder<Item, Item> RESOURCE_CATALYST = ITEMS.register("resource_catalyst",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> CATNIP_CATALYST = ITEMS.register("catnip_catalyst",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> ORE_ESSENCE = ITEMS.register("ore_essence",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_1 = ITEMS.register("upgrade_productivity_1",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.BASIC));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_2 = ITEMS.register("upgrade_productivity_2",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.IMPROVED));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_3 = ITEMS.register("upgrade_productivity_3",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.ADVANCED));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_4 = ITEMS.register("upgrade_productivity_4",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.SUPERIOR));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_5 = ITEMS.register("upgrade_productivity_5",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.MASTER));

    public static final DeferredHolder<Item, Item> UPGRADE_PRODUCTIVITY_6 = ITEMS.register("upgrade_productivity_6",
            () -> new ProductivityUpgradeItem(new Item.Properties(), ProductivityUpgradeItem.Tier.DIRE));

    /** 5.1: Habitat upgrade that smelts the raw ores a worker produces (one is enough, so it doesn't stack). */
    public static final DeferredHolder<Item, Item> UPGRADE_SMELTER = ITEMS.register("upgrade_smelter",
            () -> new SmelterUpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // Craftable Production Tier Upgrade Treats
    public static final DeferredHolder<Item, Item> COAL_CAT_TREAT = ITEMS.register("coal_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.STANDARD, com.kittytalents.entity.ProductionTier.COAL, Rarity.COMMON));

    public static final DeferredHolder<Item, Item> COPPER_CAT_TREAT = ITEMS.register("copper_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.COAL, com.kittytalents.entity.ProductionTier.COPPER, Rarity.COMMON));

    public static final DeferredHolder<Item, Item> IRON_CAT_TREAT = ITEMS.register("iron_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.COPPER, com.kittytalents.entity.ProductionTier.IRON, Rarity.UNCOMMON));

    public static final DeferredHolder<Item, Item> GOLD_CAT_TREAT = ITEMS.register("gold_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.IRON, com.kittytalents.entity.ProductionTier.GOLD, Rarity.UNCOMMON));

    public static final DeferredHolder<Item, Item> LAPIS_CAT_TREAT = ITEMS.register("lapis_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.GOLD, com.kittytalents.entity.ProductionTier.LAPIS, Rarity.UNCOMMON));

    public static final DeferredHolder<Item, Item> REDSTONE_CAT_TREAT = ITEMS.register("redstone_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.LAPIS, com.kittytalents.entity.ProductionTier.REDSTONE, Rarity.UNCOMMON));

    public static final DeferredHolder<Item, Item> EMERALD_CAT_TREAT = ITEMS.register("emerald_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.REDSTONE, com.kittytalents.entity.ProductionTier.EMERALD, Rarity.RARE));

    public static final DeferredHolder<Item, Item> DIAMOND_CAT_TREAT = ITEMS.register("diamond_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.EMERALD, com.kittytalents.entity.ProductionTier.DIAMOND, Rarity.RARE));

    public static final DeferredHolder<Item, Item> NETHERITE_CAT_TREAT = ITEMS.register("netherite_cat_treat",
            () -> new TierUpgradeTreatItem(new Item.Properties(), com.kittytalents.entity.ProductionTier.DIAMOND, com.kittytalents.entity.ProductionTier.NETHERITE, Rarity.EPIC));

    // Blocks
    /** Placed as a pair (upper half too), like a door. */
    public static final DeferredHolder<Item, Item> CAT_TREE = ITEMS.register("cat_tree",
            () -> new net.minecraft.world.item.DoubleHighBlockItem(ModBlocks.CAT_TREE.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> CAT_FOOD_BOWL = ITEMS.register("cat_food_bowl",
            () -> new ItemFoodBowl(ModBlocks.CAT_FOOD_BOWL.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> CAT_SCRATCHER = ITEMS.register("cat_scratcher",
            () -> new BlockItem(ModBlocks.CAT_SCRATCHER.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> CAT_BED = ITEMS.register("cat_bed",
            () -> new BlockItem(ModBlocks.CAT_BED.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> CAT_BATH = ITEMS.register("cat_bath",
            () -> new BlockItem(ModBlocks.CAT_BATH.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> CAT_RICE_MILL = ITEMS.register("cat_rice_mill",
            () -> new BlockItem(ModBlocks.CAT_RICE_MILL.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> KITTY_HABITAT = ITEMS.register("kitty_habitat",
            () -> new BlockItem(ModBlocks.KITTY_HABITAT.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> FEEDING_STATION = ITEMS.register("feeding_station",
            () -> new BlockItem(ModBlocks.FEEDING_STATION.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> KITTY_WORK_STATION = ITEMS.register("kitty_work_station",
            () -> new BlockItem(ModBlocks.KITTY_WORK_STATION.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> TREAT_OVEN = ITEMS.register("treat_oven",
            () -> new BlockItem(ModBlocks.TREAT_OVEN.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> KITTEN_INCUBATOR = ITEMS.register("kitten_incubator",
            () -> new BlockItem(ModBlocks.KITTEN_INCUBATOR.get(), new Item.Properties()));

    // Spawn Egg
    public static final DeferredHolder<Item, Item> TALENTED_CAT_SPAWN_EGG = ITEMS.register("talented_cat_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.TALENTED_CAT, 0xefd3a2, 0xd07c42, new Item.Properties()));
}
