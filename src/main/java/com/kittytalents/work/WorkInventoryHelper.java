package com.kittytalents.work;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.kittytalents.loader.common.capabilities.ForgeCapabilities;
import com.kittytalents.loader.common.util.LazyOptional;
import com.kittytalents.loader.items.IItemHandler;
import com.kittytalents.loader.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class WorkInventoryHelper {
    private WorkInventoryHelper() {}

    @Nullable
    public static IItemHandler getHandlerAt(Level level, @Nullable BlockPos pos, @Nullable Direction side) {
        if (level == null || pos == null || !level.isLoaded(pos)) return null;
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return null;
        LazyOptional<IItemHandler> cap = be.ktCapability(ForgeCapabilities.ITEM_HANDLER, side);
        if (cap.isPresent()) {
            return cap.orElse(null);
        }
        if (side != null) {
            return be.ktCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        }
        return null;
    }

    public static ItemStack insertIntoHandler(@Nullable IItemHandler handler, ItemStack stack, boolean simulate) {
        if (handler == null || stack.isEmpty()) return stack;
        return ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
    }

    /** Where workers put things at {@code pos}. In a Work Station only the output slots: the supply slots feed the workers. */
    @Nullable
    public static IItemHandler depositHandler(Level level, @Nullable BlockPos pos) {
        if (level != null && pos != null && level.isLoaded(pos)
                && level.getBlockEntity(pos) instanceof com.kittytalents.block.KittyWorkStationBlockEntity station) return station.outputHandler();
        return getHandlerAt(level, pos, null);
    }

    public static ItemStack insertIntoPos(Level level, @Nullable BlockPos pos, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || pos == null) return stack;
        IItemHandler handler = depositHandler(level, pos);
        if (handler == null) handler = getHandlerAt(level, pos, Direction.UP);
        return insertIntoHandler(handler, stack, simulate);
    }

    public static boolean hasRoomInCatPack(TalentedCat cat, ItemStack probe) {
        SimpleContainer pack = cat.getCatPack();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (s.isEmpty()) return true;
            if (!probe.isEmpty() && ItemStack.isSameItemSameTags(s, probe) && s.getCount() < s.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isCatPackNearlyFull(TalentedCat cat) {
        SimpleContainer pack = cat.getCatPack();
        int empty = 0;
        for (int i = 0; i < pack.getContainerSize(); i++) {
            if (pack.getItem(i).isEmpty()) empty++;
        }
        return empty <= 2;
    }

    /**
     * Inserts an item into the cat's pack first, then into the bound station or linked outputs,
     * and finally drops at the cat's feet if all buffers are full.
     */
    public static void storeProducedItem(TalentedCat cat, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        ItemStack rem = cat.getCatPack().addItem(stack.copy());
        if (rem.isEmpty()) return;

        JobData data = cat.getJobData();
        if (data.getStationPos() != null) {
            rem = insertIntoPos(cat.level(), data.getStationPos(), rem, false);
            if (rem.isEmpty()) return;
        }
        for (BlockPos outPos : data.getLinkedOutputs()) {
            rem = insertIntoPos(cat.level(), outPos, rem, false);
            if (rem.isEmpty()) return;
        }
        if (!rem.isEmpty() && !cat.level().isClientSide) {
            Containers.dropItemStack(cat.level(), cat.getX(), cat.getY(), cat.getZ(), rem);
        }
    }

    /**
     * Pulls an item matching predicate from the cat's pack, or from the bound station/linked inputs.
     */
    public static ItemStack extractMatchingSupply(TalentedCat cat, Predicate<ItemStack> predicate, int maxCount) {
        SimpleContainer pack = cat.getCatPack();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (!s.isEmpty() && predicate.test(s)) {
                return pack.removeItem(i, Math.min(maxCount, s.getCount()));
            }
        }
        JobData data = cat.getJobData();
        if (data.getStationPos() != null) {
            ItemStack fromStation = extractFromPos(cat.level(), data.getStationPos(), predicate, maxCount);
            if (!fromStation.isEmpty()) return fromStation;
        }
        for (BlockPos inPos : data.getLinkedInputs()) {
            ItemStack fromInput = extractFromPos(cat.level(), inPos, predicate, maxCount);
            if (!fromInput.isEmpty()) return fromInput;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Pulls up to maxCount items matching predicate from bound station or linked inputs into catPack.
     */
    public static int pullToCatPack(TalentedCat cat, Predicate<ItemStack> predicate, int maxCount) {
        if (maxCount <= 0) return 0;
        int pulledTotal = 0;
        JobData data = cat.getJobData();
        if (data.getStationPos() != null) {
            while (pulledTotal < maxCount) {
                ItemStack fromStation = extractFromPos(cat.level(), data.getStationPos(), predicate, maxCount - pulledTotal);
                if (fromStation.isEmpty()) break;
                pulledTotal += fromStation.getCount();
                ItemStack rem = cat.getCatPack().addItem(fromStation);
                if (!rem.isEmpty()) {
                    insertIntoPos(cat.level(), data.getStationPos(), rem, false);
                    pulledTotal -= rem.getCount();
                    break;
                }
            }
        }
        for (BlockPos inPos : data.getLinkedInputs()) {
            while (pulledTotal < maxCount) {
                ItemStack fromInput = extractFromPos(cat.level(), inPos, predicate, maxCount - pulledTotal);
                if (fromInput.isEmpty()) break;
                pulledTotal += fromInput.getCount();
                ItemStack rem = cat.getCatPack().addItem(fromInput);
                if (!rem.isEmpty()) {
                    insertIntoPos(cat.level(), inPos, rem, false);
                    pulledTotal -= rem.getCount();
                    break;
                }
            }
        }
        return pulledTotal;
    }

    public static ItemStack extractFromPos(Level level, BlockPos pos, Predicate<ItemStack> predicate, int maxCount) {
        IItemHandler handler = getHandlerAt(level, pos, null);
        if (handler == null) handler = getHandlerAt(level, pos, Direction.DOWN);
        if (handler == null) return ItemStack.EMPTY;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack inSlot = handler.getStackInSlot(i);
            if (!inSlot.isEmpty() && predicate.test(inSlot)) {
                ItemStack extracted = handler.extractItem(i, maxCount, false);
                if (!extracted.isEmpty()) return extracted;
            }
        }
        return ItemStack.EMPTY;
    }

    /** True if the pack, the station or a linked input holds something that matches. */
    public static boolean hasSupply(TalentedCat cat, Predicate<ItemStack> predicate) {
        SimpleContainer pack = cat.getCatPack();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (!s.isEmpty() && predicate.test(s)) return true;
        }
        JobData data = cat.getJobData();
        if (data.getStationPos() != null && holds(cat.level(), data.getStationPos(), predicate)) return true;
        for (BlockPos in : data.getLinkedInputs()) if (holds(cat.level(), in, predicate)) return true;
        return false;
    }

    private static boolean holds(Level level, BlockPos pos, Predicate<ItemStack> predicate) {
        IItemHandler handler = getHandlerAt(level, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && predicate.test(s) && !handler.extractItem(i, 1, true).isEmpty()) return true;
        }
        return false;
    }

    /** How many matching items the cat could use: its pack, the station and the linked inputs. */
    public static int countSupply(TalentedCat cat, Predicate<ItemStack> predicate) {
        JobData data = cat.getJobData();
        int n = countInPack(cat, predicate) + countAt(cat.level(), data.getStationPos(), predicate, true);
        for (BlockPos in : data.getLinkedInputs()) n += countAt(cat.level(), in, predicate, true);
        return n;
    }

    /** How many matching items lie in its pack, the station (output slots too) and the linked outputs. */
    public static int countEverywhere(TalentedCat cat, Predicate<ItemStack> predicate) {
        JobData data = cat.getJobData();
        int n = countInPack(cat, predicate) + countAt(cat.level(), data.getStationPos(), predicate, false);
        for (BlockPos out : data.getLinkedOutputs()) n += countAt(cat.level(), out, predicate, false);
        return n;
    }

    private static int countInPack(TalentedCat cat, Predicate<ItemStack> predicate) {
        int n = 0;
        for (int i = 0; i < cat.getCatPack().getContainerSize(); i++) {
            ItemStack s = cat.getCatPack().getItem(i);
            if (!s.isEmpty() && predicate.test(s)) n += s.getCount();
        }
        return n;
    }

    private static int countAt(Level level, @Nullable BlockPos pos, Predicate<ItemStack> predicate, boolean toTake) {
        IItemHandler handler = getHandlerAt(level, pos, null);
        int n = 0;
        for (int i = 0; handler != null && i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && predicate.test(s) && (!toTake || !handler.extractItem(i, 1, true).isEmpty())) n += s.getCount();
        }
        return n;
    }

    /**
     * Moves material from the pack into the station's supply slots, except the number of each item that {@code keep} names.
     * One slot for each kind, so that one material does not take the place of the others; the rest waits in the pack.
     */
    public static void restockSupplies(TalentedCat cat, com.kittytalents.block.KittyWorkStationBlockEntity station, Predicate<ItemStack> material, ToIntFunction<ItemStack> keep) {
        SimpleContainer pack = cat.getCatPack();
        var slots = station.getInventory();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (s.isEmpty() || !material.test(s)) continue;
            int to = -1;
            for (int slot = com.kittytalents.block.KittyWorkStationBlockEntity.SUPPLY_END - 1; slot >= com.kittytalents.block.KittyWorkStationBlockEntity.SUPPLY_START; slot--) {
                ItemStack there = slots.getStackInSlot(slot);
                if (there.isEmpty() && (to < 0 || slots.getStackInSlot(to).isEmpty()) || ItemStack.isSameItemSameTags(there, s)) to = slot;
            }
            int spare = Math.min(s.getCount(), countInPack(cat, p -> p.is(s.getItem())) - keep.applyAsInt(s));
            if (to < 0 || spare <= 0) continue;
            int moved = spare - slots.insertItem(to, s.copyWithCount(spare), false).getCount();
            if (moved > 0) pack.removeItem(i, moved);
        }
    }

    /** Puts one stack into the station's output slots, then the linked outputs. Returns what did not fit. */
    public static ItemStack insertIntoDepot(TalentedCat cat, ItemStack stack) {
        JobData data = cat.getJobData();
        ItemStack rem = insertIntoPos(cat.level(), data.getStationPos(), stack, false);
        for (BlockPos out : data.getLinkedOutputs()) {
            if (rem.isEmpty()) break;
            rem = insertIntoPos(cat.level(), out, rem, false);
        }
        return rem;
    }

    /** True if the pack holds more of anything than the cat keeps for its work. */
    public static boolean hasSurplus(TalentedCat cat, ToIntFunction<ItemStack> keep) {
        SimpleContainer pack = cat.getCatPack();
        Map<Item, Integer> kept = new HashMap<>();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (!s.isEmpty() && kept.merge(s.getItem(), s.getCount(), Integer::sum) > keep.applyAsInt(s)) return true;
        }
        return false;
    }

    /**
     * Deposits items from the cat's pack into the bound station buffer or linked outputs, except the number of each item
     * that {@code keep} names (null: keep nothing).
     * Returns true if at least one item was deposited or the pack had nothing to deposit.
     */
    public static boolean depositPackToStationOrOutputs(TalentedCat cat, @Nullable ToIntFunction<ItemStack> keep) {
        SimpleContainer pack = cat.getCatPack();
        Map<Item, Integer> kept = new HashMap<>();
        boolean hadItems = false;
        boolean movedAny = false;

        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack s = pack.getItem(i);
            if (s.isEmpty()) continue;
            int stay = keep == null ? 0 : Math.max(0, Math.min(s.getCount(), keep.applyAsInt(s) - kept.getOrDefault(s.getItem(), 0)));
            if (stay > 0) kept.merge(s.getItem(), stay, Integer::sum);
            int surplus = s.getCount() - stay;
            if (surplus <= 0) continue;

            hadItems = true;
            ItemStack rem = insertIntoDepot(cat, s.copyWithCount(surplus));
            if (rem.getCount() != surplus) {
                movedAny = true;
                pack.setItem(i, stay + rem.getCount() == 0 ? ItemStack.EMPTY : s.copyWithCount(stay + rem.getCount()));
            }
        }
        return !hadItems || movedAny;
    }
}
