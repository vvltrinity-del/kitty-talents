package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import com.kittytalents.client.cinematics.CinematicsClientCommands;
import com.kittytalents.client.cinematics.CutsceneDirector;
import com.kittytalents.client.cinematics.ImpactFrameRenderer;
import com.kittytalents.client.gui.CatFoodBowlScreen;
import com.kittytalents.client.gui.CatPackScreen;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.client.gui.KittyHabitatScreen;
import com.kittytalents.client.gui.KittyWorkStationScreen;
import com.kittytalents.client.gui.TouchButtons;
import com.kittytalents.client.gui.TreatOvenScreen;
import com.kittytalents.client.hud.CompanionHud;
import com.kittytalents.client.hud.TwineHud;
import com.kittytalents.client.model.KTCatModel;
import com.kittytalents.client.renderer.CatArmorTextures;
import com.kittytalents.client.renderer.TalentedCatRenderer;
import com.kittytalents.client.twine.TwineBodyHider;
import com.kittytalents.client.twine.TwineInput;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.platform.event.TickEvent;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModMenus;
import com.kittytalents.util.NbtCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The client half of the mod; never loaded on a dedicated server. */
@Mod(value = KittyTalents.MODID, dist = Dist.CLIENT)
public final class KittyTalentsClient {
    public KittyTalentsClient(IEventBus modBus) {
        NbtCompat.clientRegistries = () -> {
            var level = Minecraft.getInstance().level;
            return level != null ? level.registryAccess() : null;
        };
        modBus.addListener(KittyTalentsClient::screens);
        modBus.addListener(KittyTalentsClient::renderers);
        modBus.addListener(KittyTalentsClient::layers);
        modBus.addListener(KittyTalentsClient::hud);
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> TwineInput.registerKeys(e::register));
        modBus.addListener(AddClientReloadListenersEvent.class, e -> e.addListener(id("cat_armor_textures"), CatArmorTextures.RELOAD_LISTENER));
        modBus.addListener(RegisterClientPayloadHandlersEvent.class,
                e -> e.register(PacketHandler.TO_CLIENT, (payload, ctx) -> payload.packet().handleClientPacket()));

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(RegisterClientCommandsEvent.class, e -> CinematicsClientCommands.register(e.getDispatcher()));
        bus.addListener(ScreenEvent.Init.Post.class, TouchButtons::onScreenInit);
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false, ClientTickEvent.Pre.class, e -> TwineInput.startTick(net.minecraft.client.Minecraft.getInstance()));
        bus.addListener(ClientTickEvent.Post.class, e -> {
            var post = new TickEvent.ClientTickEvent.Post();
            TwineInput.onClientTick(post);
            PortCheck.onClientTick(post);
        });
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            TwineInput.onLoggingOut();
            TwineBodyHider.onLogout();
        });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(KittyTalents.MODID, path);
    }

    private static void screens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CAT_TALENT_MENU.get(), CatTalentScreen::new);
        event.register(ModMenus.CAT_PACK_MENU.get(), CatPackScreen::new);
        event.register(ModMenus.CAT_FOOD_BOWL_MENU.get(), CatFoodBowlScreen::new);
        event.register(ModMenus.KITTY_HABITAT_MENU.get(), KittyHabitatScreen::new);
        event.register(ModMenus.KITTY_WORK_STATION_MENU.get(), KittyWorkStationScreen::new);
        event.register(ModMenus.TREAT_OVEN_MENU.get(), TreatOvenScreen::new);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TALENTED_CAT.get(), TalentedCatRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_TOY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FELINE_HISS_PROJECTILE.get(), ThrownItemRenderer::new);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(KTCatModel.MAIN, KTCatModel::createCatLayer);
        event.registerLayerDefinition(KTCatModel.COLLAR, KTCatModel::createCollarLayer);
        // Distinct sizes per slot: chest 0.30, leggings 0.20, boots 0.24, helmet 0.36 (no shared surfaces, no z-fighting).
        event.registerLayerDefinition(KTCatModel.ARMOR_OUTER, () -> KTCatModel.createArmorLayer(0.3F));
        event.registerLayerDefinition(KTCatModel.ARMOR_INNER, () -> KTCatModel.createArmorLayer(0.2F));
        event.registerLayerDefinition(KTCatModel.ARMOR_FEET, () -> KTCatModel.createArmorLayer(0.24F));
        event.registerLayerDefinition(KTCatModel.ARMOR_HEAD, () -> KTCatModel.createArmorLayer(0.36F));
    }

    private static void hud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(id("companion_hud"), CompanionHud.INSTANCE);
        event.registerAboveAll(id("twine_hud"), TwineHud.INSTANCE);
        event.registerAboveAll(id("paw_panel"), (g, dt) -> com.kittytalents.client.gui.PawPanel.render(g, dt.getGameTimeDeltaPartialTick(true)));
        event.registerAboveAll(id("impact_frames"), (g, dt) -> ImpactFrameRenderer.renderOverlay(g, dt.getGameTimeDeltaPartialTick(true)));
        event.registerAboveAll(id("cutscenes"), (g, dt) -> CutsceneDirector.renderOverlay(g, dt.getGameTimeDeltaPartialTick(true)));
    }
}
