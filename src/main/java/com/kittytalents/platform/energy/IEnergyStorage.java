package com.kittytalents.platform.energy;

/** Energy (FE) storage. Other mods reach it through {@link EnergyResources}. */
public interface IEnergyStorage {
    int receiveEnergy(int maxReceive, boolean simulate);

    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
}
