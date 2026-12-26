package com.kittytalents.work;

import com.kittytalents.block.KittyHabitatBlockEntity;
import com.kittytalents.block.KittyWorkStationBlockEntity;
import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Shared state machine for all CatJob worker goals:
 * IDLE -> FIND_TASK -> PATHING -> WORKING -> DEPOSIT -> STALLED -> REST
 */
public abstract class AbstractCatJobGoal extends Goal {
    public enum WorkState {
        IDLE, FIND_TASK, PATHING, WORKING, DEPOSIT, STALLED, REST
    }

    protected final TalentedCat cat;
    protected final CatJob targetJob;
    protected WorkState state = WorkState.IDLE;
    @Nullable
    protected BlockPos currentTargetPos = null;
    protected int stateTimer = 0;
    protected int navCooldown = 0;
    protected int pathFailCount = 0;
    private boolean walking;
    /** Nothing to do: the goal ends and looks again at this game time, so eating and wandering get their turn. */
    private long idleUntil = 0;
    protected int taskDurationTicks = 20;
    protected final Map<BlockPos, Long> blacklistedPositions = new HashMap<>();
    @Nullable
    protected AreaCursor areaCursor = null;
    @Nullable
    private BoundingBox lastCursorBox = null;

    protected AbstractCatJobGoal(TalentedCat cat, CatJob targetJob) {
        this.cat = cat;
        this.targetJob = targetJob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    protected boolean TopDownScan() {
        return false;
    }

    protected int getBaseTaskDurationTicks() {
        return 25;
    }

    protected int getEffectiveTaskDurationTicks() {
        int base = getBaseTaskDurationTicks();
        int ethic = cat.getTalentLevel(Talents.WORK_ETHIC);
        // Kitty Tools (5.0): +5% work speed per rank while the cat holds a tool.
        int tools = cat.getEquippedTool().isEmpty() ? 0 : cat.getTalentLevel(Talents.KITTY_TOOLS);
        double mult = Math.max(0.35D, 1.0D - (0.08D * ethic) - (0.05D * tools));
        KittyWorkStationBlockEntity station = station();
        if (station != null) mult *= 1.0D - station.getSpeedBonus();
        return Math.max(4, (int) Math.round(base * mult));
    }

    protected double getInteractReachSqr() {
        return 12.25D; // 3.5 blocks reach
    }

    /** How many of this item (over all stacks) the cat keeps for its work when it deposits. */
    protected int keepInPack(ItemStack stack) {
        return 0;
    }

    /** What the work uses up. The owner can put it in the pack, and the cat fills the station's supply slots with it. */
    protected java.util.function.Predicate<ItemStack> materials() {
        return s -> keepInPack(s) > 0;
    }

    private long restockAt;

    /** Near its station: material from the pack, beyond what the cat keeps for itself, goes into the supply slots. */
    private void restock() {
        long now = cat.level().getGameTime();
        if (now < restockAt) return;
        restockAt = now + 40;
        KittyWorkStationBlockEntity station = station();
        if (station == null || cat.getCatPack().isEmpty() || cat.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(station.getBlockPos())) > 64.0D) return;
        WorkInventoryHelper.restockSupplies(cat, station, materials(), this::keepInPack);
    }

    /** What it says when there is nothing to do. */
    protected String idleStatus() {
        return "Idle - No task found";
    }

    protected final boolean hasDepot() {
        JobData data = cat.getJobData();
        return data.getStationPos() != null || !data.getLinkedOutputs().isEmpty();
    }

    protected final boolean hasSurplus() {
        return hasDepot() && WorkInventoryHelper.hasSurplus(cat, this::keepInPack);
    }

    protected boolean shouldDeposit() {
        return (WorkInventoryHelper.isCatPackNearlyFull(cat) || tasksSinceDeposit >= 64) && hasSurplus();
    }

