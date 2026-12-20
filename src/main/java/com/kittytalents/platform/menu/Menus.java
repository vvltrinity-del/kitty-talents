package com.kittytalents.platform.menu;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Menus that carry extra opening data, the way Forge's IForgeMenuType and ServerPlayer#openMenu(provider, writer) did.
 * The data travels as raw bytes so the menus keep reading it from a FriendlyByteBuf.
 */
public final class Menus {
    private Menus() {}

    @FunctionalInterface
    public interface BufFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory, FriendlyByteBuf extraData);
    }

    public static <T extends AbstractContainerMenu> MenuType<T> create(BufFactory<T> factory) {
        return new ExtendedMenuType<T, byte[]>(
                (id, inventory, data) -> factory.create(id, inventory, new FriendlyByteBuf(Unpooled.wrappedBuffer(data))),
                ByteBufCodecs.BYTE_ARRAY);
    }

    /** Opens a menu whose client side is built from the bytes {@code extraData} writes. */
    public static void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        extraData.accept(buf);
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        buf.release();
        player.openMenu(new ExtendedMenuProvider<byte[]>() {
            @Override
            public byte[] getScreenOpeningData(ServerPlayer p) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return provider.createMenu(id, inventory, p);
            }
        });
    }

    /** Opens a block's menu; the client reads the block position. */
    public static void open(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        open(player, provider, buf -> buf.writeBlockPos(pos));
    }
}
