package com.kittytalents.loader.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.Consumer;

/** Opens menus that send extra opening data to the client. */
public final class NetworkHooks {
    private NetworkHooks() {}

    public static void openScreen(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
        player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override public void writeScreenOpeningData(ServerPlayer p, FriendlyByteBuf buf) { extraData.accept(buf); }
            @Override public Component getDisplayName() { return provider.getDisplayName(); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) { return provider.createMenu(id, inventory, p); }
        });
    }

    /** A block's menu: the client reads the block's position. */
    public static void openScreen(ServerPlayer player, MenuProvider provider, BlockPos pos) { openScreen(player, provider, buf -> buf.writeBlockPos(pos)); }
}