    /** False for jobs that carry cargo to a place of their own (Courier, Sorter) or hold ingredients (Gunsmith). */
    protected boolean depositsWhenIdle() {
        return true;
    }

    /** False for jobs that look at entities or containers: one look sees everything, so nothing found means idle. */
    protected boolean scansArea() {
        return true;
    }

    private int tasksSinceDeposit;
    /** After a full depot: work on, and try again from this game time. */
    private long depositRetryAt;

    private boolean wantsDeposit() {
        return shouldDeposit() && (cat.level().getGameTime() >= depositRetryAt || WorkInventoryHelper.isCatPackNearlyFull(cat));
    }

    @Nullable
    protected KittyWorkStationBlockEntity station() {
        BlockPos pos = cat.getJobData().getStationPos();
        return pos != null && cat.level().isLoaded(pos) && cat.level().getBlockEntity(pos) instanceof KittyWorkStationBlockEntity s ? s : null;
    }

    /** Forgets a station that was broken, or that gave this cat's place to another while it was not loaded. */
    private void checkStation() {
        BlockPos pos = cat.getJobData().getStationPos();
        if (pos == null || !cat.level().isLoaded(pos)) return;
        KittyWorkStationBlockEntity station = station();
        boolean gone = station == null ? WorkInventoryHelper.getHandlerAt(cat.level(), pos, null) == null
                : !station.getBoundWorkers().contains(cat.getUUID());
        if (gone) cat.getJobData().setStationPos(null);
    }

