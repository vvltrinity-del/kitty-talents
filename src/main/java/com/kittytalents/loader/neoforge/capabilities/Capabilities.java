package com.kittytalents.loader.neoforge.capabilities;

import com.kittytalents.loader.neoforge.energy.IEnergyStorage;
import com.kittytalents.loader.neoforge.items.IItemHandler;

public final class Capabilities {
    private Capabilities() {}

    public static final class ItemHandler {
        private ItemHandler() {}

        public static final BlockCapability<IItemHandler> BLOCK = new BlockCapability<>();
        public static final EntityCapability<IItemHandler> ENTITY = new EntityCapability<>();
        public static final EntityCapability<IItemHandler> ENTITY_AUTOMATION = new EntityCapability<>();
    }

    public static final class EnergyStorage {
        private EnergyStorage() {}

        public static final BlockCapability<IEnergyStorage> BLOCK = new BlockCapability<>();
    }
}
