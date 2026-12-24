package com.kittytalents.loader.neoforge.energy;

import com.kittytalents.loader.neoforge.common.util.INBTSerializable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;

public class EnergyStorage implements IEnergyStorage, INBTSerializable<Tag> {
    protected int energy;
    protected final int capacity;
    protected final int maxReceive;
    protected final int maxExtract;

    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (!canReceive() || toReceive <= 0) return 0;
        int received = Math.min(capacity - energy, Math.min(maxReceive, toReceive));
        if (!simulate) energy += received;
        return received;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (!canExtract() || toExtract <= 0) return 0;
        int extracted = Math.min(energy, Math.min(maxExtract, toExtract));
        if (!simulate) energy -= extracted;
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0;
    }

    @Override
    public Tag serializeNBT(HolderLookup.Provider registries) {
        return IntTag.valueOf(energy);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, Tag nbt) {
        if (nbt instanceof IntTag i) energy = Math.max(0, Math.min(capacity, i.getAsInt()));
    }
}