    /** Takes one harvested stack: into the cat's stores, or on the ground where it fell when the filter doesn't want it. */
    protected void collect(net.minecraft.world.level.Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!cat.getJobData().getFilter().matches(stack)) {
            net.minecraft.world.level.block.Block.popResource(level, pos, stack);
            return;
        }
        KittyWorkStationBlockEntity station = station();
        WorkInventoryHelper.storeProducedItem(cat, station != null && station.hasSmelter() ? KittyHabitatBlockEntity.smelted(level, stack) : stack);
    }

    @Nullable
    private BlockPos anchoredWorkOrigin = null;

    public BoundingBox getWorkArea() {
        int defaultRadius = 8;
        if (cat.getJobData().getStationPos() != null) {
            return cat.getJobData().getEffectiveWorkArea(cat.getJobData().getStationPos(), defaultRadius);
        }
        if (cat.getJobData().getCustomWorkArea() != null) {
            BoundingBox custom = cat.getJobData().getCustomWorkArea();
            if (custom.maxY() - custom.minY() <= 1) {
                return new BoundingBox(custom.minX(), custom.minY() - 2, custom.minZ(), custom.maxX(), custom.maxY() + 4, custom.maxZ());
            }
            return custom;
        }
        if (anchoredWorkOrigin == null || cat.distanceToSqr(anchoredWorkOrigin.getX(), anchoredWorkOrigin.getY(), anchoredWorkOrigin.getZ()) > 1024.0D) {
            anchoredWorkOrigin = cat.blockPosition();
        }
        return cat.getJobData().getEffectiveWorkArea(anchoredWorkOrigin, defaultRadius);
    }

    protected AreaCursor getCursor() {
        BoundingBox box = getWorkArea();
        if (areaCursor == null || lastCursorBox == null || !lastCursorBox.equals(box)) {
            lastCursorBox = box;
            areaCursor = new AreaCursor(box, TopDownScan());
        }
        return areaCursor;
    }

    protected boolean isBlacklisted(BlockPos pos) {
        if (blacklistedPositions.isEmpty()) return false;
        long now = cat.level().getGameTime();
        Long until = blacklistedPositions.get(pos);
        if (until == null) return false;
        if (now >= until) {
            blacklistedPositions.remove(pos);
            return false;
        }
        return true;
    }

    /**
     * Container jobs (Sorter, Courier): the cat must really stand at the block with a clear line to it. Without this a
     * cat on the surface counted as "arrived" at a chest a few blocks underground and worked through the floor.
     */
    protected boolean needsClearReach() {
        return false;
    }

    /** True if nothing solid is between the cat and {@code pos} (the block itself, or its other chest half, may be hit). */
    protected boolean hasClearLineTo(BlockPos pos) {
        net.minecraft.world.phys.Vec3 from = cat.getEyePosition();
        net.minecraft.world.phys.Vec3 to = net.minecraft.world.phys.Vec3.atCenterOf(pos);
        net.minecraft.world.phys.BlockHitResult hit = cat.level().clip(new net.minecraft.world.level.ClipContext(from, to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, cat));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
        BlockPos at = hit.getBlockPos();
        return at.equals(pos) || (at.distManhattan(pos) == 1 && cat.level().getBlockState(at).is(cat.level().getBlockState(pos).getBlock()));
    }

    /** Within reach of {@code pos}, and (for container jobs) actually able to get at it. */
    protected boolean canWorkOn(BlockPos pos, double reachSqr) {
        double d = cat.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        return d <= reachSqr && (!needsClearReach() || hasClearLineTo(pos));
    }

    /**
     * Where to walk to work on {@code pos}: for container jobs, a free spot with a floor right beside the block (so the
     * path leads down into the cellar the chest is in, not to the grass above it); otherwise the block itself.
     */
    protected BlockPos walkTarget(BlockPos pos) {
        if (!needsClearReach()) return pos;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            for (int dy = 0; dy >= -1; dy--) {
                BlockPos spot = pos.relative(dir).above(dy);
                var level = cat.level();
                if (!level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()) continue;
                if (level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()) continue;
                double d = cat.distanceToSqr(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
                if (d < bestDist) {
                    bestDist = d;
                    best = spot;
                }
            }
        }
        return best != null ? best : pos;
    }

    protected void blacklistPosition(BlockPos pos, int durationTicks) {
        if (pos == null) return;
        long now = cat.level().getGameTime();
        if (blacklistedPositions.size() > 64) {
            Iterator<Map.Entry<BlockPos, Long>> it = blacklistedPositions.entrySet().iterator();
            while (it.hasNext()) {
                if (now >= it.next().getValue()) it.remove();
            }
        }
        blacklistedPositions.put(pos.immutable(), now + durationTicks);
    }

    @Override
    public boolean canUse() {
        if (cat.level().isClientSide()) return false;
        if (cat.isTwined() || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()) return false;
        if (cat.getCatMode() != CatMode.WORK) return false;
        JobData data = cat.getJobData();
        if (data.getJob() != targetJob || !data.isClockedIn()) return false;
        if (!targetJob.canCatPerform(cat)) {
            cat.setWorkStatus("Unqualified for " + targetJob.getDisplayName());
            return false;
        }
        if (cat.getHunger() <= 30) {
            cat.setWorkStatus("Too Hungry (<30)");
            return false;
        } else if (cat.getWorkStatus().contains("Too Hungry")) {
            cat.setWorkStatus("Idle");
        }
        checkStation();
        restock();
        return cat.level().getGameTime() >= idleUntil;
    }

    @Override
    public boolean canContinueToUse() {
        if (cat.level().isClientSide()) return false;
        if (cat.isTwined() || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()) return false;
        if (cat.getCatMode() != CatMode.WORK) return false;
        JobData data = cat.getJobData();
        return data.getJob() == targetJob && data.isClockedIn() && cat.getHunger() >= 30 // below that it goes and eats
                && cat.level().getGameTime() >= idleUntil;
    }

    @Override
    public void start() {
        state = WorkState.FIND_TASK;
        stateTimer = 0;
        navCooldown = 0;
        pathFailCount = 0;
        cat.setWorkStatus("Scanning (" + targetJob.getDisplayName() + ")");
    }

    @Override
    public void stop() {
        currentTargetPos = null;
        state = WorkState.IDLE;
    }

    @Override
    public void tick() {
        JobData data = cat.getJobData();

        if (cat.tickCount % 40 == 0) checkStation();
        restock();

        switch (state) {
            case IDLE, REST -> {
                state = WorkState.FIND_TASK;
            }
            case FIND_TASK -> {
                if (wantsDeposit()) {
                    state = WorkState.DEPOSIT;
                    return;
                }
                int budget = Math.max(256, KittyTalentsConfig.COMMON.workScanBlocksPerTick.get() * 4);
                BlockPos found = findNextTask(budget);
                if (found != null) {
                    currentTargetPos = found.immutable();
                    pathFailCount = 0;
                    navCooldown = 0;
                    walking = false;
                    state = WorkState.PATHING;
                    cat.setWorkStatus("Moving to task (" + targetJob.getDisplayName() + ")");
                } else if (!scansArea() || getCursor().checkAndResetWrapped()) {
                    long now = cat.level().getGameTime();
                    if (depositsWhenIdle() && now >= depositRetryAt && hasSurplus()) { // no more work: bring in the haul
                        state = WorkState.DEPOSIT;
                        return;
                    }
                    cat.setWorkStatus(idleStatus());
                    idleUntil = now + (scansArea() ? 60 : 20);
                    state = WorkState.IDLE;
                } else {
                    cat.setWorkStatus("Scanning (" + targetJob.getDisplayName() + ")");
                }
            }
            case PATHING -> {
                if (currentTargetPos == null || !isTaskStillValid(currentTargetPos)) {
                    currentTargetPos = null;
                    state = WorkState.FIND_TASK;
                    return;
                }
                double distSqr = cat.distanceToSqr(
                        currentTargetPos.getX() + 0.5D,
                        currentTargetPos.getY() + 0.5D,
                        currentTargetPos.getZ() + 0.5D
                );
                boolean arrived = canWorkOn(currentTargetPos, getInteractReachSqr());
                if (arrived) {
                    cat.getNavigation().stop();
                    state = WorkState.WORKING;
                    stateTimer = 0;
                    taskDurationTicks = getEffectiveTaskDurationTicks();
                    cat.setWorkStatus("Working (" + targetJob.getDisplayName() + ")");
                    return;
                }

                // One try every half second, and none in the air: a cat that just jumped or fell has no path yet.
                if (--navCooldown <= 0 && (cat.onGround() || cat.isInWater())) {
                    navCooldown = 10;
                    boolean stopped = walking && cat.getNavigation().isDone(); // got as far as it can, and that is not enough
                    BlockPos walkTo = walkTarget(currentTargetPos);
                    walking = cat.getNavigation().moveTo(
                            walkTo.getX() + 0.5D,
                            walkTo.getY(),
                            walkTo.getZ() + 0.5D,
                            1.15D
                    );
                    net.minecraft.world.level.pathfinder.Path p = cat.getNavigation().getPath();
                    if ((stopped || !walking || (p != null && !p.canReach() && p.getDistToTarget() > 3.0F)) && ++pathFailCount >= 3) {
                        blacklistPosition(currentTargetPos, needsClearReach() ? 200 : 1200); // a linked chest gets another chance sooner
                        currentTargetPos = null;
                        state = WorkState.FIND_TASK;
                        cat.setWorkStatus("Cannot reach target");
                        return;
                    }
                }
            }
            case WORKING -> {
                if (currentTargetPos == null || !isTaskStillValid(currentTargetPos)) {
                    currentTargetPos = null;
                    state = WorkState.FIND_TASK;
                    return;
                }
                cat.getLookControl().setLookAt(
                        currentTargetPos.getX() + 0.5D,
                        currentTargetPos.getY() + 0.5D,
                        currentTargetPos.getZ() + 0.5D,
                        30.0F, 30.0F
                );
                stateTimer++;
                if (stateTimer >= taskDurationTicks) {
                    boolean completed = executeTask(currentTargetPos);
                    if (completed) {
                        tasksSinceDeposit++;
                        onTaskCompleted();
                    } else {
                        blacklistPosition(currentTargetPos, 400);
                    }
                    currentTargetPos = null;
                    if (wantsDeposit()) {
                        state = WorkState.DEPOSIT;
                    } else {
                        state = WorkState.FIND_TASK;
                    }
                }
            }
            case DEPOSIT -> {
                BlockPos depositPos = data.getStationPos();
                if (depositPos == null && !data.getLinkedOutputs().isEmpty()) {
                    depositPos = data.getLinkedOutputs().get(0);
                }
                // Walk right up to the deposit container (a spot beside it, with a clear line), not just near it:
                // within 3 blocks through a floor or wall does not count. If it truly cannot get closer, it gives up
                // being picky after a few seconds rather than standing there forever.
                if (depositPos != null) {
                    boolean near = cat.distanceToSqr(depositPos.getX() + 0.5D, depositPos.getY() + 0.5D, depositPos.getZ() + 0.5D) <= 9.0D;
                    boolean clear = near && hasClearLineTo(depositPos);
                    if (!clear && !(near && depositStuckTicks > 100)) {
                        cat.setWorkStatus("Returning to deposit");
                        if (cat.getNavigation().isDone()) depositStuckTicks++;
                        if (--navCooldown <= 0) {
                            navCooldown = 10;
                            BlockPos walkTo = depositWalkTarget(depositPos);
                            cat.getNavigation().moveTo(walkTo.getX() + 0.5D, walkTo.getY(), walkTo.getZ() + 0.5D, 1.2D);
                        }
                        return;
                    }
                }
                depositStuckTicks = 0;
                boolean ok = WorkInventoryHelper.depositPackToStationOrOutputs(cat, this::keepInPack);
                if (ok) {
                    cat.setWorkStatus("Deposited items");
                    tasksSinceDeposit = 0;
                    state = WorkState.FIND_TASK;
                } else if (!WorkInventoryHelper.isCatPackNearlyFull(cat)) { // the depot is full, but the pack isn't: work on
                    depositRetryAt = cat.level().getGameTime() + 600;
                    state = WorkState.FIND_TASK;
                } else {
                    cat.setWorkStatus("Stalled: Output Full");
                    state = WorkState.STALLED;
                    stateTimer = 100;
                }
            }
            case STALLED -> {
                if (--stateTimer <= 0) {
                    state = WorkState.DEPOSIT;
                }
            }
        }
    }

    private int depositStuckTicks;

    private BlockPos depositWalkTarget(BlockPos pos) {
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos spot = pos.relative(dir);
            var level = cat.level();
            if (level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()
                    && !level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()) return spot;
        }
        return pos;
    }

    protected void onTaskCompleted() {
        JobData data = cat.getJobData();
        data.setLastWorkTick(cat.level().getGameTime());
        data.addJobXp(1);
        com.kittytalents.core.progression.CatProgression.onWorkTask(cat);
        // Work Ethic mastery "Tireless": working costs no hunger.
        if (com.kittytalents.talent.effect.TalentEngine.isMastered(cat, Talents.WORK_ETHIC)) return;
        // Hunger drain every 8 completed tasks, reduced by HAPPY_EATER and WORK_ETHIC
        int interval = 8 + cat.getTalentLevel(Talents.HAPPY_EATER) * 2 + cat.getTalentLevel(Talents.WORK_ETHIC);
        if (data.getJobXp() % interval == 0) {
            cat.setHunger(Math.max(0, cat.getHunger() - 1));
        }
    }

    @Nullable
    protected abstract BlockPos findNextTask(int scanBudget);

    protected abstract boolean isTaskStillValid(BlockPos pos);

    protected abstract boolean executeTask(BlockPos pos);
}
