package com.kittytalents.work.jobs;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.work.AbstractCatJobGoal;
import com.kittytalents.work.CatJob;
import com.kittytalents.work.WorkInventoryHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class CollectorJobGoal extends AbstractCatJobGoal {
    public CollectorJobGoal(TalentedCat cat) {
        super(cat, CatJob.COLLECTOR);
    }

    @Override
    protected int getBaseTaskDurationTicks() {
        return 6;
    }

    @Override
    protected double getInteractReachSqr() {
        return 6.25D;
    }

    @Override
    protected boolean scansArea() {
        return false;
    }

    /** Things the filter wants and the pack has room for: without room it would only move them from place to place. */
    private boolean wanted(ItemEntity ie) {
        return ie.isAlive() && !ie.getItem().isEmpty() && cat.getJobData().getFilter().matches(ie.getItem())
                && WorkInventoryHelper.hasRoomInCatPack(cat, ie.getItem());
    }

    @Override
    @Nullable
    protected BlockPos findNextTask(int scanBudget) {
        return cat.level().getEntitiesOfClass(ItemEntity.class, AABB.of(getWorkArea()), ie -> wanted(ie) && !isBlacklisted(ie.blockPosition()))
                .stream().min(java.util.Comparator.comparingDouble(cat::distanceToSqr)).map(ItemEntity::blockPosition).orElse(null);
    }

    @Override
    protected boolean isTaskStillValid(BlockPos pos) {
        return true;
    }

    @Override
    protected boolean executeTask(BlockPos pos) {
        boolean took = false;
        for (ItemEntity ie : cat.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2.5D), this::wanted)) {
            if (!wanted(ie)) continue; // the last one may have filled the pack
            WorkInventoryHelper.storeProducedItem(cat, ie.getItem().copy());
            ie.discard();
            took = true;
        }
        if (took) cat.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 1.3F);
        return took;
    }
}
