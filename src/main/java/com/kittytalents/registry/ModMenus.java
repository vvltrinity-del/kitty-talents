package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.kittytalents.inventory.CatPackMenu;
import com.kittytalents.inventory.CatTalentMenu;
import net.minecraft.world.inventory.MenuType;
import com.kittytalents.platform.registry.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import com.kittytalents.platform.registry.RegistryObject;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, KittyTalents.MODID);

    public static final RegistryObject<MenuType<CatTalentMenu>> CAT_TALENT_MENU =
            MENUS.register("cat_talent_menu", () -> com.kittytalents.platform.menu.Menus.create(CatTalentMenu::new));

    public static final RegistryObject<MenuType<CatPackMenu>> CAT_PACK_MENU =
            MENUS.register("cat_pack_menu", () -> com.kittytalents.platform.menu.Menus.create(CatPackMenu::new));

    public static final RegistryObject<MenuType<com.kittytalents.inventory.CatFoodBowlMenu>> CAT_FOOD_BOWL_MENU =
            MENUS.register("cat_food_bowl_menu", () -> com.kittytalents.platform.menu.Menus.create(com.kittytalents.inventory.CatFoodBowlMenu::new));

    public static final RegistryObject<MenuType<com.kittytalents.inventory.KittyHabitatMenu>> KITTY_HABITAT_MENU =
            MENUS.register("kitty_habitat_menu", () -> com.kittytalents.platform.menu.Menus.create(com.kittytalents.inventory.KittyHabitatMenu::new));

    public static final RegistryObject<MenuType<com.kittytalents.inventory.KittyWorkStationMenu>> KITTY_WORK_STATION_MENU =
            MENUS.register("kitty_work_station_menu", () -> com.kittytalents.platform.menu.Menus.create(com.kittytalents.inventory.KittyWorkStationMenu::new));

    public static final RegistryObject<MenuType<com.kittytalents.inventory.TreatOvenMenu>> TREAT_OVEN_MENU =
            MENUS.register("treat_oven_menu", () -> com.kittytalents.platform.menu.Menus.create(com.kittytalents.inventory.TreatOvenMenu::new));
}
