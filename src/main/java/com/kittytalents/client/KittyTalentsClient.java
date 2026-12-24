package com.kittytalents.client;

import com.kittytalents.client.renderer.AccessoryItemRenderer;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.item.CatAccessoryItem;
import com.kittytalents.loader.client.ClientEvents;
import com.kittytalents.loader.client.ClientSubscribers;
import com.kittytalents.loader.fml.event.lifecycle.FMLClientSetupEvent;
import com.kittytalents.loader.client.event.EntityRenderersEvent;
import com.kittytalents.loader.client.event.RegisterClientReloadListenersEvent;
import com.kittytalents.loader.client.event.RegisterGuiOverlaysEvent;
import com.kittytalents.loader.client.event.RegisterKeyMappingsEvent;
import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;

/** Fabric client entry point. */
public final class KittyTalentsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KittyTalentsClientConfig.SPEC.load("kittytalents-client.toml");
        ClientSubscribers.register();
        MinecraftForge.MOD_BUS.fire(new EntityRenderersEvent.RegisterRenderers());
        MinecraftForge.MOD_BUS.fire(new EntityRenderersEvent.RegisterLayerDefinitions());
        MinecraftForge.MOD_BUS.fire(new RegisterClientReloadListenersEvent());
        MinecraftForge.MOD_BUS.fire(new RegisterGuiOverlaysEvent());
        MinecraftForge.MOD_BUS.fire(new RegisterKeyMappingsEvent());
        MinecraftForge.MOD_BUS.fire(new FMLClientSetupEvent());
        for (var item : ModItems.ITEMS.getEntries()) {
            if (item.get() instanceof CatAccessoryItem accessory) {
                BuiltinItemRendererRegistry.INSTANCE.register(accessory, (stack, context, pose, buffers, light, overlay) ->
                        AccessoryItemRenderer.get().renderByItem(stack, context, pose, buffers, light, overlay));
            }
        }
        ClientEvents.init();
    }
}
