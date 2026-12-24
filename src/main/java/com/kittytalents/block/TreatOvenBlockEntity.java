package com.kittytalents.block;

import com.kittytalents.recipe.TreatBakingRecipe;
import com.kittytalents.registry.ModBlockEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.kittytalents.platform.energy.EnergyStorage;
import com.kittytalents.platform.energy.IEnergyStorage;
import com.kittytalents.platform.Lazy;
import com.kittytalents.platform.items.IItemHandler;
import com.kittytalents.platform.items.ItemStackHandler;
import com.kittytalents.platform.items.RangedWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Automated baking machine for cat treats and meals.
 * Slots 0..2: Ingredient inputs
 * Slot 3: Fuel input
 * Slot 4: Output
 * Optional FE energy storage (10,000 FE): boosts baking speed up to +100%.
 */
public class TreatOvenBlockEntity extends BlockEntity implements com.kittytalents.platform.items.ItemHandlerWorldlyContainer {
    public static final int SLOT_ING_0 = 0;
    public static final int SLOT_ING_1 = 1;
    public static final int SLOT_ING_2 = 2;
    public static final int SLOT_FUEL = 3;
    public static final int SLOT_OUTPUT = 4;
    public static final int TOTAL_SLOTS = 5;

    private final ItemStackHandler inventory = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == SLOT_OUTPUT) return false;
            if (slot == SLOT_FUEL) return com.kittytalents.util.Sided.burnTime(stack, null) > 0;
            return true;
        }
    };

    private final EnergyStorage energyStorage = new EnergyStorage(10000, 200, 200);
    private final Lazy<IItemHandler> fullItemCap = Lazy.of(() -> inventory);
    private final Lazy<IItemHandler> topInputCap = Lazy.of(() -> new RangedWrapper(inventory, 0, 3));
    private final Lazy<IItemHandler> sideFuelCap = Lazy.of(() -> new RangedWrapper(inventory, 0, 4) {
        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            // Fuel only goes to the fuel slot: a hopper tries the ingredient slots first and would fill them with coal.
            return slot != SLOT_FUEL && inventory.isItemValid(SLOT_FUEL, stack) ? stack : super.insertItem(slot, stack, simulate);
        }
    });
    private final Lazy<IItemHandler> bottomOutputCap = Lazy.of(() -> new RangedWrapper(inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1) {
        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return stack;
        }
    });

    private int burnTime = 0;
    private int maxBurnTime = 0;
    private int cookProgress = 0;
    private int maxCookProgress = 120;

    public TreatOvenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TREAT_OVEN.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    public EnergyStorage getEnergyStorage() { return energyStorage; }
    public int getBurnTime() { return burnTime; }
    public int getMaxBurnTime() { return maxBurnTime; }
    public int getCookProgress() { return cookProgress; }
    public int getMaxCookProgress() { return maxCookProgress; }

    public static void tick(Level level, BlockPos pos, BlockState state, TreatOvenBlockEntity oven) {
        if (level.isClientSide()) return;

        boolean dirty = false;
        if (oven.burnTime > 0) {
            oven.burnTime--;
            dirty = true;
        }

        SimpleContainer recipeContainer = new SimpleContainer(3);
        for (int i = 0; i < 3; i++) {
            recipeContainer.setItem(i, oven.inventory.getStackInSlot(i));
        }

        ItemStack craftResult = ItemStack.EMPTY;
        int recipeCookTime = 120;

        Optional<TreatBakingRecipe> recipeOpt = level instanceof net.minecraft.server.level.ServerLevel sl
                ? sl.recipeAccess().getRecipeFor(ModRecipes.TREAT_BAKING_TYPE.get(),
                        new com.kittytalents.recipe.KittyRecipeInput(recipeContainer, 3), sl).map(net.minecraft.world.item.crafting.RecipeHolder::value)
                : Optional.empty();
        if (recipeOpt.isPresent()) {
            craftResult = recipeOpt.get().getResult().copy();
            recipeCookTime = recipeOpt.get().getCookTime();
        } else {
            craftResult = getFallbackBakingResult(recipeContainer);
        }

        if (!craftResult.isEmpty() && oven.canOutput(craftResult)) {
            oven.maxCookProgress = recipeCookTime;

            // Consume fuel if not burning
            if (oven.burnTime <= 0) {
                ItemStack fuel = oven.inventory.getStackInSlot(SLOT_FUEL);
                int fuelBurn = com.kittytalents.util.Sided.burnTime(fuel, null);
                if (fuelBurn > 0) {
                    oven.burnTime = fuelBurn;
                    oven.maxBurnTime = fuelBurn;
                    ItemStack remainder = fuel.getCraftingRemainder() == null ? ItemStack.EMPTY : fuel.getCraftingRemainder().create();
                    fuel.shrink(1);
                    if (fuel.isEmpty()) {
                        oven.inventory.setStackInSlot(SLOT_FUEL, remainder);
                    }
                    dirty = true;
                }
            }

            if (oven.burnTime > 0) {
                int step = 1;
                // Optional FE speed boost: +100% speed when 20 FE/tick is available
                if (oven.energyStorage.getEnergyStored() >= 20) {
                    oven.energyStorage.extractEnergy(20, false);
                    step = 2;
                }
                oven.cookProgress += step;
                if (oven.cookProgress >= oven.maxCookProgress) {
                    oven.cookProgress = 0;
                    for (int i = 0; i < 3; i++) {
                        ItemStack s = oven.inventory.getStackInSlot(i);
                        if (!s.isEmpty()) {
                            s.shrink(1);
                            if (s.isEmpty()) oven.inventory.setStackInSlot(i, ItemStack.EMPTY);
                        }
                    }
                    ItemStack currentOut = oven.inventory.getStackInSlot(SLOT_OUTPUT);
                    if (currentOut.isEmpty()) {
                        oven.inventory.setStackInSlot(SLOT_OUTPUT, craftResult.copy());
                    } else {
                        currentOut.grow(craftResult.getCount());
                    }
                    level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.3F);
                }
                dirty = true;
            } else if (oven.cookProgress > 0) {
                oven.cookProgress = Math.max(0, oven.cookProgress - 2);
                dirty = true;
            }
        } else if (oven.cookProgress > 0) {
            oven.cookProgress = 0;
            dirty = true;
        }

        if (dirty) {
            oven.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    private boolean canOutput(ItemStack result) {
        if (result.isEmpty()) return false;
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) return true;
        if (!ItemStack.isSameItemSameComponents(out, result)) return false;
        return out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    public static ItemStack getFallbackBakingResult(SimpleContainer container) {
        boolean hasCatnip = false;
        boolean hasWheat = false;
        boolean hasGold = false;
        boolean hasDiamond = false;
        boolean hasSalmon = false;
        boolean hasRice = false;
        int count = 0;
        for (int i = 0; i < 3; i++) {
            ItemStack s = container.getItem(i);
            if (s.isEmpty()) continue;
            count++;
            if (s.is(ModItems.CATNIP.get())) hasCatnip = true;
            else if (s.is(Items.WHEAT)) hasWheat = true;
            else if (s.is(Items.GOLD_INGOT)) hasGold = true;
            else if (s.is(Items.DIAMOND)) hasDiamond = true;
            else if (s.is(Items.SALMON) || s.is(Items.COOKED_SALMON)) hasSalmon = true;
            else if (s.is(ModItems.RICE_GRAIN.get()) || s.is(ModItems.RICE_BOWL.get())) hasRice = true;
        }
        if (count == 2 && hasCatnip && hasWheat) {
            return new ItemStack(ModItems.CATNIP_TREAT.get(), 2);
        }
        if (count == 2 && hasCatnip && hasGold) {
            return new ItemStack(ModItems.SUPER_CATNIP_TREAT.get(), 1);
        }
        if (count == 2 && hasCatnip && hasDiamond) {
            return new ItemStack(ModItems.MASTER_CATNIP_TREAT.get(), 1);
        }
        if (count == 2 && hasSalmon && hasRice) {
            return new ItemStack(ModItems.SALMON_SUSHI.get(), 2);
        }
        return ItemStack.EMPTY;
    }

    public void dropContents() {
        if (level != null) {
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack s = inventory.getStackInSlot(i);
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                }
            }
        }
    }

    private static final int[] SLOTS_TOP = { 0, 1, 2 };
    private static final int[] SLOTS_SIDE = { 0, 1, 2, SLOT_FUEL };
    private static final int[] SLOTS_BOTTOM = { SLOT_OUTPUT };

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) return SLOTS_BOTTOM;
        if (side == Direction.UP) return SLOTS_TOP;
        return SLOTS_SIDE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == Direction.DOWN || slot == SLOT_OUTPUT) return false;
        if (slot == SLOT_FUEL) return side != Direction.UP && com.kittytalents.util.Sided.burnTime(stack, null) > 0;
        // Fuel from the side only goes to the fuel slot: a hopper tries the ingredient slots first.
        return slot >= 0 && slot < 3 && (side == Direction.UP || !getInventory().isItemValid(SLOT_FUEL, stack));
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot == SLOT_OUTPUT;
    }

    @Override
    public @Nullable IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == Direction.DOWN) return bottomOutputCap.get();
        if (side == Direction.UP) return topInputCap.get();
        if (side != null) return sideFuelCap.get();
        return fullItemCap.get();
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        writeKitty(tag);
        com.kittytalents.util.NbtCompat.write(output, tag);
    }

    /** The block's own data, with the same keys as 1.20.1. */
    protected void writeKitty(CompoundTag tag) {
        tag.put("Inventory", inventory.serializeNBT(com.kittytalents.util.NbtCompat.registries(level)));
        tag.putInt("BurnTime", burnTime);
        tag.putInt("MaxBurnTime", maxBurnTime);
        tag.putInt("CookProgress", cookProgress);
        tag.putInt("MaxCookProgress", maxCookProgress);
        tag.putInt("Energy", energyStorage.getEnergyStored());
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        readKitty(com.kittytalents.util.NbtCompat.read(input), input.lookup());
    }

    protected void readKitty(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (tag.contains("Inventory")) inventory.deserializeNBT(registries, tag.getCompoundOrEmpty("Inventory"));
        burnTime = tag.getIntOr("BurnTime", 0);
        maxBurnTime = tag.getIntOr("MaxBurnTime", 0);
        cookProgress = tag.getIntOr("CookProgress", 0);
        maxCookProgress = Math.max(1, tag.getIntOr("MaxCookProgress", 0));
        if (tag.contains("Energy")) {
            energyStorage.deserializeNBT(registries, net.minecraft.nbt.IntTag.valueOf(tag.getIntOr("Energy", 0))); // set, not add (5.0)
        }
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeKitty(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Drops the contents when the block is broken or replaced (1.20.1 did this in Block#onRemove). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropContents();
    }
}
