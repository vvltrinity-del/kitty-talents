package com.kittytalents.loader.common.extensions;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class IForgeMenuType {
    private IForgeMenuType() {}

    @FunctionalInterface
    public interface Factory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory, FriendlyByteBuf extraData);
    }

    public static <T extends AbstractContainerMenu> MenuType<T> create(Factory<T> factory) { return new ExtendedScreenHandlerType<>(factory::create); }
}
