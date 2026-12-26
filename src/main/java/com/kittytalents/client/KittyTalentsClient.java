package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.gui.CatFoodBowlScreen;
import com.kittytalents.client.gui.CatPackScreen;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.client.gui.KittyHabitatScreen;
import com.kittytalents.client.gui.KittyWorkStationScreen;
import com.kittytalents.client.gui.TreatOvenScreen;
import com.kittytalents.client.hud.CompanionHud;
import com.kittytalents.client.hud.TwineHud;
import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.client.network.ClientNetworking;
import com.kittytalents.client.renderer.TalentedCatRenderer;
import com.kittytalents.client.twine.TwineBodyHider;
import com.kittytalents.client.twine.TwineInput;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.platform.event.TickEvent;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModMenus;
import com.kittytalents.util.NbtCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;

public final class KittyTalentsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KittyTalentsClientConfig.SPEC.load("kittytalents-client.toml");
        NbtCompat.clientRegistries = () -> {
            var level = Minecraft.getInstance().level;
            return level != null ? level.registryAccess() : null;
        };

        MenuScreens.register(ModMenus.CAT_TALENT_MENU.get(), CatTalentScreen::new);
        MenuScreens.register(ModMenus.CAT_PACK_MENU.get(), CatPackScreen::new);
        MenuScreens.register(ModMenus.CAT_FOOD_BOWL_MENU.get(), CatFoodBowlScreen::new);
        MenuScreens.register(ModMenus.KITTY_HABITAT_MENU.get(), KittyHabitatScreen::new);
        MenuScreens.register(ModMenus.KITTY_WORK_STATION_MENU.get(), KittyWorkStationScreen::new);
        MenuScreens.register(ModMenus.TREAT_OVEN_MENU.get(), TreatOvenScreen::new);

        EntityRendererRegistry.register(ModEntities.TALENTED_CAT.get(), TalentedCatRenderer::new);
        EntityRendererRegistry.register(ModEntities.THROWN_TOY.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntities.FELINE_HISS_PROJECTILE.get(), ThrownItemRenderer::new);

        ModelLayerRegistry.registerModelLayer(KTCatModel.MAIN, KTCatModel::createCatLayer);
        ModelLayerRegistry.registerModelLayer(KTCatModel.COLLAR, KTCatModel::createCollarLayer);
        ModelLayerRegistry.registerModelLayer(KTCatModel.ARMOR_OUTER, () -> KTCatModel.createArmorLayer(0.3F));
        ModelLayerRegistry.registerModelLayer(KTCatModel.ARMOR_INNER, () -> KTCatModel.createArmorLayer(0.2F));
        ModelLayerRegistry.registerModelLayer(KTCatModel.ARMOR_FEET, () -> KTCatModel.createArmorLayer(0.24F));
        ModelLayerRegistry.registerModelLayer(KTCatModel.ARMOR_HEAD, () -> KTCatModel.createArmorLayer(0.36F));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "companion_hud"), CompanionHud.INSTANCE);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "twine_hud"), TwineHud.INSTANCE);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "paw_panel"),
                (g, dt) -> com.kittytalents.client.gui.PawPanel.render(g, dt.getGameTimeDeltaPartialTick(true)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "impact_frames"),
                (g, dt) -> com.kittytalents.client.cinematics.ImpactFrameRenderer.renderOverlay(g, dt.getGameTimeDeltaPartialTick(true)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "cutscenes"),
                (g, dt) -> com.kittytalents.client.cinematics.CutsceneDirector.renderOverlay(g, dt.getGameTimeDeltaPartialTick(true)));

        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, context) -> com.kittytalents.client.cinematics.CinematicsClientCommands.register(dispatcher));
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
                .registerReloadListener(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "cat_armor_textures"),
                        com.kittytalents.client.renderer.CatArmorTextures.RELOAD_LISTENER);

        TwineInput.registerKeys(KeyMappingHelper::registerKeyMapping);
        ClientNetworking.init();
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> com.kittytalents.client.gui.TouchButtons.onScreenInit(screen));

        ClientTickEvents.START_CLIENT_TICK.register(com.kittytalents.client.gui.PawPanel::readHotbar);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var post = new TickEvent.ClientTickEvent.Post();
            TwineInput.onClientTick(post);
            PortCheck.onClientTick(post);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TwineInput.onLoggingOut();
            TwineBodyHider.onLogout();
        });
    }
}
