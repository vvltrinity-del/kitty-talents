package com.kittytalents.block;

import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.ProductionTier;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.recipe.HabitatProductionRecipe;
import com.kittytalents.registry.ModBlockEntities;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.registry.ModRecipes;
import com.kittytalents.talent.Talents;
import com.kittytalents.util.CatFoodHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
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

import java.util.List;
import java.util.UUID;

/**
 * Habitat 2.0: Houses a worker cat inside as NBT (or links by UUID), supports optional FE boost,
 * food & catalyst inputs, data-driven HabitatProductionRecipe lookup, redstone pause, and comparator output.
 * Slots:
 * 0..3 = Upgrades
 * 4..7 = Outputs
 * 8 = Food Input
 * 9 = Catalyst Input
 */
public class KittyHabitatBlockEntity extends BlockEntity implements com.kittytalents.platform.items.ItemHandlerWorldlyContainer {
    public static final int SLOT_FOOD_IN = 8;
    public static final int SLOT_CATALYST_IN = 9;
    public static final int TOTAL_SLOTS = 10;
    public static final int ENERGY_PER_TICK = 40;
    private static final int MAX_HUNGER = 120;
    private static final int HUNGRY = 50;
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TAG_RAW_MATERIALS_C =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "raw_materials"));
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TAG_RAW_MATERIALS_FORGE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("forge", "raw_materials"));
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TAG_ORES_C =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "ores"));
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TAG_ORES_FORGE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("forge", "ores"));

    private final ItemStackHandler inventory = new ItemStackHandler(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }

        /** One upgrade per slot, four in all (a slot used to take 64, and every one of them counted). */
        @Override
        public int getSlotLimit(int slot) {
            return slot >= 0 && slot <= 3 ? 1 : super.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot >= 0 && slot <= 3) return isUpgradeItem(stack);
            if (slot >= 4 && slot <= 7) return false;
            if (slot == SLOT_FOOD_IN) return CatFoodHelper.isEdibleByCat(stack, null);
            if (slot == SLOT_CATALYST_IN) return isCatalyst(level, stack);
            return false;
        }
    };

    private final EnergyStorage energyStorage = new EnergyStorage(20000, 400, 400);
    private final Lazy<IItemHandler> itemHandler = Lazy.of(() -> inventory);
    private final Lazy<IItemHandler> bottomHandler = Lazy.of(() -> new RangedWrapper(inventory, 4, 8) {
        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return stack;
        }
    });
    private final Lazy<IItemHandler> topSideHandler = Lazy.of(() -> new IItemHandler() {
        @Override
        public int getSlots() {
            return TOTAL_SLOTS;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            if (slot >= 0 && slot <= 3 && isUpgradeItem(stack)) {
                return inventory.insertItem(slot, stack, simulate);
            }
            if (slot == SLOT_FOOD_IN && CatFoodHelper.isEdibleByCat(stack, null)) {
                return inventory.insertItem(slot, stack, simulate);
            }
            if (slot == SLOT_CATALYST_IN) {
                return inventory.insertItem(slot, stack, simulate);
            }
            return stack;
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot >= 4 && slot <= 7) {
                return inventory.extractItem(slot, amount, simulate);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }
    });

    /** 1 to 6 for a productivity upgrade, else 0. */
    public static int upgradeTier(ItemStack stack) {
        var tiers = List.of(ModItems.UPGRADE_PRODUCTIVITY_1, ModItems.UPGRADE_PRODUCTIVITY_2, ModItems.UPGRADE_PRODUCTIVITY_3,
                ModItems.UPGRADE_PRODUCTIVITY_4, ModItems.UPGRADE_PRODUCTIVITY_5, ModItems.UPGRADE_PRODUCTIVITY_6);
        for (int i = 0; i < tiers.size(); i++) if (stack.is(tiers.get(i).get())) return i + 1;
        return 0;
    }

    /** Saves and syncs the slots. Shift-clicks change a stack in place, which the slots themselves don't notice. */
    public void contentsChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static boolean isUpgradeItem(ItemStack stack) {
        return stack.is(ModItems.UPGRADE_PRODUCTIVITY_1.get()) ||
               stack.is(ModItems.UPGRADE_PRODUCTIVITY_2.get()) ||
               stack.is(ModItems.UPGRADE_PRODUCTIVITY_3.get()) ||
               stack.is(ModItems.UPGRADE_PRODUCTIVITY_4.get()) ||
               stack.is(ModItems.UPGRADE_PRODUCTIVITY_5.get()) ||
               stack.is(ModItems.UPGRADE_PRODUCTIVITY_6.get()) ||
               stack.is(ModItems.UPGRADE_SMELTER.get());
    }

    /** Catalyst slot: the Resource and Catnip Catalysts, and anything a Habitat production recipe uses as its catalyst. */
    public static boolean isCatalyst(@Nullable Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ModItems.RESOURCE_CATALYST.get()) || stack.is(ModItems.CATNIP_CATALYST.get())) return true;
        if (level instanceof ServerLevel sl) {
            for (var holder : sl.recipeAccess().getRecipes()) {
                if (holder.value() instanceof HabitatProductionRecipe recipe
                        && recipe.getCatalyst().isPresent() && recipe.getCatalyst().get().test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True if a Smelter Upgrade sits in one of the upgrade slots (5.1). */
    public boolean hasSmelter() {
        for (int i = 0; i <= 3; i++) {
            if (inventory.getStackInSlot(i).is(ModItems.UPGRADE_SMELTER.get())) return true;
        }
        return false;
    }

    /** Smelter Upgrade (5.1): smelts raw materials/ores via furnace or blasting recipes, keeping count. */
    public static ItemStack smelted(@Nullable Level level, ItemStack stack) {
        if (stack.isEmpty() || !(level instanceof ServerLevel sl)) return stack;
        boolean raw = stack.is(TAG_RAW_MATERIALS_C) || stack.is(TAG_RAW_MATERIALS_FORGE)
                || stack.is(TAG_ORES_C) || stack.is(TAG_ORES_FORGE);
        if (!raw) return stack;
        var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stack);
        var recipe = sl.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, sl)
                .map(h -> h.value().assemble(input))
                .or(() -> sl.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BLASTING, input, sl)
                        .map(h -> h.value().assemble(input)));
        if (recipe.isEmpty()) return stack;
        ItemStack out = recipe.get().copy();
        if (out.isEmpty()) return stack;
        out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * stack.getCount()));
        return out;
    }

    private UUID assignedCatUUID = null;
    private String assignedCatName = "";
    private CatVariant assignedCatVariant = CatVariant.TABBY;
    private ProductionTier assignedCatResourceTier = ProductionTier.STANDARD;
    private String assignedCatMutation = "NONE";
    private int assignedCatLevel = 1;
    private boolean assignedCatFemale = false;
    private String assignedCatRole = "";
    private boolean isPaused = false;
    private CompoundTag storedCat = new CompoundTag();
    private int housedHunger = 100;

    private int progress = 0;
    /** How many more times it produces with the food it used last. */
    private int supplyLeft = 0;
    /** Fractional progress from trait speed (5.0): progress gains step x speed per tick. */
    private float progressCarry = 0;
    /** Trait / bond / neighbour modifiers (5.0), refreshed every 100 ticks; lines are synced for the screen. */
    private com.kittytalents.core.living.HabitatModifiers.Mods mods = com.kittytalents.core.living.HabitatModifiers.Mods.NONE;
    private java.util.List<String> modLines = java.util.List.of();
    private int maxProgress = 160;
    private int totalCycles = 0;
    private int totalResources = 0;
    /** What the habitat is doing. Synced to open screens through {@link #dataAccess} (the text used to be server-only). */
    public enum Status { IDLE, WORKING, PAUSED, PAUSED_REDSTONE, WORKER_DOWN, WORKER_STARVING, OUTPUT_FULL, NO_SUPPLIES }
    private Status status = Status.IDLE;

    private int feedCooldown = 0;
    private HabitatProductionRecipe activeRecipe = null;
    /** Stored FE the Habitat holds. */
    public static final int ENERGY_CAPACITY = 20000;

    /** FE per tick for double speed (server config habitatFePerTick). */
    public static int energyPerTick() {
        return com.kittytalents.config.KittyTalentsConfig.COMMON.habitatFePerTick.get();
    }

    /** Synced values for the screen (5.1.1 added energy). The client menu must use the same count. */
    public static final int DATA_COUNT = 7;

    /** Live values for an open screen: progress, max progress, total cycles, paused flag, status ordinal, energy. */
    public final net.minecraft.world.inventory.ContainerData dataAccess = new net.minecraft.world.inventory.ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> maxProgress;
                case 2 -> totalCycles & 0xFFFF; // each value is sent as a short: low and high half
                case 3 -> isPaused ? 1 : 0;
                case 4 -> status.ordinal();
                case 5 -> Math.min(Short.MAX_VALUE, energyStorage.getEnergyStored()); // sent as a short; capacity is 20000
                case 6 -> totalCycles >>> 16;
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    private int simulationCooldown = 0;
    /** Seconds a linked (not housed) worker may be missing before the Habitat lets it go; it makes things until then. */
    private static final int MISSING_CHECKS = 60;
    private int missingChecks = 0;
    private TalentedCat cachedWorkerCat = null;
    private int cachedYieldMultiplier = 1;
    private int cachedCycleMultiplier = 1;
    private ItemStack cachedProducedItem = ItemStack.EMPTY;
    private boolean workerValid = false;

    public KittyHabitatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KITTY_HABITAT.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    public EnergyStorage getEnergyStorage() { return energyStorage; }
    public int getProgress() { return progress; }
    public int getMaxProgress() { return maxProgress; }
    public int getTotalCycles() { return totalCycles; }
    public int getTotalResources() { return totalResources; }
    public boolean isPaused() { return isPaused; }
    public void setPaused(boolean paused) { this.isPaused = paused; setChanged(); }

    public UUID getAssignedCatUUID() { return assignedCatUUID; }
    public String getAssignedCatName() { return assignedCatName; }
    public CatVariant getAssignedCatVariant() { return assignedCatVariant; }
    public ProductionTier getAssignedCatResourceTier() { return assignedCatResourceTier; }
    public String getAssignedCatMutation() { return assignedCatMutation; }
    public int getAssignedCatLevel() { return assignedCatLevel; }
    public boolean isAssignedCatFemale() { return assignedCatFemale; }
    public String getAssignedCatRole() { return assignedCatRole; }
    public Status getStatus() { return status; }
    /** English status text (kept for Jade and older callers). */
    public String getStatusMessage() { return statusText(status, assignedCatResourceTier); }
    public static String statusText(Status st, ProductionTier tier) {
        return switch (st) {
            case IDLE -> "Idle - No Worker Assigned";
            case WORKING -> "Working (" + tier.getDisplayName() + ")";
            case PAUSED -> "Paused";
            case PAUSED_REDSTONE -> "Paused (Redstone)";
            case WORKER_DOWN -> "Worker Incapacitated";
            case WORKER_STARVING -> "Worker Starving (<20 Hunger)";
            case OUTPUT_FULL -> "Output Full";
            case NO_SUPPLIES -> "Needs Food";
        };
    }

    /** Screen "Dismiss Worker": a housed cat is released beside the habitat; a linked worker is just unassigned. */
    public void dismissWorker() {
        if (hasStoredCat()) releaseHousedCat(worldPosition.above());
        else removeWorker();
    }
    public boolean hasStoredCat() { return storedCat != null && !storedCat.isEmpty(); }

    // ---------------------------------------------------------------- 5.0 traits and bond in the Habitat

    /** True if a cat works here (housed, or assigned and alive in the world). */
    public boolean hasWorker() { return assignedCatUUID != null || hasStoredCat(); }

    /** The worker's personality: the live cat's, or the housed cat's saved one (NONE for old saves without it). */
    public com.kittytalents.core.living.CatTrait workerTrait() {
        if (cachedWorkerCat != null) return cachedWorkerCat.getTrait();
        return hasStoredCat() ? com.kittytalents.core.living.CatTrait.byId(storedCat.getStringOr("Trait", "")) : com.kittytalents.core.living.CatTrait.NONE;
    }

    /** The worker's rank in a talent: the live cat's, or the housed cat's saved one. */
    public int workerTalent(com.kittytalents.talent.Talent talent) {
        if (cachedWorkerCat != null) return cachedWorkerCat.getTalentLevel(talent);
        return hasStoredCat() ? storedCat.getCompoundOrEmpty("Talents").getIntOr(talent.getId(), 0) : 0;
    }

    public int workerBondLevel() {
        if (cachedWorkerCat != null) return cachedWorkerCat.getBondLevel();
        return hasStoredCat() ? com.kittytalents.core.living.CatBond.levelFor(storedCat.getIntOr("Bond", 0)) : 0;
    }

    @Nullable
    public UUID workerOwner() {
        if (cachedWorkerCat != null) return com.kittytalents.util.Owners.uuid(cachedWorkerCat);
        return hasStoredCat() && com.kittytalents.util.NbtCompat.hasUUID(storedCat, "Owner") ? com.kittytalents.util.NbtCompat.getUUID(storedCat, "Owner") : null;
    }

    /** Combined speed multiplier as last synced (client screen). */
    private float clientSpeed = 1.0F;

    public float getSyncedSpeed() { return level != null && level.isClientSide() ? clientSpeed : mods.speed(); }

    /** The modifier lines for the worker card ("Shy: alone, +20%"); synced to the client. */
    public java.util.List<String> getModifierLines() { return modLines; }

    public com.kittytalents.core.living.HabitatModifiers.Mods getModifiers() { return mods; }

    @Override
    public void onLoad() {
        super.onLoad();
        com.kittytalents.core.living.HabitatModifiers.loaded(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        com.kittytalents.core.living.HabitatModifiers.unloaded(level, worldPosition);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        com.kittytalents.core.living.HabitatModifiers.unloaded(level, worldPosition);
    }

    public CompoundTag getStoredCatTag() { return storedCat; }

    /**
     * Houses a physical TalentedCat inside the Habitat as NBT (like Productive Bees),
     * releasing any previously housed cat first.
     */
    public boolean houseWorker(TalentedCat cat) {
        if (cat == null || level == null || level.isClientSide()) return false;
        if (hasStoredCat()) {
            releaseHousedCat(worldPosition.above());
        }
        if (cat.isTwined()) {
            com.kittytalents.entity.TwineManager.endForCat(cat, "Cat entered Production Habitat.");
        }
        cat.stopRiding();
        cat.ejectPassengers();

        CompoundTag catNbt = new CompoundTag();
        catNbt.merge(com.kittytalents.util.NbtCompat.saveEntity(cat));
        this.storedCat = catNbt;
        this.housedHunger = cat.getHunger();
        if (level instanceof ServerLevel sl) com.kittytalents.core.CatDirectory.get(sl).markHeld(cat.getUUID(), "Habitat");

        assignWorker(
                cat.getUUID(),
                cat.getName().getString(),
                cat.getCatVariant(),
                cat.getProductionTier(),
                cat.getCatLevel(),
                cat.isFemale(),
                cat.getCatVariant().getTraitDescription(),
                cat.getMutation().name()
        );
        cat.discard();
        return true;
    }

    /**
     * Releases the housed cat back into the world as a live TalentedCat entity.
     */
    @Nullable
    public TalentedCat releaseHousedCat(@Nullable BlockPos spawnPos) {
        if (!hasStoredCat() || !(level instanceof ServerLevel sl)) {
            removeWorker();
            return null;
        }
        TalentedCat cat = ModEntities.TALENTED_CAT.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (cat != null) {
            com.kittytalents.util.NbtCompat.loadEntity(cat, storedCat);
            cat.setHunger(Math.max(20, housedHunger));
            BlockPos target = spawnPos != null ? spawnPos : worldPosition.above();
            if (!sl.getBlockState(target).getCollisionShape(sl, target).isEmpty()) { // stacked Habitats, a low roof
                BlockPos free = com.kittytalents.network.PacketConductCat.findSafeSpotAround(sl, worldPosition);
                if (free != null) target = free;
            }
            cat.snapTo(target.getX() + 0.5D, target.getY() + 0.1D, target.getZ() + 0.5D, 0.0F, 0.0F);
            cat.setOrderedToSit(false);
            if (!com.kittytalents.core.CatDirectory.get(sl).isStale(cat) && sl.addFreshEntity(cat)) {
                sl.playSound(null, target, com.kittytalents.util.CatSounds.purreow(), SoundSource.NEUTRAL, 1.0F, 1.1F);
            } else {
                cat = null; // 6.1: refused as a stale copy (the cat was rebuilt with the Producer Stick)
            }
        }
        this.storedCat = new CompoundTag();
        removeWorker();
        return cat;
    }

    public void assignWorker(UUID uuid, String name, CatVariant variant, ProductionTier tier, int level, boolean female, String role, String mutation) {
        this.assignedCatUUID = uuid;
        this.assignedCatName = name;
        this.assignedCatVariant = variant != null ? variant : CatVariant.TABBY;
        this.assignedCatResourceTier = tier != null ? tier : ProductionTier.STANDARD;
        this.assignedCatMutation = mutation != null ? mutation : "NONE";
        this.assignedCatLevel = Math.max(1, level);
        this.assignedCatFemale = female;
        this.assignedCatRole = role;
        this.progress = 0;
        this.status = Status.WORKING;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void assignWorker(UUID uuid, String name, CatVariant variant, ProductionTier tier, int level, boolean female, String role) {
        assignWorker(uuid, name, variant, tier, level, female, role, "NONE");
    }

    public void setWorker(TalentedCat cat) {
        if (cat != null) {
            if (level != null && !level.isClientSide()) {
                houseWorker(cat);
            } else {
                assignWorker(cat.getUUID(), cat.getName().getString(), cat.getCatVariant(), cat.getProductionTier(), cat.getCatLevel(), cat.isFemale(), cat.getCatVariant().getTraitDescription(), cat.getMutation().name());
            }
        }
    }

    public void assignWorker(UUID uuid, String name, CatVariant variant, int level, boolean female, String role) {
        assignWorker(uuid, name, variant, ProductionTier.STANDARD, level, female, role, "NONE");
    }

    public void removeWorker() {
        this.assignedCatUUID = null;
        this.assignedCatName = "";
        this.assignedCatVariant = CatVariant.TABBY;
        this.assignedCatResourceTier = ProductionTier.STANDARD;
        this.assignedCatMutation = "NONE";
        this.assignedCatLevel = 1;
        this.assignedCatRole = "";
        this.progress = 0;
        this.status = Status.IDLE;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, KittyHabitatBlockEntity habitat) {
        if (level.isClientSide()) return;
        if (habitat.hasStoredCat() && com.kittytalents.core.VanillaRevert.removing(level.getServer())) {
            habitat.releaseHousedCat(pos.above());
            return;
        }
        Status before = habitat.status;
        if (habitat.hasStoredCat() && level.getGameTime() % 100L == 0L && level instanceof ServerLevel sl
                && com.kittytalents.util.NbtCompat.hasUUID(habitat.storedCat, "UUID")) {
            java.util.UUID housedId = com.kittytalents.util.NbtCompat.getUUID(habitat.storedCat, "UUID");
            var entry = housedId == null ? null : com.kittytalents.core.CatDirectory.get(sl).getEntry(housedId);
            if (entry != null && habitat.storedCat.getLongOr(com.kittytalents.core.CatDirectory.KEY_GENERATION, 0L) < entry.generation) {
                habitat.storedCat = new CompoundTag();
                habitat.removeWorker();
                habitat.setChanged();
            }
        }
        tickInner(level, pos, habitat);
        if (habitat.status != before) { // keep the client copy (Jade, screens) in step with the status
            habitat.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    private static void tickInner(Level level, BlockPos pos, KittyHabitatBlockEntity habitat) {

        if (habitat.assignedCatUUID == null && !habitat.hasStoredCat()) {
            habitat.status = Status.IDLE;
            habitat.workerValid = false;
            habitat.cachedWorkerCat = null;
            if (habitat.progress > 0) {
                habitat.progress = 0;
                habitat.setChanged();
            }
            return;
        }

        if (--habitat.feedCooldown <= 0) {
            habitat.feedCooldown = 20;
            habitat.feedWorker(level);
        }

        if (habitat.isPaused || level.hasNeighborSignal(pos)) {
            habitat.status = level.hasNeighborSignal(pos) ? Status.PAUSED_REDSTONE : Status.PAUSED;
            return;
        }

        if (--habitat.simulationCooldown <= 0 || !habitat.workerValid) {
            habitat.simulationCooldown = 20;

            TalentedCat activeCat = null;
            if (!habitat.hasStoredCat() && level instanceof ServerLevel serverLevel && habitat.assignedCatUUID != null) {
                Entity e = serverLevel.getEntity(habitat.assignedCatUUID);
                if (e instanceof TalentedCat cat) {
                    activeCat = cat;
                    habitat.missingChecks = 0;
                    if (cat.isIncapacitated()) {
                        habitat.status = Status.WORKER_DOWN;
                        habitat.workerValid = false;
                        return;
                    }
                    if (cat.getHunger() <= 20) {
                        habitat.status = Status.WORKER_STARVING;
                        habitat.workerValid = false;
                        return;
                    }
                } else if (++habitat.missingChecks > MISSING_CHECKS) { // dead, given away or never there
                    habitat.missingChecks = 0;
                    habitat.removeWorker();
                    return;
                }
            }
            habitat.cachedWorkerCat = activeCat;

            if (activeCat != null) {
                habitat.assignedCatResourceTier = activeCat.getProductionTier();
                habitat.assignedCatMutation = activeCat.getMutation().name();
                habitat.assignedCatVariant = activeCat.getCatVariant();
                habitat.assignedCatLevel = activeCat.getCatLevel();
                habitat.assignedCatFemale = activeCat.isFemale();
            }

            habitat.status = Status.WORKING;
            habitat.cachedCycleMultiplier = ("NEKOMATA".equalsIgnoreCase(habitat.assignedCatMutation) ||
                    (activeCat != null && activeCat.getMutation() == com.kittytalents.entity.CatBreedingManager.MutationType.NEKOMATA)) ? 2 : 1;

            int speedBoost = 0;
            int yieldMultiplier = 1;
            for (int i = 0; i <= 3; i++) {
                ItemStack up = habitat.inventory.getStackInSlot(i);
                if (!up.isEmpty()) {
                    if (up.is(ModItems.UPGRADE_PRODUCTIVITY_1.get())) { speedBoost += 20; }
                    else if (up.is(ModItems.UPGRADE_PRODUCTIVITY_2.get())) { speedBoost += 35; yieldMultiplier += 1; }
                    else if (up.is(ModItems.UPGRADE_PRODUCTIVITY_3.get())) { speedBoost += 50; yieldMultiplier += 2; }
                    else if (up.is(ModItems.UPGRADE_PRODUCTIVITY_4.get())) { speedBoost += 65; yieldMultiplier += 3; }
                    else if (up.is(ModItems.UPGRADE_PRODUCTIVITY_5.get())) { speedBoost += 80; yieldMultiplier += 4; }
                    else if (up.is(ModItems.UPGRADE_PRODUCTIVITY_6.get())) { speedBoost += 100; yieldMultiplier += 5; }
                }
            }

            // Catalyst slot 9 bonus
            ItemStack catalyst = habitat.inventory.getStackInSlot(SLOT_CATALYST_IN);
            if (!catalyst.isEmpty() && (catalyst.is(ModItems.RESOURCE_CATALYST.get()) || catalyst.is(ModItems.CATNIP_CATALYST.get()))) {
                yieldMultiplier += 1;
            }

            {
                int moleCat = habitat.workerTalent(Talents.MOLE_CAT);
                if (moleCat > 0 &&
                    (habitat.assignedCatResourceTier == ProductionTier.IRON ||
                     habitat.assignedCatResourceTier == ProductionTier.GOLD ||
                     habitat.assignedCatResourceTier == ProductionTier.DIAMOND ||
                     habitat.assignedCatResourceTier == ProductionTier.COPPER ||
                     habitat.assignedCatResourceTier == ProductionTier.NETHERITE)) {
                    yieldMultiplier += moleCat;
                }
                if (habitat.assignedCatVariant == CatVariant.FISH) {
                    yieldMultiplier += habitat.workerTalent(Talents.FISHER_CAT);
                }
            }

            habitat.cachedYieldMultiplier = yieldMultiplier;

            // Check data-driven HabitatProductionRecipe first, then fallback to ProductionTier
            ItemStack baseResource = ItemStack.EMPTY;
            int baseDuration = habitat.assignedCatResourceTier.getBaseIntervalTicks();
            List<HabitatProductionRecipe> recipes = level instanceof net.minecraft.server.level.ServerLevel sl
                    ? sl.recipeAccess().getRecipes().stream()
                        .filter(h -> h.value().getType() == ModRecipes.HABITAT_PRODUCTION_TYPE.get())
                        .map(h -> (HabitatProductionRecipe) h.value()).toList()
                    : List.of();
            habitat.activeRecipe = null;
            for (HabitatProductionRecipe recipe : recipes) {
                if (recipe.matchesWorker(habitat.assignedCatResourceTier, habitat.assignedCatVariant, catalyst)) {
                    if (!recipe.getOutputs().isEmpty()) {
                        habitat.activeRecipe = recipe;
                        baseResource = recipe.getOutputs().get(0).stack().copy();
                        baseDuration = recipe.getDuration();
                        break;
                    }
                }
            }

            if (baseResource.isEmpty()) {
                if (habitat.assignedCatResourceTier != null && habitat.assignedCatResourceTier != ProductionTier.STANDARD) {
                    baseResource = habitat.assignedCatResourceTier.getProductionResult();
                } else if (habitat.assignedCatVariant != null && habitat.assignedCatVariant.isProductive()) {
                    baseResource = habitat.assignedCatVariant.getProductionResult();
                } else if (habitat.assignedCatResourceTier != null) {
                    baseResource = habitat.assignedCatResourceTier.getProductionResult();
                }
                if (baseResource.isEmpty()) {
                    baseResource = new ItemStack(Items.STRING);
                }
            }

            habitat.maxProgress = Math.max(20, baseDuration - speedBoost);
            ItemStack produced = baseResource.copy();
            produced.setCount(Math.min(produced.getMaxStackSize(), baseResource.getCount() * habitat.cachedYieldMultiplier * habitat.cachedCycleMultiplier));
            if (habitat.hasSmelter()) produced = smelted(level, produced);
            habitat.cachedProducedItem = produced;
            habitat.workerValid = true;
        }

        if (!habitat.workerValid) return;

        if (habitat.cachedProducedItem.isEmpty() || !habitat.canInsertOutput(habitat.cachedProducedItem)) {
            habitat.status = Status.OUTPUT_FULL;
            return;
        }

        // Producing uses up food from the supplies, more of it the higher the tier.
        if (habitat.supplyLeft <= 0) {
            if (habitat.inventory.extractItem(SLOT_FOOD_IN, 1, false).isEmpty()) {
                habitat.status = Status.NO_SUPPLIES;
                return;
            }
            habitat.supplyLeft = habitat.assignedCatResourceTier.cyclesPerFood();
        }
        if (habitat.status == Status.NO_SUPPLIES) habitat.status = Status.WORKING;

        // 5.0: trait, bond and neighbour modifiers (cached; staggered by position so a colony doesn't refresh at once).
        if ((level.getGameTime() + (pos.asLong() & 0xFF)) % com.kittytalents.core.living.HabitatModifiers.REFRESH_TICKS == 0
                || habitat.mods == com.kittytalents.core.living.HabitatModifiers.Mods.NONE && habitat.hasWorker() && level.getGameTime() % 20 == 0) {
            var next = com.kittytalents.core.living.HabitatModifiers.compute(level, pos, habitat);
            boolean changed = !next.lines().equals(habitat.modLines);
            habitat.mods = next;
            habitat.modLines = next.lines();
            if (changed) {
                habitat.setChanged();
                level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
            }
        }

        // 5.0 Nekomata spirit ward: a housed Nekomata keeps hostile mobs away from its Habitat.
        if ((level.getGameTime() + (pos.asLong() & 0x1F)) % 20 == 0 && "NEKOMATA".equalsIgnoreCase(habitat.assignedCatMutation)) {
            com.kittytalents.core.living.SpiritFire.ward(level, pos);
        }

        // Optional FE speed boost: +100% speed while there is energy for it
        int step = 1;
        if (habitat.energyStorage.getEnergyStored() >= energyPerTick()) {
            habitat.energyStorage.extractEnergy(energyPerTick(), false);
            step = 2;
        }

        habitat.progressCarry += step * habitat.mods.speed();
        int whole = (int) habitat.progressCarry;
        habitat.progressCarry -= whole;
        habitat.progress += whole;
        if (habitat.progress >= habitat.maxProgress) {
            habitat.progress = 0;
            habitat.supplyLeft = Math.min(habitat.supplyLeft, habitat.assignedCatResourceTier.cyclesPerFood()) - 1;
            ItemStack made = habitat.cachedProducedItem.copy();
            if (habitat.mods.output() > 1.0F) { // Greedy: extra output, the fraction as a chance
                float extra = made.getCount() * (habitat.mods.output() - 1.0F);
                int add = (int) extra + (level.getRandom().nextFloat() < extra - (int) extra ? 1 : 0);
                made.setCount(Math.min(made.getMaxStackSize(), made.getCount() + add));
            }
            habitat.insertOutput(habitat.canInsertOutput(made) ? made : habitat.cachedProducedItem.copy());
            if (habitat.activeRecipe != null && habitat.activeRecipe.getOutputs().size() > 1) {
                // 5.1.1: the recipe's other outputs (outputs[1..]), each by its chance. A Nekomata's double cycle rolls them
                // twice (as on 1.20.1). They never block the main product: no room, no extra.
                var extras = habitat.activeRecipe.getOutputs().subList(1, habitat.activeRecipe.getOutputs().size());
                for (int roll = 0; roll < habitat.cachedCycleMultiplier; roll++) {
                    for (ItemStack extraStack : rollExtras(extras, level.getRandom())) {
                        extraStack = extraStack.copy();
                        if (habitat.hasSmelter()) extraStack = smelted(level, extraStack);
                        if (!extraStack.isEmpty() && habitat.canInsertOutput(extraStack)) habitat.insertOutput(extraStack);
                    }
                }
            }
            if (habitat.mods.curious() && level.getRandom().nextFloat() < com.kittytalents.core.living.HabitatModifiers.CURIOUS.f()) {
                ItemStack bonus = curiousFind(habitat.assignedCatResourceTier);
                if (habitat.hasSmelter()) bonus = smelted(level, bonus);
                if (!bonus.isEmpty() && habitat.canInsertOutput(bonus)) habitat.insertOutput(bonus);
            }
            // 5.0: metal-tier cats sometimes condense Ore Essence (5%, +5% per Mole Cat rank), the Resource
            // Catalyst's ingredient. It used to have no source and no use.
            if (habitat.assignedCatResourceTier.isMetal()) {
                int mole = habitat.workerTalent(Talents.MOLE_CAT);
                if (level.getRandom().nextFloat() < 0.05F + 0.05F * mole && habitat.canInsertOutput(new ItemStack(com.kittytalents.registry.ModItems.ORE_ESSENCE.get()))) {
                    habitat.insertOutput(new ItemStack(com.kittytalents.registry.ModItems.ORE_ESSENCE.get()));
                }
            }
            habitat.totalCycles += habitat.cachedCycleMultiplier;
            habitat.totalResources += habitat.cachedProducedItem.getCount();

            if (habitat.totalCycles % 5 == 0) {
                // Hunger per 5 cycles: 1, x the trait's factor (Lazy 0, Greedy 1.5 as a chance of a second point).
                float h = habitat.mods.hunger();
                int base = (int) h + (level.getRandom().nextFloat() < h - (int) h ? 1 : 0);
                // 5.0: no hunger while the owner is offline (a server base keeps producing without starving its cats).
                UUID owner = habitat.workerOwner();
                if (owner != null && level.getServer() != null && level.getServer().getPlayerList().getPlayer(owner) == null) base = 0;
                if (habitat.workerTalent(Talents.HAPPY_EATER) >= 3) base = 0;
                if (habitat.cachedWorkerCat != null) {
                    if (base > 0) habitat.cachedWorkerCat.setHunger(Math.max(0, habitat.cachedWorkerCat.getHunger() - base));
                } else if (habitat.hasStoredCat()) {
                    habitat.housedHunger = Math.max(20, habitat.housedHunger - base);
                }
            }

            habitat.setChanged();
        }
    }

    /** Hunger of the cat housed inside (0..120). */
    public int getHousedHunger() { return housedHunger; }

    private void feedWorker(Level level) {
        ItemStack food = inventory.getStackInSlot(SLOT_FOOD_IN);
        if (food.isEmpty()) return;
        if (hasStoredCat()) {
            if (!CatFoodHelper.isEdibleByCat(food, null)) return;
            int gain = Math.max(1, CatFoodHelper.getFoodValues(food, null).hunger);
            if (!wantsMeal(housedHunger, gain)) return;
            inventory.extractItem(SLOT_FOOD_IN, 1, false);
            housedHunger = Math.min(MAX_HUNGER, housedHunger + gain);
            level.playSound(null, worldPosition, com.kittytalents.util.CatSounds.eat(), SoundSource.NEUTRAL, 0.5F, 1.0F);
            setChanged();
            return;
        }
        if (assignedCatUUID == null || !(level instanceof ServerLevel sl)) return;
        if (!(sl.getEntity(assignedCatUUID) instanceof TalentedCat cat) || !cat.isAlive() || cat.isIncapacitated()) return;
        if (!CatFoodHelper.isEdibleByCat(food, cat)) return;
        CatFoodHelper.CatFoodValue val = CatFoodHelper.getFoodValues(food, cat);
        if (!wantsMeal(cat.getHunger(), Math.max(1, val.hunger))) return;
        ItemStack eaten = inventory.extractItem(SLOT_FOOD_IN, 1, false);
        cat.applyFood(val.hunger, val.saturation, val.heal);
        cat.playSound(com.kittytalents.util.CatSounds.eat(), 0.7F, 1.0F);
        sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, eaten.getItem()),
                cat.getX(), cat.getY() + 0.3D, cat.getZ(), 4, 0.15D, 0.1D, 0.15D, 0.05D);
    }

    private static boolean wantsMeal(int hunger, int gain) {
        return hunger < HUNGRY || hunger + gain <= MAX_HUNGER;
    }

    /** Curious cats' bonus find: one of the tier below's product (a Diamond cat finds an Emerald). */
    private static ItemStack curiousFind(ProductionTier tier) {
        if (tier == null || tier.ordinal() <= 1) return ItemStack.EMPTY;
        return ProductionTier.values()[tier.ordinal() - 1].getProductionResult().copy();
    }

    private boolean canInsertOutput(ItemStack stack) {
        int needed = stack.getCount();
        for (int i = 4; i <= 7; i++) {
            ItemStack inSlot = inventory.getStackInSlot(i);
            if (inSlot.isEmpty()) {
                needed -= stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(inSlot, stack)) {
                needed -= (inSlot.getMaxStackSize() - inSlot.getCount());
            }
            if (needed <= 0) return true;
        }
        return false;
    }

    private void insertOutput(ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = 4; i <= 7; i++) {
            ItemStack inSlot = inventory.getStackInSlot(i);
            if (inSlot.isEmpty()) {
                inventory.setStackInSlot(i, remaining);
                return;
            } else if (ItemStack.isSameItemSameComponents(inSlot, remaining)) {
                int toAdd = Math.min(remaining.getCount(), inSlot.getMaxStackSize() - inSlot.getCount());
                inSlot.grow(toAdd);
                remaining.shrink(toAdd);
                if (remaining.isEmpty()) return;
            }
        }
    }

    public int getComparatorOutput() {
        int filled = 0;
        float ratio = 0.0F;
        for (int i = 4; i <= 7; i++) {
            ItemStack s = inventory.getStackInSlot(i);
            if (!s.isEmpty()) {
                filled++;
                ratio += (float) s.getCount() / (float) Math.max(1, s.getMaxStackSize());
            }
        }
        if (filled == 0) return 0;
        return Math.min(15, 1 + (int) Math.floor((ratio / 4.0F) * 14.0F));
    }

    public void dropContents() {
        if (level != null) {
            if (hasStoredCat()) {
                releaseHousedCat(worldPosition);
            }
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
                }
            }
        }
    }

    /** Each extra output by its chance (1 always, 0 never); fresh copies. */
    public static List<ItemStack> rollExtras(List<HabitatProductionRecipe.WeightedOutput> extras, net.minecraft.util.RandomSource random) {
        if (extras.isEmpty()) return List.of();
        List<ItemStack> out = new java.util.ArrayList<>(extras.size());
        for (HabitatProductionRecipe.WeightedOutput e : extras) {
            ItemStack stack = e.stack();
            if (!stack.isEmpty() && (e.chance() >= 1.0F || random.nextFloat() < e.chance())) out.add(stack.copy());
        }
        return out;
    }

    private static final int[] SLOTS_BOTTOM = { 4, 5, 6, 7 };
    private static final int[] SLOTS_SIDE = { 4, 5, 6, 7, SLOT_FOOD_IN, SLOT_CATALYST_IN };

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? SLOTS_BOTTOM : SLOTS_SIDE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == Direction.DOWN) return false;
        return (slot == SLOT_FOOD_IN && CatFoodHelper.isEdibleByCat(stack, null))
                || (slot == SLOT_CATALYST_IN && isCatalyst(level, stack));
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= 4 && slot <= 7;
    }

    @Override
    public @Nullable IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == Direction.DOWN) {
            return bottomHandler.get();
        } else if (side != null) {
            return topSideHandler.get();
        }
        return itemHandler.get();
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
        tag.putInt("Progress", progress);
        tag.putInt("SupplyLeft", supplyLeft);
        tag.putInt("TotalCycles", totalCycles);
        tag.putInt("TotalResources", totalResources);
        tag.putBoolean("IsPaused", isPaused);
        tag.putInt("Status", status.ordinal());
        tag.putInt("MaxProgress", maxProgress);
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putInt("HousedHunger", housedHunger);
        net.minecraft.nbt.ListTag lines = new net.minecraft.nbt.ListTag();
        for (String l : modLines) lines.add(net.minecraft.nbt.StringTag.valueOf(l));
        tag.put("TraitMods", lines);
        tag.putFloat("TraitSpeed", mods.speed());
        if (storedCat != null && !storedCat.isEmpty()) {
            tag.put("StoredCat", storedCat);
        }
        if (assignedCatUUID != null) {
            com.kittytalents.util.NbtCompat.putUUID(tag, "AssignedCatUUID", assignedCatUUID);
            tag.putString("AssignedCatName", assignedCatName);
            tag.putString("AssignedCatVariant", assignedCatVariant.getId());
            tag.putString("AssignedCatTier", assignedCatResourceTier.getId());
            tag.putInt("AssignedCatLevel", assignedCatLevel);
            tag.putBoolean("AssignedCatFemale", assignedCatFemale);
            tag.putString("AssignedCatRole", assignedCatRole);
            tag.putString("AssignedCatMutation", assignedCatMutation);
        }
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        readKitty(com.kittytalents.util.NbtCompat.read(input), input.lookup());
    }

    protected void readKitty(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (tag.contains("Inventory")) {
            CompoundTag invTag = tag.getCompoundOrEmpty("Inventory");
            if (invTag.getIntOr("Size", 0) < TOTAL_SLOTS) {
                invTag = invTag.copy();
                invTag.putInt("Size", TOTAL_SLOTS);
            }
            inventory.deserializeNBT(registries, invTag);
        }
        progress = tag.getIntOr("Progress", 0);
        supplyLeft = tag.getIntOr("SupplyLeft", 0);
        totalCycles = tag.getIntOr("TotalCycles", 0);
        totalResources = tag.getIntOr("TotalResources", 0);
        isPaused = tag.getBooleanOr("IsPaused", false);
        if (tag.contains("Status")) status = Status.values()[Math.max(0, Math.min(Status.values().length - 1, tag.getIntOr("Status", 0)))];
        if (tag.contains("MaxProgress")) maxProgress = Math.max(1, tag.getIntOr("MaxProgress", 0));
        housedHunger = tag.contains("HousedHunger") ? tag.getIntOr("HousedHunger", 0) : 100;
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getListOrEmpty("TraitMods")) lines.add(t.asString().orElse(""));
        modLines = java.util.List.copyOf(lines);
        clientSpeed = tag.contains("TraitSpeed") ? tag.getFloatOr("TraitSpeed", 0f) : 1.0F;
        if (tag.contains("Energy")) {
            // Set, not add: the client reloads this tag on every status update (5.0 fix; it used to keep growing).
            energyStorage.deserializeNBT(registries, net.minecraft.nbt.IntTag.valueOf(tag.getIntOr("Energy", 0)));
        }
        storedCat = tag.contains("StoredCat") ? tag.getCompoundOrEmpty("StoredCat") : new CompoundTag();
        assignedCatMutation = tag.contains("AssignedCatMutation") ? tag.getStringOr("AssignedCatMutation", "") : "NONE";
        if (com.kittytalents.util.NbtCompat.hasUUID(tag, "AssignedCatUUID")) {
            assignedCatUUID = com.kittytalents.util.NbtCompat.getUUID(tag, "AssignedCatUUID");
            assignedCatName = tag.getStringOr("AssignedCatName", "");
            assignedCatVariant = CatVariant.fromId(tag.getStringOr("AssignedCatVariant", ""));
            assignedCatResourceTier = tag.contains("AssignedCatTier") ?
                    ProductionTier.fromId(tag.getStringOr("AssignedCatTier", "")) : ProductionTier.STANDARD;
            assignedCatLevel = tag.getIntOr("AssignedCatLevel", 0);
            assignedCatFemale = tag.getBooleanOr("AssignedCatFemale", false);
            assignedCatRole = tag.getStringOr("AssignedCatRole", "");
        } else if (tag.contains("AssignedCatUUID")) {
            try {
                assignedCatUUID = UUID.fromString(tag.getStringOr("AssignedCatUUID", ""));
                assignedCatName = tag.getStringOr("AssignedCatName", "");
                assignedCatVariant = CatVariant.fromId(tag.getStringOr("AssignedCatVariant", ""));
                assignedCatResourceTier = tag.contains("AssignedCatTier") ?
                        ProductionTier.fromId(tag.getStringOr("AssignedCatTier", "")) : ProductionTier.STANDARD;
                assignedCatLevel = tag.getIntOr("AssignedCatLevel", 0);
                assignedCatFemale = tag.getBooleanOr("AssignedCatFemale", false);
                assignedCatRole = tag.getStringOr("AssignedCatRole", "");
            } catch (Exception ex) {
                assignedCatUUID = null;
            }
        } else {
            assignedCatUUID = null;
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
