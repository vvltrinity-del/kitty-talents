package com.kittytalents.work.jobs;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalents.work.AbstractCatJobGoal;
import com.kittytalents.work.AreaCursor;
import com.kittytalents.work.CatJob;
import com.kittytalents.work.WorkInventoryHelper;
import com.kittytalents.work.WorkerFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

public class FarmerJobGoal extends AbstractCatJobGoal {
    public FarmerJobGoal(TalentedCat cat) {
        super(cat, CatJob.FARMER);
    }

    @Override
    protected int getBaseTaskDurationTicks() {
        return 20;
    }

    @Override
    protected int keepInPack(ItemStack s) {
        if (s.is(Items.BONE_MEAL)) return 64;
        return isSeedItem(s, false) || s.is(Items.COCOA_BEANS) || s.is(Items.NETHER_WART) ? 16 : 0;
    }

    /** Not carrots, potatoes, wart or cocoa: those are the harvest, too, and belong in the output. */
    @Override
    protected java.util.function.Predicate<ItemStack> materials() {
        return s -> s.is(Items.BONE_MEAL) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().contains("seeds");
    }

    @Override
    protected boolean shouldDeposit() {
        return hasSurplus();
    }

    @Override
    @Nullable
    protected BlockPos findNextTask(int scanBudget) {
        Level level = cat.level();
        AABB box = AABB.of(getWorkArea());
        List<Rabbit> rabbits = level.getEntitiesOfClass(Rabbit.class, box);
        if (!rabbits.isEmpty() && cat.getTarget() == null) {
            cat.setTarget(rabbits.get(0));
        }

        int greenPaw = cat.getTalentLevel(Talents.GREEN_PAW);
        AreaCursor cursor = getCursor();
        for (int i = 0; i < scanBudget; i++) {
            BlockPos pos = cursor.next();
            if (!level.isLoaded(pos)) continue;

            if (!isBlacklisted(pos) && isActionableFarmPos(level, pos, greenPaw)) {
                return pos;
            }
            BlockPos above = pos.above();
            if (!isBlacklisted(above) && isActionableFarmPos(level, above, greenPaw)) {
                return above;
            }
        }
        return null;
    }

    private boolean isMatureCrop(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.isMaxAge(state);
        if (block instanceof NetherWartBlock) return state.getValue(NetherWartBlock.AGE) >= 3;
        if (block instanceof CocoaBlock) return state.getValue(CocoaBlock.AGE) >= 2;
        if (block instanceof SweetBerryBushBlock) return state.getValue(SweetBerryBushBlock.AGE) >= 2;
        if ((block == net.minecraft.world.level.block.Blocks.PUMPKIN || block == net.minecraft.world.level.block.Blocks.MELON)) return true;

        var age = WorkerFakePlayer.cropAge(state);
        return age != null && state.getValue(age) >= java.util.Collections.max(age.getPossibleValues());
    }

