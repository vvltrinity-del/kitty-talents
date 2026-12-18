package com.kittytalents.core.component;

import net.minecraft.nbt.CompoundTag;

/** Lifetime counters shown on the Stats tab. Server-authoritative; NBT keys unchanged from 2.0. */
public final class CatStatistics {
    private int totalKills, hostileKills, passiveKills;
    private float damageDealt, damageTaken;
    private double distanceTraveled;
    private int foodConsumed, blocksMined, pouncesPerformed, itemsRetrieved, creepersScared;
    private int healingProvided, timesPet, frenzyActivations;

    public void recordKill(boolean hostile) {
        totalKills++;
        if (hostile) hostileKills++; else passiveKills++;
    }
    public void addDamageDealt(float amount) { damageDealt += amount; }
    public void addDamageTaken(float amount) { damageTaken += amount; }
    public void addDistance(double blocks) { distanceTraveled += blocks; }
    public void addFoodConsumed(int amount) { foodConsumed += amount; }
    public void incrementBlocksMined() { blocksMined++; }
    public void incrementPounces() { pouncesPerformed++; }
    public void incrementItemsRetrieved() { itemsRetrieved++; }
    public void incrementCreepersScared() { creepersScared++; }
    public void addHealingProvided(int amount) { healingProvided += amount; }
    public void incrementTimesPet() { timesPet++; }
    public void incrementFrenzyActivations() { frenzyActivations++; }

    public int getTotalKills() { return totalKills; }
    public int getHostileKills() { return hostileKills; }
    public int getPassiveKills() { return passiveKills; }
    public float getDamageDealt() { return damageDealt; }
    public float getDamageTaken() { return damageTaken; }
    public double getDistanceTraveled() { return distanceTraveled; }
    public int getFoodConsumed() { return foodConsumed; }
    public int getBlocksMined() { return blocksMined; }
    public int getPouncesPerformed() { return pouncesPerformed; }
    public int getItemsRetrieved() { return itemsRetrieved; }
    public int getCreepersScared() { return creepersScared; }
    public int getHealingProvided() { return healingProvided; }
    public int getTimesPet() { return timesPet; }
    public int getFrenzyActivations() { return frenzyActivations; }

    public void reset() {
        totalKills = hostileKills = passiveKills = 0;
        damageDealt = damageTaken = 0.0F;
        distanceTraveled = 0.0D;
        foodConsumed = blocksMined = pouncesPerformed = itemsRetrieved = creepersScared = 0;
        healingProvided = timesPet = frenzyActivations = 0;
    }

    public void save(CompoundTag tag) {
        tag.putInt("TotalKills", totalKills);
        tag.putInt("HostileKills", hostileKills);
        tag.putInt("PassiveKills", passiveKills);
        tag.putFloat("DamageDealt", damageDealt);
        tag.putFloat("DamageTaken", damageTaken);
        tag.putDouble("DistanceTraveled", distanceTraveled);
        tag.putInt("FoodConsumed", foodConsumed);
        tag.putInt("BlocksMined", blocksMined);
        tag.putInt("PouncesPerformed", pouncesPerformed);
        tag.putInt("ItemsRetrieved", itemsRetrieved);
        tag.putInt("CreepersScared", creepersScared);
        tag.putInt("HealingProvided", healingProvided);
        tag.putInt("TimesPet", timesPet);
        tag.putInt("FrenzyActivations", frenzyActivations);
    }

    public void load(CompoundTag tag) {
        totalKills = tag.getIntOr("TotalKills", 0);
        hostileKills = tag.getIntOr("HostileKills", 0);
        passiveKills = tag.getIntOr("PassiveKills", 0);
        damageDealt = tag.getFloatOr("DamageDealt", 0f);
        damageTaken = tag.getFloatOr("DamageTaken", 0f);
        distanceTraveled = tag.getDoubleOr("DistanceTraveled", 0d);
        foodConsumed = tag.getIntOr("FoodConsumed", 0);
        blocksMined = tag.getIntOr("BlocksMined", 0);
        pouncesPerformed = tag.getIntOr("PouncesPerformed", 0);
        itemsRetrieved = tag.getIntOr("ItemsRetrieved", 0);
        creepersScared = tag.getIntOr("CreepersScared", 0);
        healingProvided = tag.getIntOr("HealingProvided", 0);
        timesPet = tag.getIntOr("TimesPet", 0);
        frenzyActivations = tag.getIntOr("FrenzyActivations", 0);
    }
}
