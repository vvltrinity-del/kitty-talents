package com.kittytalents.loader.client;

import com.kittytalents.loader.neoforge.client.event.ClientPlayerNetworkEvent;
import com.kittytalents.loader.neoforge.client.event.ClientTickEvent;
import com.kittytalents.loader.neoforge.client.event.RegisterClientCommandsEvent;
import com.kittytalents.loader.neoforge.client.event.RenderGuiEvent;
import com.kittytalents.loader.neoforge.client.event.ScreenEvent;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.neoforge.network.PacketDistributor;
import com.kittytalents.loader.neoforge.network.handling.IPayloadContext;
import com.kittytalents.loader.neoforge.network.registration.PayloadRegistrar;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The client half of {@link com.kittytalents.loader.GameEvents}, and of the packets. */
public final class ClientEvents {
    private ClientEvents() {}

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(com.kittytalents.client.twine.TwineInput::startTick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> NeoForge.EVENT_BUS.post(new ClientTickEvent.Post()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> NeoForge.EVENT_BUS.post(new ClientPlayerNetworkEvent.LoggingOut())));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> NeoForge.EVENT_BUS.post(new EntityLeaveLevelEvent(entity, level)));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> NeoForge.EVENT_BUS.post(new RegisterClientCommandsEvent(dispatcher)));
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> NeoForge.EVENT_BUS.post(new ScreenEvent.Init.Post(screen)));
        HudRenderCallback.EVENT.register((graphics, delta) -> NeoForge.EVENT_BUS.post(new RenderGuiEvent.Post(graphics, delta)));

        // A server without the mod can't read the packets, so nothing is sent to it.
        PacketDistributor.toServer = p -> { if (ClientPlayNetworking.canSend(p.type())) ClientPlayNetworking.send(p); };
        PayloadRegistrar.CLIENT_BOUND.forEach(ClientEvents::receive);
    }

    private static <T extends CustomPacketPayload> void receive(PayloadRegistrar.ClientBound<T> packet) {
        ClientPlayNetworking.registerGlobalReceiver(packet.type(), (payload, ctx) ->
                packet.handler().accept(payload, new IPayloadContext(PacketFlow.CLIENTBOUND, ctx.player())));
    }
}
