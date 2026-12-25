package com.kittytalents.combat.status;

import com.kittytalents.combat.FelineStatusType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class FelineStatusHolder implements IFelineStatusCapability {
    public static class StatusEntry {
        public int ticks;
        public int power;
        /** Who caused it, for the kill credit; may be null. */
        public java.util.UUID by;

        public StatusEntry(int ticks, int power) {
            this.ticks = ticks;
            this.power = power;
        }
    }

    private final Map<FelineStatusType, StatusEntry> active = new EnumMap<>(FelineStatusType.class);

    /** Attachment codec helpers: the holder saves as its active-status tag. */
    public static FelineStatusHolder fromTag(CompoundTag tag) {
        FelineStatusHolder h = new FelineStatusHolder();
        h.deserializeNBT(null, tag);
        return h;
    }

    public CompoundTag toTag() {
        return serializeNBT(null);
    }

    @Override
    public void apply(FelineStatusType status, int power, int durationTicks, @javax.annotation.Nullable java.util.UUID by) {
        if (status == null) return;
        int cappedDuration = Math.min(status.getMaxDurationTicks(), Math.max(20, durationTicks));
        int cappedPower = Math.min(status.getMaxPower(), Math.max(1, power));
        StatusEntry entry = new StatusEntry(cappedDuration, cappedPower);
        entry.by = by;
        active.put(status, entry);
    }

    @Override
    public java.util.UUID getSource(FelineStatusType status) {
        StatusEntry entry = active.get(status);
        return entry == null ? null : entry.by;
    }

    @Override
    public boolean has(FelineStatusType status) {
        if (status == null) return false;
        StatusEntry entry = active.get(status);
        return entry != null && entry.ticks > 0;
    }

    @Override
    public int getPower(FelineStatusType status) {
        if (status == null) return 0;
        StatusEntry entry = active.get(status);
        return entry != null && entry.ticks > 0 ? entry.power : 0;
    }

    @Override
    public void remove(FelineStatusType status) {
        if (status != null) {
            active.remove(status);
        }
    }

    @Override
    public void clear() {
        active.clear();
    }

    @Override
    public boolean isEmpty() {
        return active.isEmpty();
    }

    @Override
    public CompoundTag getActiveStatuses() {
        if (active.isEmpty()) return new CompoundTag();
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<FelineStatusType, StatusEntry> e : active.entrySet()) {
            if (e.getValue().ticks > 0) {
                CompoundTag sub = new CompoundTag();
                sub.putInt("Ticks", e.getValue().ticks);
                sub.putInt("Power", e.getValue().power);
                if (e.getValue().by != null) sub.putString("By", e.getValue().by.toString());
                tag.put(e.getKey().name(), sub);
            }
        }
        return tag;
    }

    @Override
    public void tick(LivingEntity entity, StatusTickHandler tickHandler) {
        if (active.isEmpty()) return;
        List<FelineStatusType> keys = new ArrayList<>(active.keySet());
        for (FelineStatusType status : keys) {
            StatusEntry entry = active.get(status);
            if (entry == null) continue;
            if (entry.ticks <= 0) {
                active.remove(status);
                continue;
            }
            if (tickHandler != null) {
                tickHandler.execute(entity, status, entry.power, entry.ticks);
            }
            entry.ticks--;
            if (entry.ticks <= 0) {
                active.remove(status);
            }
        }
    }

    @Override
    public CompoundTag serializeNBT(net.minecraft.core.HolderLookup.Provider registries) {
        return getActiveStatuses();
    }

    @Override
    public void deserializeNBT(net.minecraft.core.HolderLookup.Provider registries, CompoundTag nbt) {
        active.clear();
        if (nbt == null) return;
        for (String key : nbt.keySet()) {
            FelineStatusType type = FelineStatusType.fromString(key);
            if (type != null) {
                CompoundTag sub = nbt.getCompoundOrEmpty(key);
                int ticks = sub.getIntOr("Ticks", 0);
                int power = Math.max(1, sub.getIntOr("Power", 0));
                if (ticks > 0) {
                    StatusEntry entry = new StatusEntry(ticks, power);
                    try {
                        if (sub.contains("By")) entry.by = java.util.UUID.fromString(sub.getStringOr("By", ""));
                    } catch (IllegalArgumentException ignored) {} // edited save: no credit
                    active.put(type, entry);
                }
            }
        }
    }
}
