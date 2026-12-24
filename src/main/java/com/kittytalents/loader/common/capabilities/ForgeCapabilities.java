package com.kittytalents.loader.common.capabilities;

import com.kittytalents.loader.energy.IEnergyStorage;
import com.kittytalents.loader.items.IItemHandler;

public final class ForgeCapabilities {
    private ForgeCapabilities() {}

    public static final Capability<IItemHandler> ITEM_HANDLER = new Capability<>("item_handler");
    public static final Capability<IEnergyStorage> ENERGY = new Capability<>("energy");
}
