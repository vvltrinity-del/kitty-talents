package com.kittytalents.platform.energy;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A machine's energy for other mods' cables; {@code changed} runs once a transfer is final. */
public final class EnergyResources extends SnapshotJournal<Integer> implements EnergyHandler {
    private final EnergyStorage storage;
    private final Runnable changed;

    public EnergyResources(EnergyStorage storage, Runnable changed) {
        this.storage = storage;
        this.changed = changed;
    }

    @Override
    protected Integer createSnapshot() { return storage.energy; }

    @Override
    protected void revertToSnapshot(Integer energy) { storage.energy = energy; }

    @Override
    protected void onRootCommit(Integer before) {
        if (before != storage.energy) changed.run();
    }

    @Override
    public long getAmountAsLong() { return storage.getEnergyStored(); }

    @Override
    public long getCapacityAsLong() { return storage.getMaxEnergyStored(); }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        if (storage.receiveEnergy(amount, true) <= 0) return 0;
        updateSnapshots(transaction);
        return storage.receiveEnergy(amount, false);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        if (storage.extractEnergy(amount, true) <= 0) return 0;
        updateSnapshots(transaction);
        return storage.extractEnergy(amount, false);
    }
}
