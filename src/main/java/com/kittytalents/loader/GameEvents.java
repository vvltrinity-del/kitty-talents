package com.kittytalents.loader;

import com.kittytalents.loader.common.MinecraftForge;
import com.kittytalents.loader.common.util.FakePlayerFactory;
import com.kittytalents.loader.event.AddReloadListenerEvent;
import com.kittytalents.loader.event.OnDatapackSyncEvent;
import com.kittytalents.loader.event.RegisterCommandsEvent;
import com.kittytalents.loader.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.event.entity.player.PlayerEvent;
import com.kittytalents.loader.event.entity.player.PlayerInteractEvent;
import com.kittytalents.loader.event.level.BlockEvent;
import com.kittytalents.loader.event.server.ServerStartedEvent;
import com.kittytalents.loader.event.server.ServerStoppedEvent;
import com.kittytalents.loader.event.server.ServerStoppingEvent;
import com.kittytalents.loader.event.TickEvent;
import com.kittytalents.loader.common.capabilities.ForgeCapabilities;
import com.kittytalents.loader.items.IItemHandlerModifiable;
import com.kittytalents.loader.transfer.HandlerItemStorage;
import com.kittytalents.registry.ModBlockEntities;
import com.kittytalents.loader.server.ServerLifecycleHooks;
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
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

/** Passes Fabric's events on to {@link MinecraftForge#EVENT_BUS}. The ones Fabric doesn't have come from the mixins. */
public final class GameEvents {
    private GameEvents() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.fire(new AddReloadListenerEvent());
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> MinecraftForge.EVENT_BUS.fire(new RegisterCommandsEvent(dispatcher)));

        ServerLifecycleEvents.SERVER_STARTING.register(ServerLifecycleHooks::setCurrentServer);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> MinecraftForge.EVENT_BUS.fire(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> MinecraftForge.EVENT_BUS.fire(new ServerStoppingEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            MinecraftForge.EVENT_BUS.fire(new ServerStoppedEvent(server));
            FakePlayerFactory.clear();
            ServerLifecycleHooks.setCurrentServer(null);
        });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (joined) MinecraftForge.EVENT_BUS.fire(new OnDatapackSyncEvent(player.server.getPlayerList(), player));
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) MinecraftForge.EVENT_BUS.fire(new OnDatapackSyncEvent(server.getPlayerList(), null));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> MinecraftForge.EVENT_BUS.fire(new TickEvent.ServerTickEvent(server, TickEvent.Phase.END)));
        ServerTickEvents.END_WORLD_TICK.register(level -> MinecraftForge.EVENT_BUS.fire(new TickEvent.LevelTickEvent(level, TickEvent.Phase.END)));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> MinecraftForge.EVENT_BUS.fire(new EntityLeaveLevelEvent(entity, level)));
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, level) -> be.ktOnLoad());
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, level) -> {
            be.ktOnChunkUnloaded();
            be.ktInvalidateCaps();
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(player, alive)));
        UseItemCallback.EVENT.register((player, level, hand) -> MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player))
                ? InteractionResultHolder.fail(player.getItemInHand(hand)) : InteractionResultHolder.pass(player.getItemInHand(hand)));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player)) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) ->
                MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player)) ? InteractionResult.FAIL : InteractionResult.PASS);
        // AFTER: a claim mod may still refuse the break in BEFORE, and refused grass dropped catnip again and again.
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)));
    }

    /** The blocks' inventories become Fabric item storages, so hoppers and other mods' pipes reach them, side by side. */
    public static void registerStorages() {
        for (var type : ModBlockEntities.BLOCK_ENTITIES.getEntries()) {
            ItemStorage.SIDED.registerForBlockEntities((be, side) ->
                    be.ktCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null) instanceof IItemHandlerModifiable items ? new HandlerItemStorage(items) : null, type.get());
        }
    }
}
