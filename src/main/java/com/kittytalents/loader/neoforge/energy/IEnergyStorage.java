package com.kittytalents.loader.neoforge.energy;

/** Forge Energy (FE) storage. On Fabric it is internal only: no other mod reads it. */
public interface IEnergyStorage {
    int receiveEnergy(int maxReceive, boolean simulate);

    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
}
