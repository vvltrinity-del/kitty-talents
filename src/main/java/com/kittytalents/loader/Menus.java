package com.kittytalents.loader;

import com.kittytalents.loader.neoforge.common.extensions.IMenuTypeExtension;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Consumer;

/** Menus that send extra opening data to the client, as raw bytes the menu reads back from a buffer. */
public final class Menus {
    private Menus() {}

    public static <T extends AbstractContainerMenu> MenuType<T> create(IMenuTypeExtension.Factory<T> factory) {
        return new ExtendedScreenHandlerType<T, byte[]>((id, inventory, data) -> factory.create(id, inventory,
                new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), inventory.player.registryAccess())), ByteBufCodecs.BYTE_ARRAY);
    }

    public static void open(Player player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        extraData.accept(buf);
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        buf.release();
        player.openMenu(new ExtendedScreenHandlerFactory<byte[]>() {
            @Override public byte[] getScreenOpeningData(ServerPlayer p) { return data; }
            @Override public Component getDisplayName() { return provider.getDisplayName(); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) { return provider.createMenu(id, inventory, p); }
        });
    }

    /** A block's menu: the client reads the block's position. */
    public static void open(Player player, MenuProvider provider, BlockPos pos) {
        open(player, provider, buf -> buf.writeBlockPos(pos));
    }
}
