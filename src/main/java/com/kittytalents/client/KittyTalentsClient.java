package com.kittytalents.client;

import com.kittytalents.client.renderer.AccessoryItemRenderer;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.item.CatAccessoryItem;
import com.kittytalents.loader.client.ClientEvents;
import com.kittytalents.loader.client.ClientSubscribers;
import com.kittytalents.loader.fml.event.lifecycle.FMLClientSetupEvent;
import com.kittytalents.loader.neoforge.client.event.EntityRenderersEvent;
import com.kittytalents.loader.neoforge.client.event.RegisterClientReloadListenersEvent;
import com.kittytalents.loader.neoforge.client.event.RegisterGuiLayersEvent;
import com.kittytalents.loader.neoforge.client.event.RegisterKeyMappingsEvent;
import com.kittytalents.loader.neoforge.client.event.RegisterMenuScreensEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;

/** Fabric client entry point. */
public final class KittyTalentsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KittyTalentsClientConfig.SPEC.load("kittytalents-client.toml");
        ClientSubscribers.register();
        NeoForge.MOD_BUS.post(new EntityRenderersEvent.RegisterRenderers());
        NeoForge.MOD_BUS.post(new EntityRenderersEvent.RegisterLayerDefinitions());
        NeoForge.MOD_BUS.post(new RegisterMenuScreensEvent());
        NeoForge.MOD_BUS.post(new RegisterClientReloadListenersEvent());
        NeoForge.MOD_BUS.post(new RegisterGuiLayersEvent());
        NeoForge.MOD_BUS.post(new RegisterKeyMappingsEvent());
        NeoForge.MOD_BUS.post(new FMLClientSetupEvent());
        for (var item : ModItems.ITEMS.getEntries()) {
            if (item.get() instanceof CatAccessoryItem accessory) {
                BuiltinItemRendererRegistry.INSTANCE.register(accessory, (stack, context, pose, buffers, light, overlay) ->
                        AccessoryItemRenderer.get().renderByItem(stack, context, pose, buffers, light, overlay));
            }
        }
        ClientEvents.init();
    }
}
