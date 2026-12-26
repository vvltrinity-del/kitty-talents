package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.gui.CatPackScreen;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.client.renderer.TalentedCatRenderer;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModMenus;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.loader.neoforge.client.event.EntityRenderersEvent;
import com.kittytalents.loader.bus.api.SubscribeEvent;
import com.kittytalents.loader.fml.event.lifecycle.FMLClientSetupEvent;

@com.kittytalents.loader.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, bus = com.kittytalents.loader.fml.common.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.register(com.kittytalents.client.cinematics.ImpactFrameRenderer.class);
            com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.register(com.kittytalents.client.cinematics.CutsceneDirector.class);
            com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.register(com.kittytalents.client.cinematics.CatAnimationRenderer.class);
            com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.register(com.kittytalents.client.cinematics.GeckoLibReloadBridge.class);
            com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.register(com.kittytalents.client.cinematics.CinematicsClientCommands.class);
        });
    }

    @SubscribeEvent
    public static void registerScreens(com.kittytalents.loader.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(ModMenus.CAT_TALENT_MENU.get(), CatTalentScreen::new);
        event.register(ModMenus.CAT_PACK_MENU.get(), CatPackScreen::new);
        event.register(ModMenus.CAT_FOOD_BOWL_MENU.get(), com.kittytalents.client.gui.CatFoodBowlScreen::new);
        event.register(ModMenus.KITTY_HABITAT_MENU.get(), com.kittytalents.client.gui.KittyHabitatScreen::new);
        event.register(ModMenus.KITTY_WORK_STATION_MENU.get(), com.kittytalents.client.gui.KittyWorkStationScreen::new);
        event.register(ModMenus.TREAT_OVEN_MENU.get(), com.kittytalents.client.gui.TreatOvenScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TALENTED_CAT.get(), TalentedCatRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_TOY.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FELINE_HISS_PROJECTILE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.MAIN, com.kittytalents.client.model.KTCatModel::createCatLayer);
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.COLLAR, com.kittytalents.client.model.KTCatModel::createCollarLayer);
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.ARMOR_OUTER, () -> com.kittytalents.client.model.KTCatModel.createArmorLayer(0.3F));
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.ARMOR_INNER, () -> com.kittytalents.client.model.KTCatModel.createArmorLayer(0.2F));
        // Distinct sizes per slot: chest 0.30, leggings 0.20, boots 0.24, helmet 0.36 (no shared surfaces -> no z-fighting).
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.ARMOR_FEET, () -> com.kittytalents.client.model.KTCatModel.createArmorLayer(0.24F));
        event.registerLayerDefinition(com.kittytalents.client.model.KTCatModel.ARMOR_HEAD, () -> com.kittytalents.client.model.KTCatModel.createArmorLayer(0.36F));
    }

    @SubscribeEvent
    public static void registerReloadListeners(com.kittytalents.loader.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(com.kittytalents.client.renderer.CatArmorTextures.RELOAD_LISTENER);
    }

    /** Closes an open menu properly first. With setScreen alone the next inventory screen ignored every click. */
    public static void leaveMenu() {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && player.containerMenu != player.inventoryMenu) player.closeContainer();
    }

    public static void openWhistleScreen() {
        leaveMenu();
        net.minecraft.client.Minecraft.getInstance().setScreen(new com.kittytalents.client.gui.KittyWhistleScreen());
    }

    @SubscribeEvent
    public static void registerOverlays(com.kittytalents.loader.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAbove(com.kittytalents.loader.neoforge.client.gui.VanillaGuiLayers.HOTBAR, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "companion_hud"),
                com.kittytalents.client.hud.CompanionHud.INSTANCE);
        event.registerAbove(com.kittytalents.loader.neoforge.client.gui.VanillaGuiLayers.HOTBAR, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "twine_hud"),
                com.kittytalents.client.hud.TwineHud.INSTANCE);
        event.registerAbove(com.kittytalents.loader.neoforge.client.gui.VanillaGuiLayers.HOTBAR, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "paw_panel"),
                (g, delta) -> com.kittytalents.client.gui.PawPanel.render(g, delta.getGameTimeDeltaPartialTick(true)));
    }

    @SubscribeEvent
    public static void registerKeyMappings(com.kittytalents.loader.neoforge.client.event.RegisterKeyMappingsEvent event) {
        com.kittytalents.client.twine.TwineInput.registerKeys(event);
    }
}
