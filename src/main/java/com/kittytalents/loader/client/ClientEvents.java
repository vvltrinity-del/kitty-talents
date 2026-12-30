package com.kittytalents.loader.client;

import com.kittytalents.loader.client.event.ClientPlayerNetworkEvent;
import com.kittytalents.loader.client.event.RegisterClientCommandsEvent;
import com.kittytalents.loader.client.event.RenderGuiEvent;
import com.kittytalents.loader.client.event.ScreenEvent;
import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.event.TickEvent;
import com.kittytalents.loader.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.network.NetworkDirection;
import com.kittytalents.loader.network.NetworkEvent;
import com.kittytalents.loader.network.simple.SimpleChannel;
import com.kittytalents.network.PacketHandler;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

/** The client half of {@link com.kittytalents.loader.GameEvents}, and of the packets. */
public final class ClientEvents {
    private ClientEvents() {}

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(com.kittytalents.client.twine.TwineInput::startTick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> MinecraftForge.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> MinecraftForge.EVENT_BUS.post(new ClientPlayerNetworkEvent.LoggingOut())));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> MinecraftForge.EVENT_BUS.post(new EntityLeaveLevelEvent(entity, level)));
        ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, level) -> be.ktInvalidateCaps());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> MinecraftForge.EVENT_BUS.post(new RegisterClientCommandsEvent(dispatcher)));
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> MinecraftForge.EVENT_BUS.post(new ScreenEvent.Init.Post(screen)));
        HudRenderCallback.EVENT.register((graphics, partialTick) -> MinecraftForge.EVENT_BUS.post(new RenderGuiEvent.Post(graphics, partialTick)));

        SimpleChannel channel = PacketHandler.INSTANCE;
        // A server without the mod can't read the packets, so nothing is sent to it.
        SimpleChannel.toServer = buf -> { if (ClientPlayNetworking.canSend(channel.name())) ClientPlayNetworking.send(channel.name(), buf); };
        ClientPlayNetworking.registerGlobalReceiver(channel.name(), (mc, listener, buf, response) ->
                mc.execute(channel.read(buf, new NetworkEvent.Context(NetworkDirection.PLAY_TO_CLIENT, null))));
    }
}