    private boolean isActionableFarmPos(Level level, BlockPos pos, int greenPaw) {
        BlockState state = level.getBlockState(pos);
        if (isMatureCrop(level, pos, state)) return true;

        Block block = state.getBlock();
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            BlockState below = level.getBlockState(pos.below());
            BlockState twoBelow = level.getBlockState(pos.below(2));
            if (below.is(block) && !twoBelow.is(block)) {
                return true;
            }
        }
        if (state.is(Blocks.FARMLAND) && level.getBlockState(pos.above()).isAir()) {
            return hasSeedsAvailable();
        }
        if (greenPaw >= 3 && block instanceof CropBlock crop && !crop.isMaxAge(state)) {
            return hasBonemealAvailable();
        }
        if (greenPaw >= 5 && (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)) && level.getBlockState(pos.above()).isAir()) {
            return isNearWater(level, pos);
        }
        return false;
    }

    private boolean isNearWater(Level level, BlockPos dirtPos) {
        for (BlockPos p : BlockPos.betweenClosed(dirtPos.offset(-4, 0, -4), dirtPos.offset(4, 1, 4))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** What the planting step can use. */
    private static final Predicate<ItemStack> PLANTABLE = s -> s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock;
    private long supplyCheckedAt = -1;
    private boolean seeds, bonemeal;

    /** The pack, the station and the linked inputs, looked through once per tick (this is asked for every block scanned). */
    private void checkSupplies() {
        long now = cat.level().getGameTime();
        if (now == supplyCheckedAt) return;
        supplyCheckedAt = now;
        seeds = WorkInventoryHelper.hasSupply(cat, PLANTABLE);
        bonemeal = WorkInventoryHelper.hasSupply(cat, s -> s.is(Items.BONE_MEAL));
    }

    private boolean hasSeedsAvailable() {
        checkSupplies();
        return seeds;
    }

    private boolean hasBonemealAvailable() {
        checkSupplies();
        return bonemeal;
    }

    private boolean isSeedItem(ItemStack s, boolean netherWart) {
        if (s.isEmpty()) return false;
        if (netherWart) return s.is(Items.NETHER_WART);
        if (s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock) return true;
        if (s.is(Items.WHEAT_SEEDS) || s.is(Items.BEETROOT_SEEDS) || s.is(Items.CARROT) || s.is(Items.POTATO)
                || s.is(Items.MELON_SEEDS) || s.is(Items.PUMPKIN_SEEDS) || s.is(Items.TORCHFLOWER_SEEDS) || s.is(Items.PITCHER_POD)) {
            return true;
        }
        String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return key.contains("seed");
    }

    private void replantCrop(ServerLevel sl, BlockPos pos, Block block) {
        if (block instanceof CropBlock cb) {
            WorkerFakePlayer.placeBlock(sl, pos, cb.getStateForAge(0), cat.getOwnerUUID());
        } else {
            BlockState defaultState = block.defaultBlockState();
            for (net.minecraft.world.level.block.state.properties.Property<?> prop : defaultState.getProperties()) {
                if (prop.getName().toLowerCase().contains("age") && prop instanceof net.minecraft.world.level.block.state.properties.IntegerProperty intProp) {
                    int minAge = intProp.getPossibleValues().stream().mapToInt(v -> v).min().orElse(0);
                    defaultState = defaultState.setValue(intProp, minAge);
                }
            }
            WorkerFakePlayer.placeBlock(sl, pos, defaultState, cat.getOwnerUUID());
        }
    }

    @Override
    protected boolean isTaskStillValid(BlockPos pos) {
        if (!cat.level().isLoaded(pos)) return false;
        return isActionableFarmPos(cat.level(), pos, cat.getTalentLevel(Talents.GREEN_PAW));
    }

    @Override
    protected boolean executeTask(BlockPos pos) {
        if (!(cat.level() instanceof ServerLevel sl)) return false;
        BlockState state = sl.getBlockState(pos);
        Block block = state.getBlock();
        int greenPaw = cat.getTalentLevel(Talents.GREEN_PAW);

        // Case A: Mature CropBlock, tagged crops, or any age-based mature crop
        if (isMatureCrop(sl, pos, state) && !(block instanceof NetherWartBlock) && !(block instanceof CocoaBlock) && !(block instanceof SweetBerryBushBlock) && !com.kittytalents.work.WorkerFakePlayer.isStemFruit(state)) {
            List<ItemStack> drops = new java.util.ArrayList<>(WorkerFakePlayer.breakBlockAndCollectDrops(sl, pos, cat.getOwnerUUID(), new ItemStack(Items.IRON_HOE)));
            if (sl.getBlockState(pos).is(block)) return false; // not allowed to break it
            cat.incrementBlocksMined();
            cat.syncStats();

            boolean replanted = false;
            Iterator<ItemStack> it = drops.iterator();
            while (it.hasNext()) {
                ItemStack drop = it.next();
                if (!replanted && isSeedItem(drop, false)) {
                    drop.shrink(1);
                    if (drop.isEmpty()) it.remove();
                    replantCrop(sl, pos, block);
                    replanted = true;
                }
            }
            if (!replanted) {
                ItemStack seed = WorkInventoryHelper.extractMatchingSupply(cat, s -> s.is(block.asItem()) || s.getItem() instanceof BlockItem bi && bi.getBlock() == block, 1);
                if (!seed.isEmpty()) {
                    replantCrop(sl, pos, block);
                }
            }
            for (ItemStack d : drops) {
                collect(sl, pos, d);
            }
            cat.playSound(SoundEvents.CROP_BREAK, 0.8F, 1.1F);
            return true;
        }

        // Case B: Mature NetherWart
        if (block instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) >= 3) {
            List<ItemStack> drops = WorkerFakePlayer.breakBlockAndCollectDrops(sl, pos, cat.getOwnerUUID(), ItemStack.EMPTY);
            if (drops.isEmpty()) return false;
            boolean replanted = false;
            for (ItemStack d : drops) {
                if (!replanted && d.is(Items.NETHER_WART)) {
                    d.shrink(1);
                    WorkerFakePlayer.placeBlock(sl, pos, Blocks.NETHER_WART.defaultBlockState(), cat.getOwnerUUID());
                    replanted = true;
                }
                collect(sl, pos, d);
            }
            return true;
        }

        // Case C: Mature Cocoa
        if (block instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) >= 2) {
            List<ItemStack> drops = WorkerFakePlayer.breakBlockAndCollectDrops(sl, pos, cat.getOwnerUUID(), ItemStack.EMPTY);
            if (drops.isEmpty()) return false;
            boolean replanted = false;
            for (ItemStack d : drops) {
                if (!replanted && d.is(Items.COCOA_BEANS)) {
                    d.shrink(1);
                    WorkerFakePlayer.placeBlock(sl, pos, state.setValue(CocoaBlock.AGE, 0), cat.getOwnerUUID());
                    replanted = true;
                }
                collect(sl, pos, d);
            }
            return true;
        }

        // Case D: Sweet Berry Bush (gentle harvest back to age 1)
        if (block instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) >= 2) {
            int age = state.getValue(SweetBerryBushBlock.AGE);
            int count = (age == 3 ? 2 : 1) + sl.getRandom().nextInt(2);
            if (WorkerFakePlayer.placeBlock(sl, pos, state.setValue(SweetBerryBushBlock.AGE, 1), cat.getOwnerUUID())) {
                ItemStack berries = new ItemStack(Items.SWEET_BERRIES, count);
                collect(sl, pos, berries);
                cat.playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8F, 1.0F);
                return true;
            }
            return false;
        }

        // Case E: Sugar Cane / Cactus column top-down
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            BlockPos top = pos;
            while (sl.getBlockState(top.above()).is(block)) {
                top = top.above();
            }
            boolean brokeAny = false;
            while (top.getY() >= pos.getY() && sl.getBlockState(top).is(block)) {
                List<ItemStack> drops = WorkerFakePlayer.breakBlockAndCollectDrops(sl, top, cat.getOwnerUUID(), ItemStack.EMPTY);
                if (sl.getBlockState(top).is(block)) break; // not allowed to break it
                for (ItemStack d : drops) collect(sl, top, d);
                brokeAny = true;
                top = top.below();
            }
            return brokeAny;
        }

        // Case F: Melon / Pumpkin
        if ((block == net.minecraft.world.level.block.Blocks.PUMPKIN || block == net.minecraft.world.level.block.Blocks.MELON)) {
            List<ItemStack> drops = WorkerFakePlayer.breakBlockAndCollectDrops(sl, pos, cat.getOwnerUUID(), new ItemStack(Items.IRON_AXE));
            for (ItemStack d : drops) {
                collect(sl, pos, d);
            }
            return !drops.isEmpty();
        }

        // Case G: Empty Farmland -> Plant seeds
        if (state.is(Blocks.FARMLAND) && sl.getBlockState(pos.above()).isAir()) {
            ItemStack seed = WorkInventoryHelper.extractMatchingSupply(cat, PLANTABLE, 1);
            if (!seed.isEmpty() && seed.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock crop) {
                if (WorkerFakePlayer.placeBlock(sl, pos.above(), crop.getStateForAge(0), cat.getOwnerUUID())) {
                    cat.playSound(SoundEvents.CROP_PLANTED, 0.8F, 1.0F);
                    return true;
                } else {
                    WorkInventoryHelper.storeProducedItem(cat, seed);
                }
            }
            return false;
        }

        // Case H: Bonemeal immature crop (GREEN_PAW >= 3)
        if (greenPaw >= 3 && block instanceof CropBlock crop && !crop.isMaxAge(state)) {
            ItemStack bm = WorkInventoryHelper.extractMatchingSupply(cat, s -> s.is(Items.BONE_MEAL), 1);
            if (!bm.isEmpty()) {
                crop.growCrops(sl, pos, state);
                sl.levelEvent(1505, pos, 0);
                return true;
            }
            return false;
        }

        // Case I: Till dirt/grass near water (GREEN_PAW >= 5)
        if (greenPaw >= 5 && (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)) && sl.getBlockState(pos.above()).isAir() && isNearWater(sl, pos)) {
            if (WorkerFakePlayer.placeBlock(sl, pos, Blocks.FARMLAND.defaultBlockState(), cat.getOwnerUUID())) {
                cat.playSound(SoundEvents.HOE_TILL.value(), 0.8F, 1.0F);
                return true;
            }
        }

        return false;
    }
}
