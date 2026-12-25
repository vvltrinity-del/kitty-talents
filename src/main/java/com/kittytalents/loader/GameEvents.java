package com.kittytalents.loader;

import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.common.util.FakePlayerFactory;
import com.kittytalents.loader.neoforge.event.AddReloadListenerEvent;
import com.kittytalents.loader.neoforge.event.OnDatapackSyncEvent;
import com.kittytalents.loader.neoforge.event.RegisterCommandsEvent;
import com.kittytalents.loader.neoforge.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerInteractEvent;
import com.kittytalents.loader.neoforge.event.level.BlockEvent;
import com.kittytalents.loader.neoforge.event.server.ServerStartedEvent;
import com.kittytalents.loader.neoforge.event.server.ServerStoppedEvent;
import com.kittytalents.loader.neoforge.event.server.ServerStoppingEvent;
import com.kittytalents.loader.neoforge.event.tick.LevelTickEvent;
import com.kittytalents.loader.neoforge.event.tick.ServerTickEvent;
import com.kittytalents.loader.neoforge.server.ServerLifecycleHooks;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

/** Passes Fabric's events on to {@link NeoForge#EVENT_BUS}. The ones Fabric doesn't have come from the mixins. */
public final class GameEvents {
    private GameEvents() {}

    public static void init() {
        NeoForge.EVENT_BUS.post(new AddReloadListenerEvent());
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> NeoForge.EVENT_BUS.post(new RegisterCommandsEvent(dispatcher)));

        ServerLifecycleEvents.SERVER_STARTING.register(ServerLifecycleHooks::setCurrentServer);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> NeoForge.EVENT_BUS.post(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> NeoForge.EVENT_BUS.post(new ServerStoppingEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
            FakePlayerFactory.clear();
            ServerLifecycleHooks.setCurrentServer(null);
        });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (joined) NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(player.server.getPlayerList(), player));
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(server.getPlayerList(), null));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> NeoForge.EVENT_BUS.post(new ServerTickEvent.Post(server)));
        ServerTickEvents.END_WORLD_TICK.register(level -> NeoForge.EVENT_BUS.post(new LevelTickEvent.Post(level)));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> NeoForge.EVENT_BUS.post(new EntityLeaveLevelEvent(entity, level)));
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, level) -> { if (be instanceof LoadAware l) l.onLoad(); });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, level) -> { if (be instanceof LoadAware l) l.onChunkUnloaded(); });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(player, alive)));
        UseItemCallback.EVENT.register((player, level, hand) -> NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player)).isCanceled()
                ? InteractionResultHolder.fail(player.getItemInHand(hand)) : InteractionResultHolder.pass(player.getItemInHand(hand)));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player)).isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) ->
                NeoForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player)).isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS);
        // AFTER: a claim mod may still refuse the break in BEFORE, and refused grass dropped catnip again and again.
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)));
    }
}
