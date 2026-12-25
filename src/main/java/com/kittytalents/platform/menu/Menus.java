package com.kittytalents.platform.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;

import java.util.function.Consumer;

/** Menus that carry extra opening data for their client side. */
public final class Menus {
    private Menus() {}

    @FunctionalInterface
    public interface BufFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory, FriendlyByteBuf extraData);
    }

    public static <T extends AbstractContainerMenu> MenuType<T> create(BufFactory<T> factory) {
        return IMenuTypeExtension.create((id, inventory, data) -> factory.create(id, inventory, data));
    }

    /** Opens a menu whose client side is built from the bytes {@code extraData} writes. */
    public static void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
        player.openMenu(provider, buf -> extraData.accept(buf));
    }

    /** Opens a block's menu; the client reads the block position. */
    public static void open(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        open(player, provider, buf -> buf.writeBlockPos(pos));
    }
}
