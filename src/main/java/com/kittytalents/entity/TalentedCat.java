package com.kittytalents.entity;

import com.kittytalents.core.component.CatCombatState;
import com.kittytalents.core.component.CatEquipment;
import com.kittytalents.core.component.CatStatistics;
import com.kittytalents.core.component.CatTalentLevels;
import com.kittytalents.core.component.CatTrust;
import com.kittytalents.core.persist.CatSchema;

import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.entity.ai.*;
import com.kittytalents.inventory.CatPackMenu;
import com.kittytalents.inventory.CatTalentMenu;
import com.kittytalents.item.CatTreatItem;
import com.kittytalents.item.WarmMilkItem;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.talent.Talent;
import com.kittytalents.talent.Talents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketSyncCatEquipment;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class TalentedCat extends Cat implements PlayerRideableJumping {
    private static final EntityDataAccessor<Integer> DATA_LEVEL =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_POINTS =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HUNGER =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_INCAPACITATED =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_SKIN =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    // 4.0 Phase 6 "Living cats": personality, growth stage (age itself is not synced by vanilla) and bond points
    private static final EntityDataAccessor<String> DATA_TRAIT =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_GROWTH =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOND =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MOOD =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_DIRE_AWAKENED =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FEMALE =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_COSMETICS_VISIBLE =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_VARIANT =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_RESOURCE_TIER =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_MUTATION =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_TWINED =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_JOB =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_CLOCKED_IN =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_WORK_STATUS =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    /** Entity id of the player who carries this cat on their head, or -1. */
    private static final EntityDataAccessor<Integer> DATA_CARRIER =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STOCK_LIMIT =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LAST_SHOT_TICK =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    /** Active statuses for the HUDs: {TYPE: {End, Power}} (see FelineStatusEffects#syncToClient). */
    private static final EntityDataAccessor<net.minecraft.nbt.CompoundTag> DATA_STATUSES =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> DATA_XP =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENERGY =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    /** 5.0 Captain cat (kept last so the earlier synced ids don't shift). */
    private static final EntityDataAccessor<Boolean> DATA_CAPTAIN =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.BOOLEAN);
    /** 5.0 Nekomata spirit fire: wisps circling the cat (0-3). */
    private static final EntityDataAccessor<Integer> DATA_WISPS =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);
    /** 5.0 role promotion: the role this cat was promoted in ("" = none). */
    private static final EntityDataAccessor<String> DATA_PROMOTED =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);
    /** 6.1.3: seconds until this cat's kitten is born (0 = none on the way). */
    private static final EntityDataAccessor<Integer> DATA_KITTEN_SECONDS =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.INT);

    private boolean isDualStriking = false;

    @Nullable
    private UUID twinedPlayerUUID = null;
    private float twineXxa = 0.0F;
    private float twineZza = 0.0F;

    // ---- Components (Phase 2). The public accessors below are thin delegates kept for API compatibility. ----
    private final CatTalentLevels talents = new CatTalentLevels();
    private final CatEquipment equipment = new CatEquipment();
    private final CatStatistics stats = new CatStatistics();
    private final CatTrust trust = new CatTrust();
    private final CatCombatState combat = new CatCombatState();

    public CatTalentLevels talents() { return talents; }
    public CatEquipment equipment() { return equipment; }
    public CatStatistics stats() { return stats; }
    public CatTrust trust() { return trust; }
    public CatCombatState combat() { return combat; }

    /** Transient per-talent cooldowns ("talentId:key" -> game time ready). See TalentContext#ready. */
    private final java.util.Map<String, Long> talentCooldowns = new java.util.HashMap<>();
    public java.util.Map<String, Long> talentCooldowns() { return talentCooldowns; }

    public boolean isFrenzied() { return frenzyTimer > 0; }

    // ---- One-shot animations (Phase 5). Server broadcasts an entity event; clients time the pose locally. ----
    // IDs 110-113: vanilla claims 60 (death poof) and 63 (handled by ClientPacketListener as the Sniffer dig sound,
    // which threw "TalentedCat cannot be cast to Sniffer" on every groom).
    public static final byte ANIM_POUNCE = 110, ANIM_DODGE = 111, ANIM_CAST = 112, ANIM_GROOM = 113;
    private byte animType = 0;
    private int animStartTick = -10_000;
    public byte getAnimType() { return animType; }
    public int getAnimStartTick() { return animStartTick; }

    /** Server: play a one-shot animation on every client tracking this cat. */
    public void playAnimation(byte anim) {
        if (!this.level().isClientSide) this.level().broadcastEntityEvent(this, anim);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= ANIM_POUNCE && id <= ANIM_GROOM) {
            this.animType = id;
            this.animStartTick = this.tickCount;
            return;
        }
        super.handleEntityEvent(id);
    }

    /** XP towards the next level (Phase 4). Synced for the UI. */
    public net.minecraft.nbt.CompoundTag getSyncedStatuses() { return this.entityData.get(DATA_STATUSES); }
    public void setSyncedStatuses(net.minecraft.nbt.CompoundTag view) { this.entityData.set(DATA_STATUSES, view); }

    public int getCatXp() { return this.entityData.get(DATA_XP); }
    public void setCatXp(int xp) { this.entityData.set(DATA_XP, Math.max(0, xp)); }

    private final com.kittytalents.work.JobData jobData = new com.kittytalents.work.JobData();
    private final com.kittytalents.work.CatAmmoAndPackItemHandler itemHandler = new com.kittytalents.work.CatAmmoAndPackItemHandler(this);


    @Nullable
    private BlockPos homeBedPos = null;
    private String homeBedDimension = "";

    private int hungerTimer = 0;
    private int frenzyCooldown = 0;
    private int frenzyTimer = 0;
    private int quietUntilTick = 0;


    private int energy = 100;

    public com.kittytalents.combat.CatRole getCatRole() { return combat.getRole(); }
    public void setCatRole(com.kittytalents.combat.CatRole role) {
        combat.setRole(role);
        updateAttributes();
        if (getHealth() > getMaxHealth()) {
            setHealth(getMaxHealth());
        }
    }
    public com.kittytalents.combat.FelineElement getPrimaryElement() { return combat.getPrimaryElement(); }
    public void setPrimaryElement(com.kittytalents.combat.FelineElement element) { combat.setPrimaryElement(element); }
    public com.kittytalents.combat.FelineElement getSecondaryElement() { return combat.getSecondaryElement(); }
    public void setSecondaryElement(com.kittytalents.combat.FelineElement element) { combat.setSecondaryElement(element); }

    public String getAbilitySlot1() { return combat.getSlot1(); }
    public void setAbilitySlot1(String slot) { combat.setSlot1(slot); }
    public String getAbilitySlot2() { return combat.getSlot2(); }
    public void setAbilitySlot2(String slot) { combat.setSlot2(slot); }
    public String getAbilitySlot3() { return combat.getSlot3(); }
    public void setAbilitySlot3(String slot) { combat.setSlot3(slot); }
    public String getAbilityUltimate() { return combat.getUltimate(); }
    public void setAbilityUltimate(String slot) { combat.setUltimate(slot); }

    public int getEnergy() { return this.entityData != null ? this.entityData.get(DATA_ENERGY) : energy; }
    public int getMaxEnergy() { return com.kittytalents.combat.FelineEnergyEngine.getMaxEnergy(this); }
    public void setEnergy(int energy) {
        this.energy = Math.max(0, energy);
        if (this.entityData != null) {
            this.entityData.set(DATA_ENERGY, this.energy);
        }
    }

    public int getOutOfCombatTicks() { return combat.outOfCombatTicks; }
    public void setOutOfCombatTicks(int val) { combat.outOfCombatTicks = val; }
    public void incrementOutOfCombatTicks() { combat.outOfCombatTicks++; }
    public void resetOutOfCombatTicks() { combat.outOfCombatTicks = 0; }

    public long getNineLivesReadyAt() { return combat.getNineLivesReadyAt(); }

    public long getAbilityCooldown(String id) { return combat.getCooldown(id); }
    public void setAbilityCooldown(String id, long gameTime) { combat.setCooldown(id, gameTime); }

    /** Fed Spirit Catnip and not yet bred: the next offspring is guaranteed Nekomata. */
    private boolean spiritCatnipPrimed = false;
    public boolean isSpiritCatnipPrimed() { return spiritCatnipPrimed; }
    public void setSpiritCatnipPrimed(boolean primed) { this.spiritCatnipPrimed = primed; }

    /** Transient (not saved): last Twine right-click pounce, for its 1-second cooldown. */
    public long getLastTwinePounceTick() { return combat.lastTwinePounceTick; }
    public void setLastTwinePounceTick(long tick) { combat.lastTwinePounceTick = tick; }
    /** Game time of the next allowed Twine claw swing (not saved). */
    private long twineClawReadyAt;
    public long getTwineClawReadyAt() { return twineClawReadyAt; }
    public void setTwineClawReadyAt(long tick) { twineClawReadyAt = tick; }

    public ItemStack getCarriedToy() { return equipment.getCarriedToy(); }
    public void setCarriedToy(ItemStack toy) { equipment.setCarriedToy(toy); }

    public TalentedCat(EntityType<? extends Cat> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new TalentedCatMoveControl(this);
        this.lookControl = new TalentedCatLookControl(this);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.FENCE, 0.0F);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.DOOR_OPEN, 0.0F);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 16.0F);
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        AttributeSupplier.Builder builder = Cat.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
        com.kittytalents.compat.apotheosis.ApotheosisCompat.registerAttributes(builder);
        return builder;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEVEL, 1);
        builder.define(DATA_POINTS, 0);
        builder.define(DATA_HUNGER, 100);
        builder.define(DATA_MODE, CatMode.DOCILE.ordinal());
        builder.define(DATA_INCAPACITATED, false);
        builder.define(DATA_SKIN, "");
        builder.define(DATA_TRAIT, "none");
        builder.define(DATA_GROWTH, com.kittytalents.core.living.GrowthStage.ADULT.ordinal());
        builder.define(DATA_BOND, 0);
        builder.define(DATA_MOOD, 1);
        builder.define(DATA_DIRE_AWAKENED, false);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_COSMETICS_VISIBLE, true);
        builder.define(DATA_VARIANT, CatVariant.TABBY.getId());
        builder.define(DATA_RESOURCE_TIER, ProductionTier.STANDARD.getId());
        builder.define(DATA_MUTATION, CatBreedingManager.MutationType.NONE.name());
        builder.define(DATA_TWINED, false);
        builder.define(DATA_JOB, (byte) com.kittytalents.work.CatJob.NONE.ordinal());
        builder.define(DATA_CLOCKED_IN, true);
        builder.define(DATA_WORK_STATUS, "Idle");
        builder.define(DATA_STOCK_LIMIT, com.kittytalents.work.JobData.DEFAULT_STOCK);
        builder.define(DATA_CARRIER, -1);
        builder.define(DATA_LAST_SHOT_TICK, -100);
        builder.define(DATA_ENERGY, 100);
        builder.define(DATA_XP, 0);
        builder.define(DATA_STATUSES, new net.minecraft.nbt.CompoundTag());
        builder.define(DATA_CAPTAIN, false);
        builder.define(DATA_WISPS, 0);
        builder.define(DATA_PROMOTED, "");
        builder.define(DATA_KITTEN_SECONDS, 0);
    }

    @Override
    protected void registerGoals() {
        // All AI is assembled in one place, in documented priority bands (Phase 3).
        com.kittytalents.ai.CatBrain.install(this);
    }

    public int getCatLevel() {
        return this.entityData.get(DATA_LEVEL);
    }

    public void setCatLevel(int level) {
        int maxLvl = KittyTalentsConfig.COMMON.maxCatLevel.get();
        this.entityData.set(DATA_LEVEL, Math.max(1, Math.min(maxLvl, level)));
        updateAttributes();
    }

    public int getSkillPoints() {
        return this.entityData.get(DATA_POINTS);
    }

    public void setSkillPoints(int points) {
        this.entityData.set(DATA_POINTS, Math.max(0, points));
    }

    public int getHunger() {
        return this.entityData.get(DATA_HUNGER);
    }

    public void setHunger(int hunger) {
        int clamped = Math.max(0, Math.min(120, hunger));
        this.entityData.set(DATA_HUNGER, clamped);
        if (clamped > 30 && getWorkStatus().contains("Too Hungry")) {
            setWorkStatus("Idle");
        }
    }

    public void increaseHunger(int amount) {
        setHunger(getHunger() + amount);
        stats.addFoodConsumed(Math.max(1, amount / 10));
    }

    private float satiety = 0.0F;

    public float getSatiety() {
        return satiety;
    }

    /** Applies hunger, healing and saturation for one consumed food item (server-side). */
    public void applyFood(int hunger, float saturation, float heal) {
        increaseHunger(hunger);
        this.satiety = Math.min(40.0F, this.satiety + Math.max(0.0F, saturation));
        if (heal > 0.0F) this.heal(heal);
    }

    public CatMode getCatMode() {
        return CatMode.byId(this.entityData.get(DATA_MODE));
    }

    /** Where STAY / GUARD hold. Set when such a mode is chosen; saved with the cat. */
    @Nullable private BlockPos modeAnchor = null;
    /** 5.0 Base Pin guard post: a Guard cat holds this spot (a Cat Tree post keeps it perched there). */
    @Nullable private BlockPos guardPost = null;
    /** 5.2+ Base Pin area id when explicitly commanded to Guard Base (-1 = automatic). */
    private int guardedBaseId = -1;
    /** True while BasePatrol has this Captain rallying its patrol team. */
    public transient boolean patrolRally;
    /** Transient: upper block of the Cat Tree claimed for a Captain in Guard Base mode. */
    @Nullable private transient BlockPos priorityCatTree = null;
    /** Transient: maintained by CatPerchGoal so other goals know whether this cat is perched or claiming a tree. */
    public transient boolean perchedOnCatTree;
    @Nullable public transient BlockPos claimedCatTree;
    /** Mobs this cat gave up on; its claws, its gun and the target search share the list. */
    public final com.kittytalents.ai.SkipList<UUID> unreachableTargets = new com.kittytalents.ai.SkipList<>();

    /**
     * After the cat was carried or called somewhere: Stay and Guard hold the new place instead of walking back to the old
     * one. A guard post or guarded base stays only if the cat is still at it.
     */
    public void holdThisPlace() {
        if (!(this.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        BlockPos here = this.blockPosition();
        if (guardPost != null && guardPost.distSqr(here) > 32 * 32) guardPost = null;
        if (guardedBaseId >= 0) {
            String dim = sl.dimension().location().toString();
            var base = com.kittytalents.core.base.BaseAreas.get(sl.getServer()).byId(dim, guardedBaseId);
            if (base == null || !base.contains(dim, here)) guardedBaseId = -1;
        }
        if (guardPost == null && guardedBaseId < 0) {
            priorityCatTree = null;
            clearBaseInvestigatePos();
            if (getCatMode().usesAnchor()) modeAnchor = here;
        }
    }

    /** Transient: approximate position of an enemy detected inside the guarded base. */
    @Nullable private transient BlockPos baseInvestigatePos = null;
    private transient long baseInvestigateUntil = 0L;

    @Nullable public BlockPos getGuardPost() { return guardPost; }
    public void setGuardPost(@Nullable BlockPos pos) {
        this.guardPost = pos == null ? null : pos.immutable();
        if (pos != null) {
            this.guardedBaseId = -1;
            this.priorityCatTree = null;
            clearBaseInvestigatePos();
            setCatMode(CatMode.GUARD);
            setOrderedToSit(false);
            this.modeAnchor = this.guardPost;
        }
    }
    public int getGuardedBaseId() { return guardedBaseId; }
    public void setGuardedBaseId(int id) { this.guardedBaseId = id; }
    @Nullable public BlockPos getPriorityCatTree() { return priorityCatTree; }
    public void setPriorityCatTree(@Nullable BlockPos pos) { this.priorityCatTree = pos == null ? null : pos.immutable(); }
    @Nullable public BlockPos getBaseInvestigatePos() {
        if (baseInvestigatePos != null && this.level().getGameTime() > baseInvestigateUntil) {
            baseInvestigatePos = null;
            baseInvestigateUntil = 0L;
        }
        return baseInvestigatePos;
    }
    public void setBaseInvestigatePos(@Nullable BlockPos pos, long untilTick) {
        this.baseInvestigatePos = pos == null ? null : pos.immutable();
        this.baseInvestigateUntil = pos == null ? 0L : untilTick;
    }
    public void clearBaseInvestigatePos() {
        this.baseInvestigatePos = null;
        this.baseInvestigateUntil = 0L;
    }
    @Nullable public BlockPos getModeAnchor() { return modeAnchor; }
    public void setModeAnchor(@Nullable BlockPos pos) { this.modeAnchor = pos; }

    /** Transient: true while CatRetreatGoal is running (blocks targeting and combat goals). */
    private boolean retreating = false;
    public boolean isRetreating() { return retreating; }
    public void setRetreating(boolean value) { this.retreating = value; }

    public void setCatMode(CatMode mode) {
        CatMode previous = getCatMode();
        // Follower limit (5.0 game rule): past the cap, the cat meows and sits instead of joining the group.
        if (mode.followsOwner() && !previous.followsOwner() && this.tickCount > 0 && overFollowerLimit()) {
            this.setOrderedToSit(true);
            this.playSound(SoundEvents.CAT_AMBIENT, 1.0F, 0.8F);
            if (this.getOwner() instanceof Player owner) {
                owner.displayClientMessage(Component.translatable("message.kittytalents.follower_limit", this.getName(),
                        this.level().getGameRules().getInt(com.kittytalents.registry.ModGameRules.FOLLOWER_LIMIT)), true);
            }
            return;
        }
        this.entityData.set(DATA_MODE, mode.ordinal());
        if (mode != CatMode.GUARD) {
            this.guardedBaseId = -1;
            this.priorityCatTree = null;
            clearBaseInvestigatePos();
        }
        // Anchored modes hold where they were ordered; re-anchor when switching into one.
        if (mode.usesAnchor() && (previous != mode || modeAnchor == null)) {
            this.modeAnchor = this.blockPosition();
        }
        // A clocked-in cat is always in WORK mode, so leaving WORK clocks it out.
        if (mode != CatMode.WORK && !this.level().isClientSide && jobData.isClockedIn()) {
            setClockedIn(false);
        }
        if (mode == CatMode.DOCILE) {
            this.setOrderedToSit(true);
            this.setTarget(null);
            this.getNavigation().stop();
        } else {
            this.setOrderedToSit(false);
        }
        if (!this.level().isClientSide && (previous == CatMode.WORK) != (mode == CatMode.WORK)) updateAttributes(); // Express Delivery
    }

    public boolean isIncapacitated() {
        return this.entityData.get(DATA_INCAPACITATED);
    }

    private boolean ownerOnlineCache = true;
    private int ownerOnlineCheckedAt = -1000;

    /**
     * True if the owner is logged in (or the cat has no owner). Hunger only drains then, so cats on a server don't
     * starve while their owner is away (5.0). Checked once every 5 s.
     */
    public boolean ownerOnline() {
        if (this.level().isClientSide || getOwnerUUID() == null || this.getServer() == null) return true;
        if (this.tickCount - ownerOnlineCheckedAt >= 100 || this.tickCount < ownerOnlineCheckedAt) {
            ownerOnlineCheckedAt = this.tickCount;
            ownerOnlineCache = this.getServer().getPlayerList().getPlayer(getOwnerUUID()) != null;
        }
        return ownerOnlineCache;
    }

    /** Ticks this cat has been downed (for the kittyTalentsCatDeath bleed-out). */
    private int downedTicks;

    /** True if another follower would go past the owner's follower limit (game rule; 0 = no limit). */
    public boolean overFollowerLimit() {
        if (this.level().isClientSide || !(this.level() instanceof net.minecraft.server.level.ServerLevel sl) || getOwnerUUID() == null) return false;
        int limit = sl.getGameRules().getInt(com.kittytalents.registry.ModGameRules.FOLLOWER_LIMIT);
        if (limit <= 0) return false;
        java.util.UUID owner = getOwnerUUID();
        int following = 0;
        for (TalentedCat c : sl.getEntities(com.kittytalents.registry.ModEntities.TALENTED_CAT.get(),
                c -> c != this && owner.equals(c.getOwnerUUID()) && c.getCatMode().followsOwner() && !c.isOrderedToSit() && !c.isIncapacitated())) {
            if (++following >= limit) return true;
        }
        return false;
    }

    public void setIncapacitated(boolean value) {
        if (!value) downedTicks = 0;
        boolean was = isIncapacitated();
        this.entityData.set(DATA_INCAPACITATED, value);
        // Going down made it sit; a revived cat does what its mode says again.
        if (was && !value && !this.level().isClientSide && getCatMode() != CatMode.DOCILE) this.setOrderedToSit(false);
        if (value) {
            this.setOrderedToSit(true);
            this.setHealth(1.0F);
            this.setTarget(null);
        }
    }

    /** The skin id ("kittytalents:tiger"), or "" for the breed's default look. See {@link com.kittytalents.skin.CatSkins}. */
    public String getSkin() {
        return this.entityData.get(DATA_SKIN);
    }

    /** Stores the id as given (an id from a removed pack is kept and drawn as the default look until it comes back). */
    public void setSkin(String id) {
        this.entityData.set(DATA_SKIN, id == null ? "" : id);
    }

    // ------------------------------------------------------------------ 4.0 Phase 6: living cats

    /** Personality. NONE until rolled (natural spawn, taming, breeding, or the first load of a 3.0 cat). */
    public com.kittytalents.core.living.CatTrait getTrait() {
        return com.kittytalents.core.living.CatTrait.byId(this.entityData.get(DATA_TRAIT));
    }

    public void setTrait(com.kittytalents.core.living.CatTrait trait) {
        this.entityData.set(DATA_TRAIT, (trait == null ? com.kittytalents.core.living.CatTrait.NONE : trait).id);
        if (!this.level().isClientSide) updateAttributes();
    }

    /** Rolls a personality if the cat has none yet. */
    public void rollTraitIfNone() {
        if (getTrait() == com.kittytalents.core.living.CatTrait.NONE) setTrait(com.kittytalents.core.living.CatTrait.roll(this.random));
    }

    public com.kittytalents.core.living.GrowthStage getGrowthStage() {
        return com.kittytalents.core.living.GrowthStage.byOrdinal(this.entityData.get(DATA_GROWTH));
    }

    /** Body size from the growth stage (kittens are small); replaces vanilla's flat 0.5 for babies. */
    @Override
    public float getAgeScale() {
        return getGrowthStage().scale();
    }

    /** Render harness only: shows a stage on a client-only cat. */
    public void debugSetGrowth(com.kittytalents.core.living.GrowthStage stage) {
        this.entityData.set(DATA_GROWTH, stage.ordinal());
    }

    public int getBondPoints() {
        return this.entityData.get(DATA_BOND);
    }

    public void setBondPoints(int points) {
        int before = getBondLevel();
        this.entityData.set(DATA_BOND, Math.max(0, Math.min(com.kittytalents.core.living.CatBond.pointsFor(com.kittytalents.core.living.CatBond.MAX_LEVEL), points)));
        if (!this.level().isClientSide && getBondLevel() != before) {
            updateAttributes();
            if (getBondLevel() > before) {
                this.level().broadcastEntityEvent(this, (byte) 7);
                this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.3F);
                if (getOwner() instanceof net.minecraft.world.entity.player.Player p) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.kittytalents.bond_up",
                            getName(), getBondLevel()).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 5.0 Captain cat

    /** Bond level a cat needs to be promoted to Captain. */
    public static final int CAPTAIN_BOND = 10;

    public boolean isCaptain() { return this.entityData.get(DATA_CAPTAIN); }

    /**
     * 5.2: a Captain glows (the vanilla glowing outline) in its production tier's colour; it used to wear a crown.
     * Client side only, so the server's glowing state (the Glowing effect) is untouched; never while invisible.
     */
    @Override
    public boolean isCurrentlyGlowing() {
        if (this.level().isClientSide && isCaptain() && !isInvisible()) return true;
        return super.isCurrentlyGlowing();
    }

    /** The outline colour: a Captain's tier colour, otherwise the vanilla team colour (white without a team). */
    @Override
    public int getTeamColor() {
        if (isCaptain()) return getProductionTier().getColorValue();
        return super.getTeamColor();
    }

    public int getWisps() { return this.entityData.get(DATA_WISPS); }

    /** True if this cat was promoted in the role it has now (RolePromotions). */
    public boolean isPromoted() {
        return getCatRole() != com.kittytalents.combat.CatRole.NONE && getCatRole().name().equals(this.entityData.get(DATA_PROMOTED));
    }

    /** A cat at the maximum level has mastered its role and may be promoted in it. */
    public boolean canPromoteRole() {
        return getCatRole() != com.kittytalents.combat.CatRole.NONE && !isPromoted()
                && getCatLevel() >= com.kittytalents.config.KittyTalentsConfig.COMMON.maxCatLevel.get();
    }

    public boolean promoteRole() {
        if (!canPromoteRole()) return false;
        this.entityData.set(DATA_PROMOTED, getCatRole().name());
        return true;
    }

    public void setWisps(int n) { this.entityData.set(DATA_WISPS, Math.max(0, n)); }

    /**
     * Promotes this cat to its owner's one Captain (bond 10 needed); the previous Captain steps down.
     * @return false if the bond is too low or the cat has no owner.
     */
    public boolean promoteToCaptain() {
        if (this.level().isClientSide || getOwnerUUID() == null || getBondLevel() < CAPTAIN_BOND) return false;
        if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            var record = com.kittytalents.core.living.CaptainRecord.get(sl);
            java.util.UUID prev = record.captainOf(getOwnerUUID());
            record.set(getOwnerUUID(), getUUID());
            for (var l : sl.getServer().getAllLevels()) {
                if (prev != null && !prev.equals(getUUID()) && l.getEntity(prev) instanceof TalentedCat oldCaptain && oldCaptain != this) {
                    oldCaptain.setCaptainFlag(false);
                }
                for (TalentedCat other : l.getEntities(com.kittytalents.registry.ModEntities.TALENTED_CAT.get(),
                        c -> c != this && c.isCaptain() && getOwnerUUID().equals(c.getOwnerUUID()))) other.setCaptainFlag(false);
            }
        }
        setCaptainFlag(true);
        return true;
    }

    public void demoteCaptain() {
        if (!isCaptain()) return;
        setCaptainFlag(false);
        if (this.level() instanceof net.minecraft.server.level.ServerLevel sl && getOwnerUUID() != null
                && getUUID().equals(com.kittytalents.core.living.CaptainRecord.get(sl).captainOf(getOwnerUUID()))) {
            com.kittytalents.core.living.CaptainRecord.get(sl).set(getOwnerUUID(), null);
        }
    }

    private void setCaptainFlag(boolean captain) {
        this.entityData.set(DATA_CAPTAIN, captain);
        if (!captain) com.kittytalents.core.living.CaptainRally.set(this, false);
    }

    /** Server, every 2 s: a Captain that lost its post steps down; a Guard/Wander Captain spots monsters (32 blocks). */
    private void tickCaptain() {
        if (!isCaptain() || !(this.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        java.util.UUID record = getOwnerUUID() == null ? null : com.kittytalents.core.living.CaptainRecord.get(sl).captainOf(getOwnerUUID());
        if (!getUUID().equals(record)) {
            setCaptainFlag(false);
            return;
        }
        CatMode mode = getCatMode();
        if ((mode == CatMode.GUARD || mode == CatMode.WANDER) && !isIncapacitated()) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(32.0D),
                    e -> e instanceof net.minecraft.world.entity.monster.Enemy && e.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false));
            }
        }
    }

    private final com.kittytalents.core.living.CatCare care = new com.kittytalents.core.living.CatCare(this);

    public com.kittytalents.core.living.CatCare care() { return care; }

    /** Synced, so the screens can show it. */
    public com.kittytalents.core.living.CatCare.Mood getMood() { return com.kittytalents.core.living.CatCare.Mood.of(this.entityData.get(DATA_MOOD)); }

    public void setMood(com.kittytalents.core.living.CatCare.Mood mood) { this.entityData.set(DATA_MOOD, mood.ordinal()); }

    public int getBondLevel() {
        return com.kittytalents.core.living.CatBond.levelFor(getBondPoints());
    }

    public boolean hasBondPerk(com.kittytalents.core.living.CatBond.Perk perk) {
        return com.kittytalents.core.living.CatBond.has(getBondPoints(), perk);
    }

    private final Map<String, Long> bondGainReadyAt = new HashMap<>();

    /**
     * Adds bond points from one kind of moment ("pet", "feed", "play", "kill", "time"); each kind has its own cooldown
     * so spamming one action does not farm bond. @return true if points were added.
     */
    public boolean gainBond(String kind, int points) {
        if (this.level().isClientSide || points <= 0 || getOwnerUUID() == null) return false;
        if (kind.equals("pet") || kind.equals("feed") || kind.equals("play")) care.cared();
        long now = this.level().getGameTime();
        if (now < bondGainReadyAt.getOrDefault(kind, 0L)) return false;
        bondGainReadyAt.put(kind, now + com.kittytalents.core.living.CatBond.GAIN_COOLDOWN.i());
        setBondPoints(getBondPoints() + points);
        return true;
    }

    /** Hunger drains faster for Playful and Greedy cats: fewer ticks between hunger points. */
    public int traitHungerRate(int ticks) {
        com.kittytalents.core.living.CatTrait trait = getTrait();
        double mult = trait == com.kittytalents.core.living.CatTrait.PLAYFUL ? com.kittytalents.core.living.CatTrait.PLAYFUL_HUNGER.get() : trait == com.kittytalents.core.living.CatTrait.GREEDY ? com.kittytalents.core.living.CatTrait.GREEDY_HUNGER.get() : 1.0;
        return mult == 1.0 ? ticks : (int) Math.max(1, Math.round(ticks / mult));
    }

    /** Food value after the Greedy bonus. */
    public int foodValue(int base) {
        return getTrait() == com.kittytalents.core.living.CatTrait.GREEDY ? (int) Math.round(base * com.kittytalents.core.living.CatTrait.GREEDY_FOOD.get()) : base;
    }

    /** Food or a treat helps a kitten grow: skips a share of the growing time that is left. @return true if it grew. */
    public boolean feedGrowth(boolean treat) {
        if (this.level().isClientSide || getAge() >= 0) return false;
        double share = treat ? com.kittytalents.core.living.GrowthStage.TREAT_SPEEDUP.get() : com.kittytalents.core.living.GrowthStage.FOOD_SPEEDUP.get();
        int skip = (int) Math.ceil(-getAge() * share);
        if (skip <= 0) return false;
        setAge(Math.min(0, getAge() + skip));
        tickLiving(true);
        this.level().broadcastEntityEvent(this, (byte) 7);
        return true;
    }

    /** Server, every tick (also while resting): growth stage sync, time-together bond, Lazy rest healing. */
    /** Seconds spent near the owner since the last time-together bond point (not saved). */
    private int bondSecondsTogether;

    private void tickLiving(boolean force) {
        if (!force && (this.tickCount + this.getId()) % 20 != 0) return;
        int stage = com.kittytalents.core.living.GrowthStage.ofAge(getAge()).ordinal();
        if (this.entityData.get(DATA_GROWTH) != stage) {
            this.entityData.set(DATA_GROWTH, stage);
            this.refreshDimensions();
            updateAttributes();
        }
        if (force) return;
        care.tick(getOwner() instanceof net.minecraft.world.entity.player.Player p ? p : null);
        // Time together is counted in seconds near the owner (not on one exact tick, which a pause in ticking could miss).
        if (getOwner() instanceof net.minecraft.world.entity.player.Player owner
                && owner.level() == this.level() && this.distanceToSqr(owner) <= com.kittytalents.core.living.CatBond.TIME_RANGE.get() * com.kittytalents.core.living.CatBond.TIME_RANGE.get()) {
            if (!care.isNeglected() && ++bondSecondsTogether >= 60) {
                bondSecondsTogether = 0;
                setBondPoints(getBondPoints() + com.kittytalents.core.living.CatBond.TIME_POINTS.i());
            }
        }
        if (getTrait() == com.kittytalents.core.living.CatTrait.LAZY && (isOrderedToSit() || isSleeping()) && getHealth() < getMaxHealth()
                && ((this.tickCount + this.getId()) / 20) % Math.max(1, com.kittytalents.core.living.CatTrait.LAZY_REST_HEAL_TICKS.i() / 20) == 0) {
            this.heal(1.0F);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH.equals(key)) this.refreshDimensions();
        // The synced shot tick is the server's tick count, which differs from this client's; note when it changed.
        // (tickCount 0 is the spawn packet's initial data, not a shot.)
        if (DATA_LAST_SHOT_TICK.equals(key) && this.level().isClientSide && this.tickCount > 0) clientShotTick = this.tickCount;
    }

    private int clientShotTick = -100;

    /** Ticks since this cat last fired a gun, on either side (the gun's recoil kick uses it). */
    public int ticksSinceShot() {
        return this.level().isClientSide ? this.tickCount - clientShotTick : this.tickCount - getLastShotTick();
    }

    /** Damage multiplier from bond: Soulmates near the owner. */
    public float bondDamageMultiplier() {
        float mood = getMood().damage(); // a cat that is looked after fights better
        if (!hasBondPerk(com.kittytalents.core.living.CatBond.Perk.SOULMATES)) return mood;
        LivingEntity owner = getOwner();
        double r = com.kittytalents.core.living.CatBond.SOULMATE_RANGE.get();
        return mood * (owner != null && owner.level() == this.level() && this.distanceToSqr(owner) <= r * r ? com.kittytalents.core.living.CatBond.SOULMATE_DAMAGE.f() : 1.0F);
    }

    public CatVariant getCatVariant() {
        return CatVariant.fromId(this.entityData.get(DATA_VARIANT));
    }

    public void setCatVariant(CatVariant variant) {
        this.entityData.set(DATA_VARIANT, variant != null ? variant.getId() : CatVariant.TABBY.getId());
    }

    public ProductionTier getProductionTier() {
        return ProductionTier.fromId(this.entityData.get(DATA_RESOURCE_TIER));
    }

    public void setProductionTier(ProductionTier tier) {
        this.entityData.set(DATA_RESOURCE_TIER, tier != null ? tier.getId() : ProductionTier.STANDARD.getId());
        if (!this.level().isClientSide) updateAttributes(); // tier scales combat stats
    }

    public CatBreedingManager.MutationType getMutation() {
        return CatBreedingManager.MutationType.fromString(this.entityData.get(DATA_MUTATION));
    }

    public void setMutation(CatBreedingManager.MutationType mutation) {
        String name = mutation != null ? mutation.name() : CatBreedingManager.MutationType.NONE.name();
        this.entityData.set(DATA_MUTATION, name);
    }

    public void setNekomata(boolean nekomata) {
        if (nekomata) {
            setMutation(CatBreedingManager.MutationType.NEKOMATA);
            setDireAwakened(true);
        } else if (getMutation() == CatBreedingManager.MutationType.NEKOMATA) {
            setMutation(CatBreedingManager.MutationType.NONE);
            setDireAwakened(false);
        }
    }

    public boolean isNekomata() {
        return getMutation() == CatBreedingManager.MutationType.NEKOMATA || isDireAwakened();
    }

    public boolean tryPlaceTorchManual() {
        if (this.isIncapacitated()) return false;
        ItemStack torchStack = ItemStack.EMPTY;
        int packSlot = -1;
        boolean inToolSlot = false;
        if (!getEquippedTool().isEmpty() && (getEquippedTool().is(net.minecraft.world.item.Items.TORCH) || getEquippedTool().is(net.minecraft.world.item.Items.SOUL_TORCH))) {
            torchStack = getEquippedTool();
            inToolSlot = true;
        } else {
            for (int i = 0; i < equipment.pack().getContainerSize(); i++) {
                ItemStack st = equipment.pack().getItem(i);
                if (!st.isEmpty() && (st.is(net.minecraft.world.item.Items.TORCH) || st.is(net.minecraft.world.item.Items.SOUL_TORCH))) {
                    torchStack = st;
                    packSlot = i;
                    break;
                }
            }
        }
        if (torchStack.isEmpty()) return false;

        BlockPos pos = this.blockPosition();
        BlockPos targetPos = null;
        if (this.level().isEmptyBlock(pos) && net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState().canSurvive(this.level(), pos)) {
            targetPos = pos;
        } else {
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos offset = pos.relative(dir);
                if (this.level().isEmptyBlock(offset) && net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState().canSurvive(this.level(), offset)) {
                    targetPos = offset;
                    break;
                }
            }
        }

        if (targetPos != null) {
            net.minecraft.world.level.block.state.BlockState torchState = torchStack.is(net.minecraft.world.item.Items.SOUL_TORCH)
                    ? net.minecraft.world.level.block.Blocks.SOUL_TORCH.defaultBlockState()
                    : net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState();
            this.level().setBlock(targetPos, torchState, 3);
            this.level().playSound(null, targetPos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FLAME, targetPos.getX() + 0.5D, targetPos.getY() + 0.6D, targetPos.getZ() + 0.5D, 5, 0.1D, 0.1D, 0.1D, 0.02D);
            }
            if (com.kittytalents.talent.effect.TalentEngine.isMastered(this, Talents.TORCH_KITTY)) {
                // Torch Kitty mastery "Everburning": torches are free.
            } else if (inToolSlot) {
                getEquippedTool().shrink(1);
                if (getEquippedTool().isEmpty()) setEquippedTool(ItemStack.EMPTY);
            } else if (packSlot >= 0) {
                equipment.pack().removeItem(packSlot, 1);
            }
            return true;
        }
        return false;
    }

    public boolean tryUseEquippedTool() {
        if (this.isIncapacitated() || getEquippedTool().isEmpty()) return false;
        BlockPos frontPos = this.blockPosition().relative(this.getDirection());
        net.minecraft.world.level.block.state.BlockState state = this.level().getBlockState(frontPos);
        if (!state.isAir()) {
            if (getEquippedTool().getItem() instanceof net.minecraft.world.item.DiggerItem digger) {
                if (digger.isCorrectToolForDrops(getEquippedTool(), state)) {
                    this.level().destroyBlock(frontPos, true, this);
                    if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) getEquippedTool().hurtAndBreak(1, sl, this, item -> {
                        this.playSound(SoundEvents.ITEM_BREAK, 1.0F, 1.0F);
                        this.setEquippedTool(ItemStack.EMPTY);
                    });
                    this.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.2F);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        Component base = super.getDisplayName();
        ProductionTier tier = getProductionTier();
        return base.copy().withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(tier.getColorValue()));
    }

    @Override
    public Component getCustomName() {
        Component base = super.getCustomName();
        if (base != null) {
            ProductionTier tier = getProductionTier();
            return base.copy().withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(tier.getColorValue()));
        }
        return null;
    }

    public UUID getTwinedPlayerUUID() {
        return twinedPlayerUUID;
    }

    public boolean isTwined() {
        return this.entityData.get(DATA_TWINED) || twinedPlayerUUID != null;
    }

    public boolean isTwinedWith(Player player) {
        return twinedPlayerUUID != null && twinedPlayerUUID.equals(player.getUUID());
    }

    public void setTwinedPlayer(@Nullable Player player) {
        this.twinedPlayerUUID = player != null ? player.getUUID() : null;
        this.entityData.set(DATA_TWINED, player != null);
        if (player != null) {
            this.setOrderedToSit(false);
            this.setInSittingPose(false);
            this.getNavigation().stop();
            this.setTarget(null);
            TwineManager.register(player.getUUID(), this.getUUID());
        } else {
            this.twineXxa = 0.0F;
            this.twineZza = 0.0F;
        }
        if (!this.level().isClientSide) updateControlFlags(); // apply now, not on the next 5-tick refresh
    }

    /**
     * While twined the player is the only driver: AI goals lose MOVE / LOOK / JUMP and target goals lose TARGET,
     * so running goals are stopped and new ones cannot start. (customServerAiStep runs AFTER the goal selectors,
     * so returning early there never stopped goals from pathing, turning or attacking on their own.)
     */
    @Override
    protected void updateControlFlags() {
        if (isTwined()) {
            this.goalSelector.setControlFlag(net.minecraft.world.entity.ai.goal.Goal.Flag.MOVE, false);
            this.goalSelector.setControlFlag(net.minecraft.world.entity.ai.goal.Goal.Flag.JUMP, false);
            this.goalSelector.setControlFlag(net.minecraft.world.entity.ai.goal.Goal.Flag.LOOK, false);
            this.targetSelector.setControlFlag(net.minecraft.world.entity.ai.goal.Goal.Flag.TARGET, false);
            return;
        }
        // Vanilla 1.20.1 never touches TARGET here, so we must re-enable it ourselves after a Twine session.
        this.targetSelector.setControlFlag(net.minecraft.world.entity.ai.goal.Goal.Flag.TARGET, true);
        super.updateControlFlags();
    }

    /** Clears local twine state only (session registry is handled by TwineManager). */
    public void clearTwineState() {
        this.twinedPlayerUUID = null;
        this.entityData.set(DATA_TWINED, false);
        this.twineXxa = 0.0F;
        this.twineZza = 0.0F;
        this.twineJump = false;
        this.twineFlying = false;
        if (!this.level().isClientSide) updateControlFlags(); // hand control back to the AI immediately
    }

    public void setTwineInput(float xxa, float zza) {
        this.twineXxa = xxa;
        this.twineZza = zza;
    }

    /** Jump/Space held while Twined (Sky Feline climb). Set by PacketTwineInput and by the client's own prediction. */
    private boolean twineJump;
    public void setTwineJump(boolean held) { this.twineJump = held; }

    /** Creative flight while Twined. Set on both sides (PacketTwineAction FLY and the client's own prediction), never saved. */
    private boolean twineFlying;
    public boolean isTwineFlying() { return this.twineFlying && isTwined(); }

    public void setTwineFlying(boolean flying) {
        if (flying && !this.twineFlying && this.onGround()) { // off the ground, or it would land at once
            Vec3 m = this.getDeltaMovement();
            this.setDeltaMovement(m.x, 0.42D, m.z);
            this.hasImpulse = true;
        }
        this.twineFlying = flying;
    }

    @Override
    protected boolean isAffectedByFluids() {
        return !isTwineFlying() && super.isAffectedByFluids();
    }

    /** A Twined cat can range this far (horizontally) from the player's sleeping body: chunks and tracking follow the body. */
    public static final double TWINE_LEASH = 64.0D;

    @Nullable
    private Vec3 twineBodyPos() {
        if (this.level().isClientSide) {
            return com.kittytalents.util.DistExecutor.unsafeCallWhenOn(net.neoforged.api.distmarker.Dist.CLIENT,
                    () -> () -> com.kittytalents.client.twine.ClientTwineState.bodyPosition());
        }
        Player body = twinedPlayerUUID == null ? null : this.level().getPlayerByUUID(twinedPlayerUUID);
        return body != null ? body.position() : null;
    }

    /** Stops a Twined cat at the leash instead of letting it leave the loaded area (which ended the session). */
    private void applyTwineLeash() {
        Vec3 body = twineBodyPos();
        if (body == null) return;
        double dx = this.getX() - body.x, dz = this.getZ() - body.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist <= TWINE_LEASH || dist < 1.0E-4D) return;
        double nx = dx / dist, nz = dz / dist;
        Vec3 m = this.getDeltaMovement();
        double outward = m.x * nx + m.z * nz;
        double pull = Math.min(0.2D, (dist - TWINE_LEASH) * 0.05D);
        double cancel = Math.max(0.0D, outward) + pull;
        this.setDeltaMovement(m.x - nx * cancel, m.y, m.z - nz * cancel);
        Player p = !this.level().isClientSide && this.tickCount % 40 == 0 && twinedPlayerUUID != null
                ? this.level().getPlayerByUUID(twinedPlayerUUID) : null;
        if (p != null) {
            p.displayClientMessage(Component.translatable("message.kittytalents.twine_leash").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    @Override
    protected float getFlyingSpeed() {
        if (isTwineFlying()) return SkyFlight.creativeAcceleration(this);
        // Twined Sky Feline: real air control (vanilla mobs get almost none in the air).
        if (isTwined() && !this.onGround() && getTalentLevel(Talents.SKY_FELINE) > 0) return SkyFlight.airAcceleration(this);
        return super.getFlyingSpeed();
    }

    public float getTwineXxa() {
        return this.twineXxa;
    }

    public float getTwineZza() {
        return this.twineZza;
    }

    public static class TalentedCatMoveControl extends net.minecraft.world.entity.ai.control.MoveControl {
        private final TalentedCat cat;

        public TalentedCatMoveControl(TalentedCat cat) {
            super(cat);
            this.cat = cat;
        }

        @Override
        public void tick() {
            if (this.cat.isTwined()) {
                float speed = (float) this.cat.getAttributeValue(Attributes.MOVEMENT_SPEED);
                if (this.cat.isSprinting()) speed *= 1.35F;
                this.cat.setSpeed(speed);
                this.cat.setZza(this.cat.twineZza);
                this.cat.setXxa(this.cat.twineXxa);
                return;
            }
            super.tick();
        }
    }

    public static class TalentedCatLookControl extends net.minecraft.world.entity.ai.control.LookControl {
        private final TalentedCat cat;

        public TalentedCatLookControl(TalentedCat cat) {
            super(cat);
            this.cat = cat;
        }

        @Override
        public void tick() {
            if (this.cat.isTwined()) {
                return;
            }
            super.tick();
        }
    }

    @Override
    public void customServerAiStep() {
        if (isTwined()) {
            // Player drives the cat: skip goals/navigation so AI cannot zero or fight the input.
            if (this.twineFlying) {
                Player pilot = twinedPlayerUUID == null ? null : this.level().getPlayerByUUID(twinedPlayerUUID);
                if (pilot == null || !pilot.isCreative()) this.twineFlying = false; // left creative mode in the air
            }
            this.getNavigation().stop();
            this.setOrderedToSit(false);
            this.setInSittingPose(false);
            this.xxa = this.twineXxa;
            this.zza = this.twineZza;
            this.yya = 0.0F;
            float speed = (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
            if (this.isSprinting()) speed *= 1.35F;
            this.setSpeed(speed);
            return;
        }
        super.customServerAiStep();

        if (this.onGround() && !this.isOrderedToSit() && !this.isIncapacitated()) {
            if (this.horizontalCollision) {
                this.getJumpControl().jump();
            } else if (this.getDeltaMovement().horizontalDistanceSqr() > 0.03D) {
                BlockPos ahead = this.blockPosition().relative(this.getDirection());
                if (this.level().isEmptyBlock(ahead) && this.level().isEmptyBlock(ahead.below())) {
                    Vec3 dir = this.getLookAngle();
                    this.setDeltaMovement(this.getDeltaMovement().x + dir.x * 0.22D, 0.42D, this.getDeltaMovement().z + dir.z * 0.22D);
                    this.hasImpulse = true;
                }
            }
        }
    }

    /** On its way to another dimension. Its rider arrives first, and must not bring this cat along a second time. */
    private boolean changingDimension;
    public boolean isChangingDimension() { return this.changingDimension; }

    @Nullable
    @Override
    public Entity changeDimension(net.minecraft.world.level.portal.DimensionTransition transition) {
        this.changingDimension = true;
        try {
            return super.changeDimension(transition);
        } finally {
            this.changingDimension = false;
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide && isTwined()) {
            TwineManager.endForCat(this, "Your cat is gone - untwined.");
        }
        // A dead cat has nothing left to summon or rebuild.
        if (reason == Entity.RemovalReason.KILLED && this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            com.kittytalents.core.CatDirectory dir = com.kittytalents.core.CatDirectory.get(sl);
            if (!dir.isStale(this)) dir.forget(this.getUUID());
        }
        super.remove(reason);
    }

    /** Rebuild generation (6.1): see {@link com.kittytalents.core.CatDirectory.Entry#generation}. */
    private long generation;

    public long getGeneration() { return generation; }

    public void setGeneration(long generation) { this.generation = generation; }

    /**
     * Every server-side serialisation of a tamed cat (chunk save or unload, dimension change, Cat Carrier, Habitat)
     * refreshes its Cat Directory snapshot, so the snapshot always equals the copy that was just written.
     */
    @Override
    public CompoundTag saveWithoutId(CompoundTag tag) {
        CompoundTag saved = super.saveWithoutId(tag);
        if (this.level() instanceof net.minecraft.server.level.ServerLevel sl && this.getOwnerUUID() != null
                && this.getRemovalReason() != Entity.RemovalReason.KILLED && !this.dead) {
            com.kittytalents.core.CatDirectory.get(sl).recordSave(this, saved);
        }
        return saved;
    }

    public void doJump() {
        this.jumpFromGround();
    }

    public boolean isDireAwakened() {
        return this.entityData.get(DATA_DIRE_AWAKENED);
    }

    public void setDireAwakened(boolean val) {
        this.entityData.set(DATA_DIRE_AWAKENED, val);
    }

    /** Standard talents (Talent#isStandard) are free at this rank on every cat. */
    public static final int STANDARD_TALENT_BASELINE = 5;

    public int getTalentLevel(Talent talent) {
        if (talent == null) return 0;
        // Clamped to the (tunable) max rank, so lowering max_rank in a datapack caps existing cats too.
        if (talent.isStandard()) {
            return Math.min(talent.getMaxLevel(), Math.max(1, talents.getOrDefault(talent.getId(), STANDARD_TALENT_BASELINE)));
        }
        return Math.min(talent.getMaxLevel(), talents.getOrDefault(talent.getId(), 0));
    }

    public void setAllTalentLevels(Map<String, Integer> levels) {
        talents.replaceAll(levels);
    }

    public Map<String, Integer> getAllTalentLevels() {
        return talents.view();
    }

    public void syncTalents(ServerPlayer player) {
        if (!this.level().isClientSide && player != null) {
            com.kittytalents.network.PacketSyncTalents packet =
                    new com.kittytalents.network.PacketSyncTalents(this.getId(), this.getSkillPoints(), talents.view());
            PacketHandler.sendToPlayer(packet, player);
        }
    }

    /** After /reload changed tuning: max ranks and attribute numbers may differ, so re-derive and re-sync. */
    public void refreshAfterTuning() {
        updateAttributes();
        syncTalents();
    }

    public void syncTalents() {
        if (!this.level().isClientSide) {
            com.kittytalents.network.PacketSyncTalents packet =
                    new com.kittytalents.network.PacketSyncTalents(this.getId(), this.getSkillPoints(), talents.view());
            PacketHandler.sendToTracking(this, packet
            );
        }
    }

    public void setTalentLevel(Talent talent, int level) {
        talents.set(talent.getId(), Math.min(talent.getMaxLevel(), level));
        updateAttributes();
        this.refreshDimensions();
        syncTalents();
    }

    /** Skill-point cost of training {@code talent} up to {@code rank}. The single source for training and respec. */
    public static int costOfRank(Talent talent, int rank) {
        int base;
        if (talent.requiresDireTreat()) base = rank * 3;
        else if (talent.getDefaultMaxLevel() <= 5) base = rank <= 2 ? 1 : 2;
        else if (rank <= 2) base = 1;
        else if (rank <= 5) base = 2;
        else base = 3;
        double scale = talent.getCostScale();
        return scale == 1.0 ? base : (int) Math.max(0, Math.round(base * scale));
    }

    /** Points needed to take {@code talent} from its free baseline (standard talents start at rank 5) to max. */
    public static int costToMax(Talent talent) {
        int total = 0;
        for (int r = (talent.isStandard() ? STANDARD_TALENT_BASELINE : 0) + 1; r <= talent.getMaxLevel(); r++) {
            total += costOfRank(talent, r);
        }
        return total;
    }

    /** Starting skill points for a newly tamed cat: enough to max any one non-Dire talent (currently 17). */
    public static int startingSkillPoints() {
        int max = 0;
        for (Talent t : Talents.getAll()) {
            if (!t.requiresDireTreat()) max = Math.max(max, costToMax(t));
        }
        return max;
    }

    /** Whether this cat already received its starting skill points (saved). */
    private boolean startingPointsGranted = false;

    private void grantStartingPoints() {
        if (startingPointsGranted || this.level().isClientSide || !this.isTame()) return;
        startingPointsGranted = true;
        setSkillPoints(getSkillPoints() + startingSkillPoints());
    }

    @Override
    public void tame(Player player) {
        super.tame(player);
        grantStartingPoints();
    }

    public int getCostForNextRank(Talent talent) {
        int currentLvl = getTalentLevel(talent);
        if (currentLvl >= talent.getMaxLevel()) return 0;
        return costOfRank(talent, currentLvl + 1);
    }

    public boolean canTrainTalent(Talent talent) {
        int currentLvl = getTalentLevel(talent);
        if (currentLvl >= talent.getMaxLevel()) return false;
        if (talent.requiresDireTreat() && !isDireAwakened()) return false;
        int cost = getCostForNextRank(talent);
        return getSkillPoints() >= cost;
    }

    public boolean trainTalent(Talent talent) {
        if (!canTrainTalent(talent)) return false;
        int cost = getCostForNextRank(talent);
        setSkillPoints(getSkillPoints() - cost);
        setTalentLevel(talent, getTalentLevel(talent) + 1);
        this.playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.4F);
        return true;
    }

    public int respecAllTalents() {
        int refundedPoints = 0;
        for (Talent talent : Talents.getAll()) {
            int lvl = Math.max(getTalentLevel(talent), talents.getOrDefault(talent.getId(), 0)); // ranks above a lowered max refund too
            // Standard talents are free up to the baseline; refunding those ranks minted free skill points every respec.
            int freeRanks = talent.isStandard() ? STANDARD_TALENT_BASELINE : 0;
            for (int r = freeRanks + 1; r <= lvl; r++) {
                refundedPoints += costOfRank(talent, r);
            }
        }
        talents.clear();
        setSkillPoints(getSkillPoints() + refundedPoints);
        updateAttributes();
        this.refreshDimensions();
        this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.0F);
        syncTalents();
        return refundedPoints;
    }

    public int respecTalents() {
        return respecAllTalents();
    }

    // Equipment, Tools & Accessories
    public ItemStack getEquippedWeapon() { return equipment.get(CatEquipment.Slot.WEAPON); }
    public void setEquippedWeapon(ItemStack stack) {
        equipment.set(CatEquipment.Slot.WEAPON, stack);
        updateAttributes();
        syncEquipment();
        ItemStack weapon = getEquippedWeapon();
        if (!this.level().isClientSide && com.kittytalents.compat.tacz.TacZCompat.isGun(weapon)) {
            com.kittytalents.compat.tacz.TacZCompat.onGunEquipped(this, weapon);
        }
    }
    public void setEquippedWeaponClient(ItemStack stack) { equipment.set(CatEquipment.Slot.WEAPON, stack); updateAttributes(); }

    public ItemStack getEquippedTool() { return equipment.get(CatEquipment.Slot.TOOL); }
    public void setEquippedTool(ItemStack stack) { equipment.set(CatEquipment.Slot.TOOL, stack); syncEquipment(); }
    public void setEquippedToolClient(ItemStack stack) { equipment.set(CatEquipment.Slot.TOOL, stack); }

    /** @param slot 1 = helmet, 2 = chest, 3 = legs, 4 = boots */
    public ItemStack getArmorSlotItem(int slot) { return equipment.get(CatEquipment.Slot.armor(slot)); }
    public void setArmorSlotItem(int slot, ItemStack stack) {
        equipment.set(CatEquipment.Slot.armor(slot), stack);
        updateAttributes();
        syncEquipment();
    }
    public void setArmorSlotItemClient(int slot, ItemStack stack) {
        equipment.set(CatEquipment.Slot.armor(slot), stack);
        updateAttributes();
    }

    /** Holds a gun and has a round for it. A cat that is out of ammo and can't stow the gun fights like any other. */
    public boolean canShoot() {
        if (!hasEquippedGun()) return false;
        ItemStack gun = getEquippedWeapon();
        return com.kittytalents.compat.tacz.TacZCompat.getAmmoCount(gun) > 0 || com.kittytalents.compat.tacz.TacZCompat.hasAmmoInPack(this, gun);
    }

    public boolean hasEquippedGun() {
        return com.kittytalents.compat.tacz.TacZCompat.isGun(getEquippedWeapon())
                && com.kittytalents.config.KittyTalentsConfig.COMMON.catGunsEnabled.get(); // turned off: it fights with its claws
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> getEquippedWeapon();
            case OFFHAND -> getEquippedTool();
            case HEAD -> getArmorSlotItem(1);
            case CHEST -> getArmorSlotItem(2);
            case LEGS -> getArmorSlotItem(3);
            case FEET -> getArmorSlotItem(4);
            case BODY -> super.getItemBySlot(slot);
        };
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        switch (slot) {
            case MAINHAND -> setEquippedWeapon(stack);
            case OFFHAND -> setEquippedTool(stack);
            case HEAD -> setArmorSlotItem(1, stack);
            case CHEST -> setArmorSlotItem(2, stack);
            case LEGS -> setArmorSlotItem(3, stack);
            case FEET -> setArmorSlotItem(4, stack);
            case BODY -> super.setItemSlot(slot, stack);
        }
    }

    /*
     * Vanilla reads armor and held items through these lists, not getItemBySlot: Protection, Fire / Blast / Projectile
     * Protection (getDamageAfterMagicAbsorb) and Thorns (EnchantmentHelper.doPostHurtEffects) all go through them. Mob
     * returns its own internal lists, which are always empty for a cat because its gear lives in CatEquipment, so
     * every armor enchantment did nothing. Order matches vanilla: armor is feet, legs, chest, head.
     */
    @Override
    public Iterable<ItemStack> getArmorSlots() {
        if (equipment == null) return java.util.List.of(); // asked during construction
        return java.util.List.of(getArmorSlotItem(4), getArmorSlotItem(3), getArmorSlotItem(2), getArmorSlotItem(1));
    }

    @Override
    public Iterable<ItemStack> getHandSlots() {
        if (equipment == null) return java.util.List.of();
        return java.util.List.of(getEquippedWeapon(), getEquippedTool());
    }

    @Override
    public Iterable<ItemStack> getAllSlots() {
        return com.google.common.collect.Iterables.concat(getHandSlots(), getArmorSlots());
    }

    public ItemStack getEquippedAccessory() { return equipment.get(CatEquipment.Slot.ACCESSORY); }
    public void setEquippedAccessory(ItemStack stack) { equipment.set(CatEquipment.Slot.ACCESSORY, stack); syncEquipment(); }
    public void setEquippedAccessoryClient(ItemStack stack) { equipment.set(CatEquipment.Slot.ACCESSORY, stack); }

    public ItemStack getCosmeticSlot(int index) { return equipment.getCosmetic(index); }
    public void setCosmeticSlot(int index, ItemStack stack) {
        if (equipment.setCosmetic(index, stack)) syncEquipment();
    }
    public void setCosmeticSlotClient(int index, ItemStack stack) { equipment.setCosmetic(index, stack); }

    public boolean isCosmeticsVisible() {
        return this.entityData.get(DATA_COSMETICS_VISIBLE);
    }
    public void setCosmeticsVisible(boolean visible) {
        this.entityData.set(DATA_COSMETICS_VISIBLE, visible);
        syncEquipment();
    }

    public boolean isFemale() {
        return this.entityData.get(DATA_FEMALE);
    }
    public void setFemale(boolean female) {
        this.entityData.set(DATA_FEMALE, female);
    }

    public void syncEquipment() {
        if (!this.level().isClientSide) {
            PacketSyncCatEquipment packet = new PacketSyncCatEquipment(
                    this.getId(),
                    getEquippedWeapon(),
                    getEquippedTool(),
                    getArmorSlotItem(1),
                    getArmorSlotItem(2),
                    getArmorSlotItem(3),
                    getArmorSlotItem(4),
                    getEquippedAccessory(),
                    equipment.getCosmetic(0),
                    equipment.getCosmetic(1),
                    equipment.getCosmetic(2),
                    this.isCosmeticsVisible()
            );
            PacketHandler.sendToTracking(this, packet
            );
        }
    }

    public void syncEquipment(ServerPlayer player) {
        if (!this.level().isClientSide && player != null) {
            PacketSyncCatEquipment packet = new PacketSyncCatEquipment(
                    this.getId(),
                    getEquippedWeapon(),
                    getEquippedTool(),
                    getArmorSlotItem(1),
                    getArmorSlotItem(2),
                    getArmorSlotItem(3),
                    getArmorSlotItem(4),
                    getEquippedAccessory(),
                    equipment.getCosmetic(0),
                    equipment.getCosmetic(1),
                    equipment.getCosmetic(2),
                    this.isCosmeticsVisible()
            );
            PacketHandler.sendToPlayer(packet, player);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        syncEquipment(player);
        syncTalents(player);
        syncLoadout(player);
        syncStats(player);
    }

    /** Send the authoritative combat loadout to everyone tracking this cat. */
    public void syncLoadout() {
        if (!this.level().isClientSide) {
            PacketHandler.sendToTracking(this, new com.kittytalents.network.PacketSyncCatLoadout(this.getId(), com.kittytalents.core.component.CatLoadout.of(this)));
        }
    }

    public void syncLoadout(ServerPlayer player) {
        if (!this.level().isClientSide && player != null) {
            PacketHandler.sendToPlayer(new com.kittytalents.network.PacketSyncCatLoadout(this.getId(),
                    com.kittytalents.core.component.CatLoadout.of(this)), player);
        }
    }

    /** The same talent-rank gates as the Gear tab, for shift-clicks and right-clicks. Tells the player why not. */
    private boolean gearAllowed(int slot, ItemStack stack, @Nullable Player player) {
        net.minecraft.network.chat.Component why = com.kittytalents.core.gear.CatGearRules.refusal(this, slot, stack);
        if (why != null && player != null && !this.level().isClientSide) player.displayClientMessage(why, true);
        return why == null;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) || !stack.isEmpty()) player.drop(stack, false);
    }

    public boolean tryAutoEquip(ItemStack stack, Player player) {
        if (stack.isEmpty()) return false;

        // Armor: Helmet, Chestplate, Leggings, Boots
        if (stack.getItem() instanceof ArmorItem armor) {
            int slot = switch (armor.getType()) {
                case HELMET -> 1;
                case CHESTPLATE -> 2;
                case LEGGINGS -> 3;
                case BOOTS -> 4;
                case BODY -> 0;
            };
            if (slot > 0 && gearAllowed(slot, stack, player)) {
                ItemStack current = getArmorSlotItem(slot);
                if (current.isEmpty()) {
                    setArmorSlotItem(slot, stack.split(1));
                    updateAttributes();
                    syncEquipment();
                    playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
                    return true;
                } else if (current.getItem() instanceof ArmorItem curArmor && armor.getDefense() > curArmor.getDefense()) {
                    ItemStack old = current.copy();
                    setArmorSlotItem(slot, stack.split(1));
                    // After the click: right now the clicked slot is empty and still being cleared, so the old piece
                    // could land in it and be deleted.
                    if (player instanceof ServerPlayer sp) sp.server.tell(new net.minecraft.server.TickTask(0, () -> giveOrDrop(sp, old)));
                    updateAttributes();
                    syncEquipment();
                    playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
                    return true;
                }
            }
        }

        // Weapon: Guns, Swords or Tridents (Mouth Weapon Slot)
        if (com.kittytalents.compat.tacz.TacZCompat.isGun(stack) ||
            stack.getItem() instanceof net.minecraft.world.item.SwordItem ||
            stack.getItem() instanceof net.minecraft.world.item.TridentItem) {
            if (getEquippedWeapon().isEmpty() && gearAllowed(com.kittytalents.core.gear.CatGearRules.WEAPON, stack, player)) {
                setEquippedWeapon(stack.split(1));
                playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
                return true;
            }
        }

        // Tools: Pickaxes, Axes, Shovels, Hoes, Shears, Fishing Rods (Tool Holster Slot)
        if (stack.getItem() instanceof net.minecraft.world.item.DiggerItem ||
            stack.getItem() instanceof net.minecraft.world.item.ShearsItem ||
            stack.getItem() instanceof net.minecraft.world.item.FishingRodItem) {
            if (getEquippedTool().isEmpty()) {
                setEquippedTool(stack.split(1));
                playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
                return true;
            }
        }

        // Functional Accessory or Cosmetics
        if (stack.getItem() instanceof com.kittytalents.item.CatAccessoryItem) {
            if (getEquippedAccessory().isEmpty()) {
                setEquippedAccessory(stack.split(1));
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.0F);
                return true;
            }
            for (int i = 0; i < CatEquipment.COSMETIC_SLOTS; i++) {
                if (getCosmeticSlot(i).isEmpty()) {
                    setCosmeticSlot(i, stack.split(1));
                    playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.0F);
                    return true;
                }
            }
        }

        // Cosmetics (Collars, Capes, etc.)
        if (stack.getItem() instanceof com.kittytalents.item.CatCollarItem) {
            for (int i = 0; i < CatEquipment.COSMETIC_SLOTS; i++) {
                if (getCosmeticSlot(i).isEmpty()) {
                    setCosmeticSlot(i, stack.split(1));
                    playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.0F);
                    return true;
                }
            }
        }

        return false;
    }

    // Bed & Home
    @Nullable
    public BlockPos getHomeBedPos() { return homeBedPos; }
    public void setHomeBedPos(@Nullable BlockPos pos) { this.homeBedPos = pos; }
    public String getHomeBedDimension() { return homeBedDimension; }
    public void setHomeBedDimension(String dim) { this.homeBedDimension = dim; }
    public void setQuietUntil(int tick) { this.quietUntilTick = tick; }

    // Player Trust System (shared co-ownership)
    public Map<UUID, String> getTrustedPlayers() { return trust.view(); }
    public boolean isTrusted(UUID id) { return trust.contains(id); }
    public boolean isTrusted(Player player) { return player != null && isTrusted(player.getUUID()); }
    public void addTrustedPlayer(UUID id, String name) { trust.add(id, name); }
    public com.kittytalents.core.perm.TrustRole getTrustRole(UUID id) { return trust.role(id); }
    public void setTrustRole(UUID id, com.kittytalents.core.perm.TrustRole role) { trust.setRole(id, role); }
    public Map<UUID, com.kittytalents.core.perm.TrustRole> getTrustRoles() { return trust.roles(); }
    public void removeTrustedPlayer(UUID id) { trust.remove(id); }
    public void setTrustedPlayers(Map<UUID, String> players) {
        trust.replaceAll(players);
    }
    public void syncTrust() {
        if (!this.level().isClientSide) {
            PacketHandler.sendToTracking(this, new com.kittytalents.network.PacketSyncTrustedPlayers(this.getId(), trust.view(), trust.roles())
            );
        }
    }
    public void syncTrust(ServerPlayer player) {
        if (!this.level().isClientSide && player != null) {
            PacketHandler.sendToPlayer(
                    new com.kittytalents.network.PacketSyncTrustedPlayers(this.getId(), trust.view(), trust.roles()),
                    player
            );
        }
    }

    /** Marks the statistics as changed; they are sent at most once a second (see tick), not on every hit. */
    public void syncStats() {
        statsDirty = true;
    }
    private boolean statsDirty;

    private void flushStats() {
        if (!this.level().isClientSide) {
            statsDirty = false;
            CompoundTag tag = new CompoundTag();
            stats.save(tag);
            PacketHandler.sendToTracking(this, new com.kittytalents.network.PacketSyncCatStats(this.getId(), tag)
            );
        }
    }

    public void syncStats(ServerPlayer player) {
        if (!this.level().isClientSide && player != null) {
            CompoundTag tag = new CompoundTag();
            stats.save(tag);
            PacketHandler.sendToPlayer(
                    new com.kittytalents.network.PacketSyncCatStats(this.getId(), tag),
                    player
            );
        }
    }
    public boolean isPrimaryOwner(Player player) {
        return player != null && player.getUUID().equals(this.getOwnerUUID());
    }

    /** Trusted players share ownership permissions (commands, riding, equipment, pack). */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        return super.isOwnedBy(entity) || (entity instanceof Player p && isTrusted(p));
    }

    public void resetStatistics() {
        stats.reset();
        syncStats();
    }

    public SimpleContainer getCatPack() { return equipment.pack(); }
    public SimpleContainer getAmmoPouch() { return equipment.ammoPouch(); }
    public com.kittytalents.work.JobData getJobData() { return jobData; }

    // ---------------------------------------------------------------- carried on a player's head
    // Not vanilla riding: Minecraft 26.3 lets nothing ride a player, and before that such a cat was not saved with the world.

    public boolean isCarried() { return this.entityData.get(DATA_CARRIER) != -1; }

    public boolean isCarriedBy(Player player) { return this.entityData.get(DATA_CARRIER) == player.getId(); }

    /** The player who carries it, if they are here. */
    @Nullable
    public Player getCarrier() {
        return isCarried() && this.level().getEntity(this.entityData.get(DATA_CARRIER)) instanceof Player p ? p : null;
    }

    public static net.minecraft.world.phys.Vec3 headOf(Player player, float partialTick) {
        return player.getPosition(partialTick).add(0.0D, player.getBbHeight() + 0.02D, 0.0D);
    }

    public void carry(Player player) {
        this.stopRiding();
        this.ejectPassengers();
        this.getNavigation().stop();
        this.setTarget(null);
        if (this.isSleeping()) this.stopSleeping();
        this.setLying(false);
        this.entityData.set(DATA_CARRIER, player.getId());
        if (!isIncapacitated()) this.setInSittingPose(true);
        stayOnHead();
    }

    /** {@code at}: where its paws go; null: at the feet of the player. */
    public void putDown(@Nullable net.minecraft.world.phys.Vec3 at) {
        if (!isCarried()) return;
        Player player = getCarrier();
        this.entityData.set(DATA_CARRIER, -1);
        this.noPhysics = false;
        this.setInSittingPose(this.isOrderedToSit());
        if (at == null) at = player != null ? player.position() : this.position().subtract(0.0D, 1.8D, 0.0D);
        this.teleportTo(at.x, at.y, at.z);
        this.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        this.resetFallDistance();
    }

    /** Both sides, before and after its own tick: it is where the head is, and walls do not hurt it. */
    private void stayOnHead() {
        if (!isCarried()) {
            if (this.level().isClientSide) this.noPhysics = false;
            return;
        }
        Player player = getCarrier();
        if (!this.level().isClientSide && (player == null || !player.isAlive() || player.isSpectator() || player.isSleeping()
                || TwineManager.getCatOf(player.getUUID()) != null)) {
            putDown(null);
            return;
        }
        if (player == null) return;
        this.noPhysics = true;
        this.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        this.resetFallDistance();
        this.setPos(headOf(player, 1.0F));
        this.setYRot(player.getYHeadRot());
        this.setXRot(0.0F);
        this.setOldPosAndRot();
        this.yBodyRot = this.yHeadRot = player.yHeadRot;
        this.yBodyRotO = this.yHeadRotO = player.yHeadRotO;
    }

    /** No thoughts of its own while carried. */
    @Override
    protected boolean isImmobile() { return super.isImmobile() || isCarried(); }

    @Override
    public boolean isPushable() { return !isCarried() && super.isPushable(); }

    /** Its carrier clicks past it, and arrows meant for them do not hit it. */
    @Override
    public boolean isPickable() { return !isCarried() && super.isPickable(); }

    /** A Gunsmith stops at this many of what it makes. Known on both sides. */
    public int getStockLimit() { return this.entityData.get(DATA_STOCK_LIMIT); }

    public void setStockLimit(int limit) {
        jobData.setStockTarget(limit);
        this.entityData.set(DATA_STOCK_LIMIT, jobData.getStockTarget());
    }

    public com.kittytalents.work.CatJob getCatJob() {
        if (!this.level().isClientSide) {
            return jobData.getJob();
        }
        return com.kittytalents.work.CatJob.byOrdinal(this.entityData.get(DATA_JOB));
    }

    public void setCatJob(com.kittytalents.work.CatJob job) {
        com.kittytalents.work.CatJob safe = job != null ? job : com.kittytalents.work.CatJob.NONE;
        this.jobData.setJob(safe);
        this.entityData.set(DATA_JOB, (byte) safe.ordinal());
    }

    public boolean isClockedIn() {
        if (!this.level().isClientSide) {
            return jobData.isClockedIn();
        }
        return this.entityData.get(DATA_CLOCKED_IN);
    }

    /** Cats of this owner that are at work now, in every dimension, without this one. */
    private int otherWorkers() {
        int n = 0;
        if (getOwnerUUID() == null || !(this.level() instanceof net.minecraft.server.level.ServerLevel here)) return 0;
        for (var l : here.getServer().getAllLevels()) {
            n += l.getEntities(com.kittytalents.registry.ModEntities.TALENTED_CAT.get(), c -> c != this && getOwnerUUID().equals(c.getOwnerUUID())
                    && c.getCatMode() == CatMode.WORK && c.isClockedIn() && c.getCatJob() != com.kittytalents.work.CatJob.NONE).size();
        }
        return n;
    }

    public void setClockedIn(boolean clockedIn) {
        if (clockedIn && !this.level().isClientSide && getCatJob() != com.kittytalents.work.CatJob.NONE
                && otherWorkers() >= com.kittytalents.config.KittyTalentsConfig.COMMON.maxWorkersPerPlayer.get()) {
            clockedIn = false;
            if (this.getOwner() instanceof Player owner) {
                owner.displayClientMessage(Component.literal("You already have " + com.kittytalents.config.KittyTalentsConfig.COMMON.maxWorkersPerPlayer.get()
                        + " cats at work.").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
            }
        }
        this.jobData.setClockedIn(clockedIn);
        this.entityData.set(DATA_CLOCKED_IN, clockedIn);
        // Invariant: a clocked-in cat with a job is always in WORK mode, whichever caller clocked it in.
        if (clockedIn && getCatJob() != com.kittytalents.work.CatJob.NONE && getCatMode() != CatMode.WORK) {
            setOrderedToSit(false);
            setCatMode(CatMode.WORK);
        }
    }

    public String getWorkStatus() {
        return this.entityData.get(DATA_WORK_STATUS);
    }

    public void setWorkStatus(String status) {
        String safe = status != null ? status : "Idle";
        this.jobData.setStatusMessage(safe);
        this.entityData.set(DATA_WORK_STATUS, safe);
    }

    public int getLastShotTick() {
        return this.entityData.get(DATA_LAST_SHOT_TICK);
    }

    public void setLastShotTick(int tick) {
        this.entityData.set(DATA_LAST_SHOT_TICK, tick);
    }

    /** Ammo pouch and pack for other mods (guns, pipes), or null once the cat is dead. */
    @Nullable
    public net.neoforged.neoforge.items.IItemHandler itemHandler() {
        return this.isAlive() ? itemHandler : null;
    }

    public int getPackSlotCount() {
        int packLevel = getTalentLevel(Talents.KITTY_PACK);
        return Math.min(27, packLevel * 6);
    }

    /** Puts a found item into the pack slots the owner can open (none without Kitty Pack); returns what didn't fit. */
    public ItemStack addToOpenPack(ItemStack stack) {
        ItemStack left = stack.copy();
        int slots = getPackSlotCount();
        for (int pass = 0; pass < 2 && !left.isEmpty(); pass++) { // existing stacks first, then empty slots
            for (int i = 0; i < slots && !left.isEmpty(); i++) {
                ItemStack there = equipment.pack().getItem(i);
                if (there.isEmpty()) {
                    if (pass == 1) {
                        equipment.pack().setItem(i, left);
                        return ItemStack.EMPTY;
                    }
                } else if (ItemStack.isSameItemSameComponents(there, left)) {
                    int moved = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
                    if (moved > 0) {
                        there.grow(moved);
                        left.shrink(moved);
                    }
                }
            }
        }
        equipment.pack().setChanged();
        return left;
    }

    /**
     * Cat Mount size: the cat only grows while someone rides it. (It used to be up to 2.6x bigger permanently, which
     * made mounted-talent cats unable to fit through gaps in forests and get stuck pathing.)
     */
    public float getCatScale() {
        if (!this.isVehicle()) return 1.0F;
        int mountLvl = getTalentLevel(Talents.CAT_MOUNT);
        return switch (mountLvl) {
            case 1 -> 1.25F;
            case 2 -> 1.50F;
            case 3 -> 1.80F;
            case 4 -> 2.20F;
            case 5 -> 2.60F;
            default -> 1.0F;
        };
    }

    /** Vanilla already applies the growth stage ({@link #getAgeScale}); this adds the steed size and our eye height. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions d = super.getDefaultDimensions(pose).scale(getCatScale());
        return d.withEyeHeight(d.height() * 0.85F);
    }

    /** Block height the cat walks up without jumping (raised while Twined). */
    public void setStepHeight(double blocks) {
        setBase(Attributes.STEP_HEIGHT, blocks);
    }

    /**
     * Also ends the sitting pose. Only the sit goal did, and only if it had run: a sitting cat that was called to another
     * dimension is a fresh copy, so it walked around still looking seated.
     */
    @Override
    public void setOrderedToSit(boolean sit) {
        super.setOrderedToSit(sit);
        if (!sit && !this.level().isClientSide && this.isInSittingPose()) this.setInSittingPose(false);
    }

    /** Right-click: a sitting cat follows, any other sits. The mode alone doesn't say: a cat can stand in Stay mode. */
    public void toggleSit() {
        setCatMode(isOrderedToSit() ? CatMode.FOLLOW : CatMode.DOCILE);
    }

    /** Feline Steed at its last rank has room for a second rider. */
    public int seats() {
        return getTalentLevel(Talents.CAT_MOUNT) >= Talents.CAT_MOUNT.getMaxLevel() ? 2 : 1;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < seats();
    }

    /** Blocks behind the middle of the cat, in parts of its height. */
    private double seatBack(Entity passenger) {
        if (this.getPassengers().size() < 2) return 0.0D;
        return this.getPassengers().indexOf(passenger) == 0 ? -0.15D : 0.55D;
    }

    /** A cat that is sat, asleep or in Docile mode gets up (and follows) so it can carry a rider. */
    public void standUpForRider() {
        if (getCatMode() == CatMode.DOCILE || getCatMode() == CatMode.STAY) setCatMode(CatMode.FOLLOW);
        setOrderedToSit(false);
        setInSittingPose(false);
        setLying(false);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide && passenger instanceof Player) standUpForRider();
        this.refreshDimensions(); // grow to steed size
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.refreshDimensions(); // back to normal size
    }

    public void updateAttributes() {
        // Base values; talents add on top through TalentEngine (Cat Armory, Cat Armor, Feline Agility, ...).
        com.kittytalents.talent.effect.AttributeTotals t = new com.kittytalents.talent.effect.AttributeTotals(
                20.0D + getCatLevel() * 0.5D, 0.3D, 4.0D, 2.0D);
        // Worn armor and the held weapon are NOT added here: vanilla already applies their attribute modifiers
        // (armor, toughness, attack damage) through getItemBySlot every tick. Adding the armor's defense to the base
        // as well counted every piece twice, which is why full Netherite sat at the 30 armor / 20 toughness caps.
        // Production tier: each step up (Standard -> Netherite) adds health, armor, toughness and damage.
        ProductionTier tier = getProductionTier();
        t.maxHealth += tier.bonusHealth();
        t.armor += tier.bonusArmor();
        t.armorToughness += tier.bonusToughness();
        t.attackDamage += tier.bonusDamage();
        com.kittytalents.talent.effect.TalentEngine.applyAttributes(this, t);
        com.kittytalents.combat.CatRole role = getCatRole();
        if (role != null && role != com.kittytalents.combat.CatRole.NONE) {
            t.maxHealth *= role.getHpMultiplier();
            t.movementSpeed *= role.getSpeedMultiplier();
        }
        // 4.0 Phase 6: personality, bond perks and growth (kittens are weaker until they grow up).
        com.kittytalents.core.living.CatTrait trait = getTrait();
        if (trait == com.kittytalents.core.living.CatTrait.BRAVE) t.attackDamage *= com.kittytalents.core.living.CatTrait.BRAVE_DAMAGE.get();
        if (trait == com.kittytalents.core.living.CatTrait.LAZY) t.movementSpeed *= com.kittytalents.core.living.CatTrait.LAZY_SPEED.get();
        if (hasBondPerk(com.kittytalents.core.living.CatBond.Perk.KINDRED)) {
            t.maxHealth += com.kittytalents.core.living.CatBond.KINDRED_HEALTH.get();
            t.attackDamage += com.kittytalents.core.living.CatBond.KINDRED_DAMAGE.get();
        }
        float grown = getGrowthStage().scale();
        if (grown < 1.0F) {
            t.maxHealth *= Math.max(0.4F, grown);
            t.attackDamage *= Math.max(0.4F, grown);
        }
        setBase(Attributes.MAX_HEALTH, t.maxHealth);
        // Base speed is left uncapped: riding and Twine read this attribute directly. AI movement is softened in getSpeed().
        setBase(Attributes.MOVEMENT_SPEED, t.movementSpeed);
        setBase(Attributes.ATTACK_DAMAGE, t.attackDamage);
        setBase(Attributes.ARMOR, t.armor);
        setBase(Attributes.ARMOR_TOUGHNESS, t.armorToughness);
        setBase(Attributes.KNOCKBACK_RESISTANCE, Math.min(0.75D, t.knockbackResistance));
    }

    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = this.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        int armoryLvl = getTalentLevel(Talents.CAT_ARMORY);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);

        if (entity instanceof LivingEntity livingVictim) {
            // Talent damage bonuses (Pest Hunter, Hunter Cat, Berserker, masteries...) - Phase 4 TalentEngine.
            damage = com.kittytalents.talent.effect.TalentEngine.modifyOutgoing(this, livingVictim, damage);
        }

        if (!getEquippedWeapon().isEmpty()) {
            // The weapon's own attack damage already reaches ATTACK_DAMAGE through its attribute modifier (a Netherite
            // sword adds 7, like for a player). There used to be a flat +4 on top of that for any held item.
            if (entity instanceof LivingEntity livingTarget) {
                // Sharpness, Smite... Fire Aspect is a post-attack effect since 1.21: see doPostAttackEffects below.
                if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                    damage = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(sl, getEquippedWeapon(), livingTarget, this.damageSources().mobAttack(this), damage);
                }
                int knockback = com.kittytalents.util.Enchants.level(this.registryAccess(), net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK, getEquippedWeapon());
                if (knockback > 0) {
                    livingTarget.knockback(knockback * 0.5F, (double) net.minecraft.util.Mth.sin(this.getYRot() * ((float) Math.PI / 180F)), (double) (-net.minecraft.util.Mth.cos(this.getYRot() * ((float) Math.PI / 180F))));
                }
            }
            if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                getEquippedWeapon().hurtAndBreak(1, sl, this, item -> {
                    this.playSound(SoundEvents.ITEM_BREAK, 1.0F, 1.0F);
                    equipment.set(CatEquipment.Slot.WEAPON, ItemStack.EMPTY);
                    syncEquipment();
                });
            }
        }

        // Captain's Rally (5.0): +10% damage near the owner's Captain while it rallies from a Cat Tree.
        if (com.kittytalents.core.living.CaptainRally.boostsCat(this)) damage *= 1.0F + com.kittytalents.core.living.CaptainRally.DAMAGE_BONUS;

        boolean hurt = entity.hurt(this.damageSources().mobAttack(this), damage);
        if (hurt) {
            // Vanilla Mob#doHurtTarget does this: the target's Thorns and the weapon's post-hit enchantments (Fire Aspect, Bane of Arthropods).
            if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(sl, entity, this.damageSources().mobAttack(this));
            }
            // Damage dealt and kills are counted in ForgeEvents (LivingIncomingDamageEvent / LivingDeathEvent) so gun, ability
            // and pounce hits count too; counting here as well recorded every melee kill twice.
            if (entity instanceof LivingEntity livingHit) {
                // On-hit talents (Armory fire, Inferno, Venom, Charm, Alchemy, Catnip...) and role/tier attack effects.
                com.kittytalents.talent.effect.TalentEngine.onHitDealt(this, livingHit, damage);
                com.kittytalents.combat.CatAttackEffects.applyAttackEffects(this, livingHit, damage);
            }

            this.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.3F);

            // Nekomata Dual Strike Perk
            if (getMutation() == CatBreedingManager.MutationType.NEKOMATA && entity.isAlive() && !this.isDualStriking) {
                this.isDualStriking = true;
                entity.invulnerableTime = 0;
                doHurtTarget(entity);
                this.playSound(com.kittytalents.registry.ModSounds.CAT_CLAW_SWIPE.get(), 0.85F, 1.4F);
                this.isDualStriking = false;
            }
        }
        return hurt;
    }

    /**
     * Truly fire-immune (no burning, no flames, lava doesn't set it alight) with Fireproof Paws or a mastered
     * Inferno Cat ("Phoenix"). Damage was already cancelled by the talents, but the cat still caught fire.
     */
    @Override
    public boolean fireImmune() {
        if (talents == null) return super.fireImmune(); // may be asked during construction
        return super.fireImmune() || getTalentLevel(Talents.FIREPROOF_PAWS) > 0
                || com.kittytalents.talent.effect.TalentEngine.isMastered(this, Talents.INFERNO_CAT);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Void / kill damage must always apply, otherwise a downed cat below the world falls forever.
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (isIncapacitated()) {
            return false;
        }

        // Shy cats keep their distance and are harder to hit from range.
        if (getTrait() == com.kittytalents.core.living.CatTrait.SHY && source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
            amount *= com.kittytalents.core.living.CatTrait.SHY_PROJECTILE.f();
        }

        // Owner friendly fire. Guard against null: untamed cats have no owner, and environmental damage has no entity.
        if (this.getOwner() != null && source.getEntity() == this.getOwner() && !KittyTalentsConfig.COMMON.friendlyFire.get()) {
            return false;
        }

        // Talent defenses (Fireproof Paws, Guardian Cat, Feline Agility dodge, masteries...) - Phase 4 TalentEngine.
        amount = com.kittytalents.talent.effect.TalentEngine.modifyIncoming(this, source, amount);
        if (amount <= 0.0F) return false;
        return super.hurt(source, amount);
    }

    /** Only for hits that land: after dodges, immunities and the hurt cooldown. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth() + this.getAbsorptionAmount();
        super.actuallyHurt(source, amount);
        float lost = before - this.getHealth() - this.getAbsorptionAmount();
        if (lost <= 0.0F) return;
        stats.addDamageTaken(lost);
        syncStats();

        // Damage armor durability
        if (this.level() instanceof net.minecraft.server.level.ServerLevel sl && amount > 2.0F) {
            for (int i = 1; i <= 4; i++) {
                ItemStack stack = getArmorSlotItem(i);
                if (!stack.isEmpty()) {
                    final int slot = i;
                    stack.hurtAndBreak(1, sl, this, item -> {
                        this.playSound(SoundEvents.ITEM_BREAK, 1.0F, 1.0F);
                        this.setArmorSlotItem(slot, ItemStack.EMPTY);
                    });
                }
            }
        }

    }

    /** Nine Lives, or being downed (immortalCats): true if the cat doesn't die. Void and /kill always kill. */
    private boolean surviveDeath(DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || isIncapacitated()) return false;
        // Nine Lives instant totem revival
        int nineLives = getTalentLevel(Talents.NINE_LIVES);
        long now = this.level().getGameTime();
        if (nineLives > 0 && !isIncapacitated() && now >= combat.getNineLivesReadyAt()) {
            // Instant revive recharges after (10 min - 1 min per rank); otherwise the cat goes down instead.
            boolean tenthLife = com.kittytalents.talent.effect.TalentEngine.isMastered(this, Talents.NINE_LIVES);
            long recharge = Math.max(1200L, com.kittytalents.talent.TalentTuning.NINE_LIVES_RECHARGE.i() - (long) com.kittytalents.talent.TalentTuning.NINE_LIVES_RECHARGE_PER_RANK.i() * nineLives);
            combat.setNineLivesReadyAt(now + (tenthLife ? recharge / 2 : recharge));
            this.setHealth(tenthLife ? this.getMaxHealth() : Math.max(4.0F, this.getMaxHealth() * Math.min(1.0F, com.kittytalents.talent.TalentTuning.NINE_LIVES_HEAL_PER_RANK.f() * nineLives)));
            if (tenthLife) this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            this.level().broadcastEntityEvent(this, (byte) 35);
            this.playSound(SoundEvents.TOTEM_USE, 1.0F, 1.0F);
            this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
            com.kittytalents.cinematics.CinematicTriggers.onNineLivesRevive(this);
            return true;
        }

        if (KittyTalentsConfig.COMMON.immortalCats.get()) {
            this.setIncapacitated(true);
            this.playSound(SoundEvents.CAT_DEATH, 0.8F, 1.2F);
            if (this.getOwner() instanceof Player player) {
                player.sendSystemMessage(Component.translatable("message.kittytalents.cat_downed", this.getName()));
            }
            return true;
        }
        return false;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity passenger = this.getFirstPassenger();
        // With two seats the one in front may leave: a guest who slides forward doesn't get the reins.
        return passenger instanceof Player player && (isOwnedBy(player) || isTrusted(player.getUUID()) || player.getAbilities().instabuild) ? player : null;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive()) {
            if (isTwined()) {
                if (!twineFlying) SkyFlight.twined(this, twineJump);
                applyTwineLeash();
                float speed = (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
                if (this.isSprinting()) {
                    speed *= 1.35F;
                }
                this.setSpeed(speed);
                if (twineFlying) { // as Player#travel does it
                    this.setDeltaMovement(this.getDeltaMovement().add(0.0D, SkyFlight.creativeRise(this, twineJump), 0.0D));
                    double y = this.getDeltaMovement().y;
                    super.travel(new Vec3(this.twineXxa, travelVector.y, this.twineZza));
                    Vec3 m = this.getDeltaMovement();
                    this.setDeltaMovement(m.x, y * 0.6D, m.z);
                    this.resetFallDistance();
                    return;
                }
                swimWithPlayer();
                super.travel(new Vec3(this.twineXxa, travelVector.y, this.twineZza));
                return;
            }
            LivingEntity passenger = this.getControllingPassenger();
            if (this.isVehicle() && passenger instanceof Player player) {
                this.setYRot(player.getYRot());
                this.yRotO = this.getYRot();
                this.setXRot(player.getXRot() * 0.5F);
                this.setRot(this.getYRot(), this.getXRot());
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.yBodyRot;

                float strafe = player.xxa * 0.5F;
                float forward = player.zza;
                if (forward <= 0.0F) {
                    forward *= 0.3F;
                }

                int mountLvl = getTalentLevel(Talents.CAT_MOUNT);
                double speedMult = KittyTalentsConfig.COMMON.mountSpeedMultiplier.get();
                double speed = this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (1.0D + mountLvl * 0.25D) * speedMult;

                // Flight with SKY_FELINE talent
                int skyLvl = getTalentLevel(Talents.SKY_FELINE);
                if (skyLvl > 0) {
                    double flightMult = KittyTalentsConfig.COMMON.flightSpeedMultiplier.get();
                    if (player.getXRot() < -10.0F && forward > 0) {
                        this.setDeltaMovement(this.getDeltaMovement().x, (0.25D + (skyLvl * 0.08D)) * flightMult, this.getDeltaMovement().z);
                        this.hasImpulse = true;
                        this.resetFallDistance();
                    } else if (player.getXRot() > 10.0F && forward > 0) {
                        // Looking down: dive with forward momentum
                        double divePitch = Math.sin(Math.toRadians(player.getXRot()));
                        double diveSink = - (0.20D + 0.40D * divePitch);
                        Vec3 look = player.getLookAngle();
                        this.setDeltaMovement(
                                this.getDeltaMovement().x + look.x * 0.08D * divePitch,
                                diveSink,
                                this.getDeltaMovement().z + look.z * 0.08D * divePitch
                        );
                        this.hasImpulse = true;
                        this.resetFallDistance();
                    } else if (!this.onGround()) {
                        double sink = 0.12D - 0.015D * skyLvl;
                        if (this.getDeltaMovement().y < -sink) {
                            this.setDeltaMovement(this.getDeltaMovement().x, -sink, this.getDeltaMovement().z);
                        }
                        this.resetFallDistance();
                    }
                }

                this.setSpeed((float) speed);
                swimWithPlayer();
                super.travel(new Vec3(strafe, travelVector.y, forward));
                return;
            }
        }
        super.travel(travelVector);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int lerpSteps) {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            return;
        }
        if (this.level().isClientSide && com.kittytalents.util.CatTeleport.mustJump(this, x, y, z)) {
            this.moveTo(x, y, z, yRot, xRot);
            this.lerpSteps = 0;
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, lerpSteps);
    }

    @Override
    public void lerpHeadTo(float yRot, int steps) {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            return;
        }
        super.lerpHeadTo(yRot, steps);
    }


    /**
     * Ridden or Twined, the player moves the cat and its own FloatGoal does nothing, so it sank. This keeps its head and
     * back above water. While Twined, jump swims up (and out at a shore) and sneak dives.
     */
    private void swimWithPlayer() {
        if (!this.isInWater()) return;
        double below = this.getFluidHeight(net.minecraft.tags.FluidTags.WATER) - this.getBbHeight() * 0.3D;
        double push;
        if (isTwined() && this.isShiftKeyDown()) push = -0.04D;
        else if (isTwined() && this.twineJump) push = 0.04D;
        else if (below > 0.0D) push = Math.min(0.04D, below * 0.1D);
        else return;
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, push, 0.0D));
        this.resetFallDistance();
    }

    /** Set by the stress tests on the cats they spawn, so TickCost times only those (transient, never saved). */
    public boolean tickCostTracked;

    @Override
    public void tick() {
        if (!com.kittytalents.util.TickCost.enabled || !tickCostTracked || this.level().isClientSide) {
            tickCat();
            return;
        }
        long t = System.nanoTime();
        tickCat();
        com.kittytalents.util.TickCost.add(System.nanoTime() - t);
    }

    /** AI speeds above this are eased toward {@link #AI_SPEED_LIMIT} instead of being clamped. */
    public static final float AI_SPEED_KNEE = 0.36F;
    /** AI navigation speed approaches but never reaches this value. */
    public static final float AI_SPEED_LIMIT = 0.50F;

    @Override
    public float getSpeed() {
        float speed = super.getSpeed();
        // Ease AI navigation speed so stacked gear/potion/role buffs never cause waypoint overshoot or erratic zipping.
        // A smooth curve, not a clamp, so faster cats, retreats, fetches and Speed potions still move faster than a
        // walk. Riding and Twine keep their full speed.
        if (this.isVehicle() || this.isTwined()) return speed;
        return softCapAiSpeed(speed);
    }

    /** Identity up to {@link #AI_SPEED_KNEE}, then rises smoothly toward {@link #AI_SPEED_LIMIT}. Monotonic. */
    public static float softCapAiSpeed(float speed) {
        if (speed <= AI_SPEED_KNEE) return speed;
        float room = AI_SPEED_LIMIT - AI_SPEED_KNEE;
        return AI_SPEED_KNEE + room * (1.0F - (float) Math.exp(-(speed - AI_SPEED_KNEE) / room));
    }

    @Override
    public void aiStep() {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            this.lerpSteps = 0;
            this.lerpHeadSteps = 0;
        }
        super.aiStep();
    }

    @Override
    public boolean isControlledByLocalInstance() {
        if (this.level().isClientSide) {
            if (isTwined()) {
                return com.kittytalents.util.DistExecutor.unsafeCallWhenOn(
                        net.neoforged.api.distmarker.Dist.CLIENT,
                        () -> () -> com.kittytalents.client.twine.ClientTwineState.isTwinedWith(this.getId())
                ) == Boolean.TRUE;
            }
            Entity passenger = this.getControllingPassenger();
            if (passenger instanceof Player player) {
                return player.isLocalPlayer();
            }
            return false;
        }
        return super.isControlledByLocalInstance();
    }

    /**
     * Same seat as 1.20.1 (3/4 of the cat's height). Players sat 0.35 below the seat then and 0.6 below it since 1.20.2,
     * hence the quarter block.
     */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0.0D, dimensions.height() * 0.75D + 0.25D, -seatBack(passenger) * dimensions.height()).yRot(-this.yBodyRot * ((float) Math.PI / 180.0F));
    }

    @Override
    public void onPlayerJump(int jumpScale) {
        if (this.onGround()) {
            float power = 0.45F * (1.0F + getTalentLevel(Talents.FELINE_AGILITY) * 0.12F);
            if (jumpScale > 0) {
                power *= (1.0F + (jumpScale / 100.0F) * 0.4F);
            }
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, power, motion.z);
            this.hasImpulse = true;
            this.playSound(SoundEvents.CAT_BEG_FOR_FOOD, 0.6F, 1.4F);
        }
    }

    @Override
    public boolean canJump() {
        return this.onGround() || getTalentLevel(Talents.SKY_FELINE) > 0;
    }

    @Override
    public void handleStartJump(int jumpScale) {}

    @Override
    public void handleStopJump() {}

    /** The cat's tick body; {@link #tick} wraps it with the optional stress-test timer. */
    private void tickCat() {
        stayOnHead();
        super.tick();
        stayOnHead();
        if (!this.level().isClientSide && this.tickCount % 60 == 0 && this.level() instanceof net.minecraft.server.level.ServerLevel sl && this.getOwnerUUID() != null) {
            com.kittytalents.core.CatDirectory.get(sl).updateCat(this);
        }

        if (statsDirty && !this.level().isClientSide && this.tickCount % 20 == 0) flushStats();
        if (!this.level().isClientSide && (this.tickCount + getId()) % 40 == 0) {
            tickCaptain();
            com.kittytalents.core.base.BasePatrol.tick(this);
            com.kittytalents.combat.RolePromotions.tick(this);
        }
        if (this.level().isClientSide) com.kittytalents.core.living.SpiritFire.clientTick(this);
        else com.kittytalents.core.living.SpiritFire.tick(this);

        if (!this.level().isClientSide && kitten != null && !isIncapacitated()) {
            kittenTicks--;
            if (kittenTicks % 20 == 0) this.entityData.set(DATA_KITTEN_SECONDS, Math.max(1, kittenTicks / 20));
            if (kittenTicks <= 0) giveBirth((net.minecraft.server.level.ServerLevel) this.level());
        }

        // kittyTalentsCatDeath (5.0, off by default): a downed cat bleeds out after 60 s unless revived.
        if (!this.level().isClientSide && isIncapacitated()) {
            if (this.level().getGameRules().getBoolean(com.kittytalents.registry.ModGameRules.CAT_DEATH)) {
                downedTicks++;
                if (downedTicks == 1 && this.getOwner() instanceof Player owner) {
                    owner.sendSystemMessage(Component.translatable("message.kittytalents.cat_bleeding", this.getName(),
                            com.kittytalents.registry.ModGameRules.bleedOutTicks(this.level()) / 20));
                }
                if (downedTicks >= com.kittytalents.registry.ModGameRules.bleedOutTicks(this.level())) {
                    this.entityData.set(DATA_INCAPACITATED, false);
                    if (this.getOwner() instanceof Player owner) {
                        owner.sendSystemMessage(Component.translatable("message.kittytalents.cat_bled_out", this.getName()));
                    }
                    this.kill();
                }
            } else {
                downedTicks = 0;
            }
        }

        // Automatic player revival companion capability
        if (!this.level().isClientSide && this.tickCount % 10 == 0 && this.isTame() && !this.isIncapacitated() && this.getOwner() instanceof Player owner) {
            if (com.kittytalents.compat.playerrevive.PlayerReviveCompat.isBleeding(owner)) {
                if (this.distanceToSqr(owner) > 16.0D) {
                    this.getNavigation().moveTo(owner, 1.5D);
                    if (this.distanceToSqr(owner) > 144.0D) {
                        this.teleportTo(owner.getX(), owner.getY(), owner.getZ());
                    }
                } else {
                    com.kittytalents.compat.playerrevive.PlayerReviveCompat.revive(owner);
                    owner.heal(10.0F);
                    owner.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 120, 1));
                    owner.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 1));
                    this.playSound(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
                    if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, owner.getX(), owner.getY() + 1.0D, owner.getZ(), 20, 0.5D, 0.5D, 0.5D, 0.1D);
                    }
                    owner.sendSystemMessage(net.minecraft.network.chat.Component.literal("§6" + this.getName().getString() + " rushed to your side and revived you!"));
                }
            }
        }

        if (!this.level().isClientSide && this.isVehicle()) {
            LivingEntity passenger = this.getControllingPassenger();
            if (passenger instanceof Player player) {
                this.setYRot(player.getYRot());
                this.setXRot(player.getXRot() * 0.5F);
                this.setRot(this.getYRot(), this.getXRot());
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.getYRot();
                this.hasImpulse = true;
            }
        }

        if (!this.level().isClientSide && isTwined()) {
            // Looked up in this level (a player in another dimension isn't found, which also ends the session).
            Player tp = twinedPlayerUUID != null ? this.level().getPlayerByUUID(twinedPlayerUUID) : null;
            if (tp == null || !tp.isAlive() || isIncapacitated() || !this.isAlive()) {
                TwineManager.endForCat(this, "Twine ended.");
            }
        }

        // Track distance
        double deltaMovementLength = Math.sqrt(getDeltaMovement().x * getDeltaMovement().x + getDeltaMovement().z * getDeltaMovement().z);
        if (deltaMovementLength > 0.05D) {
            stats.addDistance(deltaMovementLength);
        }

        if (isIncapacitated()) {
            this.setOrderedToSit(true);
            if (this.level().isClientSide && this.random.nextInt(20) == 0) {
                this.level().addParticle(ParticleTypes.DAMAGE_INDICATOR, this.getX(), this.getY() + 0.3D, this.getZ(), 0, 0.05D, 0);
            }
            return;
        }

        // A cat carrying a player never sits (an order to sit while ridden is ignored until the rider gets off).
        if (!this.level().isClientSide && this.isOrderedToSit() && this.getControllingPassenger() instanceof Player) {
            standUpForRider();
        }

        // Sleeping / sitting cats must consume near-zero tick time.
        // Process hunger, energy regeneration, and skip all combat/talent environmental scans.
        if ((this.isOrderedToSit() || this.isSleeping()) && !this.isTwined()) {
            if (!this.level().isClientSide) {
                // Slower hunger drain when resting (3x slower); paused while the owner is offline (5.0)
                if (ownerOnline()) hungerTimer++;
                int happyEater = getTalentLevel(Talents.HAPPY_EATER);
                int rate = traitHungerRate((KittyTalentsConfig.COMMON.hungerTickRate.get() + (happyEater * 400)) * 3);
                tickLiving(false);
                if (hungerTimer >= rate) {
                    hungerTimer = 0;
                    if (this.satiety > 0.0F) {
                        this.satiety = Math.max(0.0F, this.satiety - 1.0F);
                    } else if (getHunger() > 0) {
                        setHunger(getHunger() - 1);
                    }
                }
                // Passive talents (owner auras, healing, self-repair) keep working while the cat rests.
                com.kittytalents.talent.effect.TalentEngine.tick(this, true);
            }
            return;
        }

        // Torch Kitty bioluminescent glow
        int torchLvl = getTalentLevel(Talents.TORCH_KITTY);
        if (torchLvl > 0 && this.level().isClientSide && this.level().getBrightness(LightLayer.BLOCK, this.blockPosition()) < 4) {
            if (this.random.nextInt(5) == 0) {
                this.level().addParticle(ParticleTypes.GLOW, this.getRandomX(0.5D), this.getY() + 0.4D, this.getRandomZ(0.5D), 0, 0.02D, 0);
            }
        }

        // Sky Feline flight particles
        if (getTalentLevel(Talents.SKY_FELINE) > 0 && !this.onGround()) {
            if (this.level().isClientSide && this.random.nextInt(3) == 0) {
                this.level().addParticle(ParticleTypes.END_ROD, this.getRandomX(0.5D), this.getY() + 0.3D, this.getRandomZ(0.5D), 0, 0.02D, 0);
            }
        }

        // Frenzy Aura particles
        if (frenzyTimer > 0) {
            frenzyTimer--;
            if (this.level().isClientSide && this.random.nextInt(2) == 0) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getRandomX(0.6D), this.getY() + 0.2D, this.getRandomZ(0.6D), 0, 0.05D, 0);
            }
        }

        if (frenzyCooldown > 0) {
            frenzyCooldown--;
        }

        if (!this.level().isClientSide) {

            // Hunger drain with Happy Eater reduction; paused while the owner is offline (5.0, servers)
            if (ownerOnline()) hungerTimer++;
            int happyEater = getTalentLevel(Talents.HAPPY_EATER);
            int rate = traitHungerRate(KittyTalentsConfig.COMMON.hungerTickRate.get() + (happyEater * 400));
            tickLiving(false);
            if (hungerTimer >= rate) {
                hungerTimer = 0;
                if (this.satiety > 0.0F) {
                    this.satiety = Math.max(0.0F, this.satiety - 1.0F);
                } else if (getHunger() > 0) {
                    setHunger(getHunger() - 1);
                } else {
                    this.hurt(this.damageSources().starve(), 1.0F);
                }
            }

            // Every talent's periodic behavior (and mastery) - Phase 4 TalentEngine; staggered per cat.
            com.kittytalents.talent.effect.TalentEngine.tick(this);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.tickCount < quietUntilTick) return null;
        return super.getAmbientSound();
    }

    public boolean canConsumeFrenzyMilk() {
        return frenzyCooldown <= 0;
    }

    public void triggerFrenzy(int durationTicks) {
        this.frenzyTimer = durationTicks;
        this.frenzyCooldown = durationTicks + 2400;
        this.incrementFrenzyActivations();
        syncStats();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult result = com.kittytalents.entity.interact.CatInteractions.handle(this, player, hand);
        return result != null ? result : super.mobInteract(player, hand);
    }

    public void openTalentScreen(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new CatTalentMenu(containerId, playerInventory, this),
                this.getName()
        ), buf -> buf.writeInt(this.getId()));
        com.kittytalents.network.PacketHandler.sendToPlayer(
                new com.kittytalents.network.PacketSyncTrustedPlayers(this.getId(), trust.view(), trust.roles()), player);
        syncEquipment(player);
        syncTalents(player);
        syncLoadout(player);
    }

    public void openPackScreen(ServerPlayer player) {
        if (getPackSlotCount() <= 0) {
            player.sendSystemMessage(Component.translatable("message.kittytalents.no_pack"));
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new CatPackMenu(containerId, playerInventory, this),
                Component.translatable("container.kittytalents.pack", this.getName())
        ), buf -> {
            buf.writeInt(this.getId());
            buf.writeByte(getPackSlotCount());
            buf.writeBoolean(false);
        });
    }

    /** The nine slots its guns load from (TaCZ). */
    public void openPouchScreen(ServerPlayer player) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) return;
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> CatPackMenu.pouch(containerId, playerInventory, this),
                Component.translatable("container.kittytalents.ammo_pouch", this.getName())
        ), buf -> {
            buf.writeInt(this.getId());
            buf.writeByte(getAmmoPouch().getContainerSize());
            buf.writeBoolean(true);
        });
    }

    // Statistics getters & helpers
    public int getTotalKills() { return stats.getTotalKills(); }
    public int getHostileKills() { return stats.getHostileKills(); }
    public int getPassiveKills() { return stats.getPassiveKills(); }
    public float getDamageDealt() { return stats.getDamageDealt(); }
    public float getDamageTaken() { return stats.getDamageTaken(); }
    public double getDistanceTraveled() { return stats.getDistanceTraveled(); }
    public int getFoodConsumed() { return stats.getFoodConsumed(); }
    public int getBlocksMined() { return stats.getBlocksMined(); }
    public void incrementBlocksMined() { stats.incrementBlocksMined(); }
    public int getPouncesPerformed() { return stats.getPouncesPerformed(); }
    public void incrementPounces() { stats.incrementPounces(); }
    public int getItemsRetrieved() { return stats.getItemsRetrieved(); }
    public void incrementItemsRetrieved() { stats.incrementItemsRetrieved(); }
    public int getCreepersScared() { return stats.getCreepersScared(); }
    public void incrementCreepersScared() { stats.incrementCreepersScared(); }
    public int getHealingProvided() { return stats.getHealingProvided(); }
    public void addHealingProvided(int amount) { stats.addHealingProvided(amount); }
    public int getTimesPet() { return stats.getTimesPet(); }
    public void incrementTimesPet() { stats.incrementTimesPet(); }
    public int getFrenzyActivations() { return stats.getFrenzyActivations(); }
    public void incrementFrenzyActivations() { stats.incrementFrenzyActivations(); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CatLevel", getCatLevel());
        tag.putInt("CatXp", getCatXp());
        tag.putBoolean("StartingPointsGranted", startingPointsGranted);
        tag.putInt("SkillPoints", getSkillPoints());
        tag.putInt("Hunger", getHunger());
        tag.putFloat("Satiety", satiety);
        tag.putInt(CatSchema.KEY_SCHEMA, CatSchema.CURRENT);
        tag.putString(CatSchema.KEY_MODE_NAME, getCatMode().name());
        if (modeAnchor != null) tag.put("ModeAnchor", com.kittytalents.util.NbtPos.write(modeAnchor));
        if (guardPost != null) tag.put("GuardPost", com.kittytalents.util.NbtPos.write(guardPost));
        if (guardedBaseId >= 0) tag.putInt("GuardedBaseId", guardedBaseId);
        if (spiritCatnipPrimed) tag.putBoolean(CatSchema.KEY_SPIRIT_PRIMED, true);
        tag.putBoolean("Incapacitated", isIncapacitated());
        tag.putInt("DownedTicks", downedTicks);
        if (kitten != null) {
            tag.put("Kitten", kitten.copy());
            tag.putInt("KittenTicks", kittenTicks);
        }
        tag.putString(com.kittytalents.core.persist.CatSchema.KEY_SKIN, getSkin());
        tag.putString("Trait", getTrait().id);
        tag.putBoolean("Captain", isCaptain());
        tag.putInt("Wisps", getWisps());
        tag.putString("PromotedRole", this.entityData.get(DATA_PROMOTED));
        tag.putInt("Bond", getBondPoints());
        care.save(tag);
        tag.putBoolean("DireAwakened", isDireAwakened());
        tag.putBoolean("Female", isFemale());
        tag.putBoolean("CosmeticsVisible", isCosmeticsVisible());
        tag.putString("CatVariant", getCatVariant().getId());
        tag.putString("VariantID", getCatVariant().getId());
        tag.putString("ProductionTier", getProductionTier().getId());
        tag.putString("MutationType", getMutation().name());
        tag.putInt("FrenzyTimer", frenzyTimer);
        tag.putInt("FrenzyCooldown", frenzyCooldown);

        if (homeBedPos != null) tag.put("HomeBedPos", com.kittytalents.util.NbtPos.write(homeBedPos));
        if (homeBedDimension != null && !homeBedDimension.isEmpty()) tag.putString("HomeBedDim", homeBedDimension);

        stats.save(tag);

        equipment.save(tag, this.registryAccess());
        combat.save(tag);
        tag.putInt("Energy", energy);

        trust.save(tag);
        talents.save(tag);
        com.kittytalents.talent.TalentRevisions.save(tag);
        tag.put("JobData", jobData.save(this.registryAccess()));
        if (generation > 0) tag.putLong(com.kittytalents.core.CatDirectory.KEY_GENERATION, generation);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean sitting = this.isOrderedToSit(); // setCatMode below makes the cat stand up
        // Forge kept addon data under "ForgeData"; NeoForge loads "NeoForgeData" only, so carry the old tag over.
        if (tag.contains("ForgeData")) getPersistentData().merge(tag.getCompound("ForgeData"));
        // Upgrade old saves in place before reading any field (NeoForgeData is already loaded into getPersistentData()).
        CatSchema.migrate(tag, getPersistentData());
        this.generation = tag.getLong(com.kittytalents.core.CatDirectory.KEY_GENERATION);
        if (tag.contains("CatLevel")) setCatLevel(tag.getInt("CatLevel"));
        setCatXp(tag.getInt("CatXp"));
        this.startingPointsGranted = tag.getBoolean("StartingPointsGranted");
        if (tag.contains("SkillPoints")) setSkillPoints(tag.getInt("SkillPoints"));
        if (tag.contains("Hunger")) setHunger(tag.getInt("Hunger"));
        this.satiety = tag.getFloat("Satiety");
        String savedMode = tag.getString(CatSchema.KEY_MODE_NAME);
        if (tag.contains(CatSchema.KEY_MODE_NAME)) setCatMode(CatMode.fromSavedName(savedMode));
        // Anchor after the mode: setCatMode would otherwise re-anchor to the load position.
        if (tag.contains("ModeAnchor")) this.modeAnchor = com.kittytalents.util.NbtPos.read(tag.getCompound("ModeAnchor"));
        this.guardPost = tag.contains("GuardPost") ? com.kittytalents.util.NbtPos.read(tag.getCompound("GuardPost")) : null;
        this.guardedBaseId = tag.contains("GuardedBaseId") ? tag.getInt("GuardedBaseId") : -1;
        this.spiritCatnipPrimed = tag.getBoolean(CatSchema.KEY_SPIRIT_PRIMED);
        if (tag.contains("Incapacitated")) setIncapacitated(tag.getBoolean("Incapacitated"));
        downedTicks = tag.getInt("DownedTicks");
        setKitten(tag.contains("Kitten") ? tag.getCompound("Kitten").copy() : null, tag.getInt("KittenTicks"));
        if (tag.contains(com.kittytalents.core.persist.CatSchema.KEY_SKIN)) setSkin(tag.getString(com.kittytalents.core.persist.CatSchema.KEY_SKIN));
        // 4.0 Phase 6: saves from before 4.0 have no trait: roll one now. Bond starts at 0.
        this.entityData.set(DATA_CAPTAIN, tag.getBoolean("Captain"));
        setWisps(tag.getInt("Wisps"));
        this.entityData.set(DATA_PROMOTED, tag.getString("PromotedRole"));
        if (tag.contains("Trait")) this.entityData.set(DATA_TRAIT, com.kittytalents.core.living.CatTrait.byId(tag.getString("Trait")).id);
        else this.entityData.set(DATA_TRAIT, com.kittytalents.core.living.CatTrait.roll(this.random).id);
        this.entityData.set(DATA_BOND, Math.max(0, tag.getInt("Bond")));
        care.load(tag);
        this.entityData.set(DATA_GROWTH, com.kittytalents.core.living.GrowthStage.ofAge(getAge()).ordinal());
        if (tag.contains("DireAwakened")) setDireAwakened(tag.getBoolean("DireAwakened"));
        if (tag.contains("Female")) setFemale(tag.getBoolean("Female"));
        if (tag.contains("CosmeticsVisible")) setCosmeticsVisible(tag.getBoolean("CosmeticsVisible"));
        if (tag.contains("VariantID")) setCatVariant(CatVariant.fromId(tag.getString("VariantID")));
        else if (tag.contains("CatVariant")) setCatVariant(CatVariant.fromId(tag.getString("CatVariant")));
        if (tag.contains("ProductionTier")) setProductionTier(ProductionTier.fromId(tag.getString("ProductionTier")));
        else if (tag.contains("ResourceType")) setProductionTier(ProductionTier.fromId(tag.getString("ResourceType")));
        if (tag.contains("MutationType")) setMutation(CatBreedingManager.MutationType.fromString(tag.getString("MutationType")));
        if (tag.contains("FrenzyTimer")) this.frenzyTimer = tag.getInt("FrenzyTimer");
        if (tag.contains("FrenzyCooldown")) this.frenzyCooldown = tag.getInt("FrenzyCooldown");

        if (tag.contains("HomeBedPos")) this.homeBedPos = com.kittytalents.util.NbtPos.read(tag.getCompound("HomeBedPos"));
        if (tag.contains("HomeBedDim")) this.homeBedDimension = tag.getString("HomeBedDim");

        stats.load(tag);

        equipment.load(tag, this.registryAccess());
        combat.load(tag);
        if (tag.contains("Energy")) setEnergy(tag.getInt("Energy"));

        trust.load(tag);
        talents.load(tag);
        if (!this.level().isClientSide) com.kittytalents.talent.TalentRevisions.apply(this, tag);
        if (tag.contains("JobData", Tag.TAG_COMPOUND)) {
            jobData.load(tag.getCompound("JobData"), this.registryAccess());
        }
        // Migrate legacy FARM / MINE / FISH modes to WORK + corresponding CatJob
        com.kittytalents.work.CatJob legacyJob = switch (savedMode.toUpperCase(java.util.Locale.ROOT)) {
            case "FARM" -> com.kittytalents.work.CatJob.FARMER;
            case "MINE" -> com.kittytalents.work.CatJob.MINER;
            case "FISH" -> com.kittytalents.work.CatJob.FISHER;
            default -> null;
        };
        if (legacyJob != null) {
            setCatMode(CatMode.WORK);
            setCatJob(legacyJob);
        } else {
            this.entityData.set(DATA_JOB, (byte) jobData.getJob().ordinal());
            this.entityData.set(DATA_CLOCKED_IN, jobData.isClockedIn());
            this.entityData.set(DATA_WORK_STATUS, jobData.getStatusMessage());
            this.entityData.set(DATA_STOCK_LIMIT, jobData.getStockTarget());
        }
        if (sitting) {
            this.setOrderedToSit(true);
            this.setInSittingPose(true);
        }
        updateAttributes();
        this.refreshDimensions();
        // Cats tamed before the starting pool existed get it once (the flag is saved afterwards).
        grantStartingPoints();
    }

    @Override
    public void die(DamageSource cause) {
        if (!this.level().isClientSide) {
            if (surviveDeath(cause)) return;
            if (isTwined()) TwineManager.endForCat(this, "Your cat has fallen - untwined.");
            dropAllGear(true); // emptied, or vanilla's own equipment drops could drop a piece a second time
        }
        super.die(cause);
    }

    /**
     * Drops everything the cat carries: weapon, tool, armor, accessory, toy, cosmetics, pack and ammo pouch.
     * @param clear also empty the slots (5.0: a cat turned back into a vanilla cat keeps no Kitty Talents gear)
     */
    public void dropAllGear(boolean clear) {
        if (this.level().isClientSide) return;
        Containers.dropContents(this.level(), this, equipment.pack());
        Containers.dropContents(this.level(), this, equipment.ammoPouch());
        for (CatEquipment.Slot slot : CatEquipment.Slot.values()) {
            ItemStack st = equipment.get(slot);
            if (!st.isEmpty()) Containers.dropItemStack(this.level(), this.getX(), this.getY(), this.getZ(), st.copy());
        }
        if (!getCarriedToy().isEmpty()) Containers.dropItemStack(this.level(), this.getX(), this.getY(), this.getZ(), getCarriedToy().copy());
        for (int ci = 0; ci < CatEquipment.COSMETIC_SLOTS; ci++) {
            ItemStack cosmetic = getCosmeticSlot(ci);
            if (!cosmetic.isEmpty()) Containers.dropItemStack(this.level(), this.getX(), this.getY(), this.getZ(), cosmetic.copy());
        }
        if (clear) {
            equipment.pack().clearContent();
            equipment.ammoPouch().clearContent();
            for (CatEquipment.Slot slot : CatEquipment.Slot.values()) equipment.set(slot, ItemStack.EMPTY);
            for (int ci = 0; ci < CatEquipment.COSMETIC_SLOTS; ci++) equipment.setCosmetic(ci, ItemStack.EMPTY);
            setCarriedToy(ItemStack.EMPTY);
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModItems.BREEDING_CATNIP.get()) || stack.is(ModItems.SPIRIT_CATNIP.get());
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal otherAnimal) {
        if (otherAnimal == this) return false;
        if (!(otherAnimal instanceof TalentedCat otherCat)) return false;
        if (!this.isInLove() || !otherCat.isInLove()) return false;
        if (this.isExpecting() || otherCat.isExpecting()) return false;
        return !this.isOrderedToSit() && !otherCat.isOrderedToSit();
    }

    /** The kitten on the way, as saved entity data (rolled when the cats bred), and the ticks until its birth. */
    @Nullable
    private CompoundTag kitten;
    private int kittenTicks;

    public boolean isExpecting() { return getKittenSeconds() > 0; }

    /** Seconds until the birth, on both sides; 0 when no kitten is on the way. */
    public int getKittenSeconds() { return this.entityData.get(DATA_KITTEN_SECONDS); }

    public void setKitten(@Nullable CompoundTag child, int ticks) {
        this.kitten = child;
        this.kittenTicks = child == null ? 0 : Math.max(1, ticks);
        this.entityData.set(DATA_KITTEN_SECONDS, child == null ? 0 : (kittenTicks + 19) / 20);
    }

    /** As in vanilla, but the mother carries the kitten for a while ({@code kittenSeconds}) instead of dropping it at once. */
    @Override
    public void spawnChildFromBreeding(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.animal.Animal partner) {
        int seconds = com.kittytalents.config.KittyTalentsConfig.COMMON.kittenSeconds.get();
        if (seconds <= 0) {
            super.spawnChildFromBreeding(level, partner);
            return;
        }
        var event = new net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent(this, partner, getBreedOffspring(level, partner));
        boolean cancelled = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled();
        var child = event.getChild();
        if (cancelled) {
            this.setAge(6000);
            partner.setAge(6000);
            this.resetLove();
            partner.resetLove();
            return;
        }
        if (child == null) return;
        child.setBaby(true);
        TalentedCat mother = !this.isFemale() && partner instanceof TalentedCat other && other.isFemale() ? other : this;
        CompoundTag saved = new CompoundTag();
        if (!child.save(saved)) return;
        // Saving it put it in the cat list, where it could be rebuilt into a second kitten.
        com.kittytalents.core.CatDirectory.get(level).forget(child.getUUID());
        mother.setKitten(saved, seconds * 20);
        this.finalizeSpawnChildFromBreeding(level, partner, child);
        if (mother.getOwner() instanceof Player owner) {
            owner.sendSystemMessage(Component.translatable("message.kittytalents.expecting", mother.getName(), com.kittytalents.util.TimeText.clock(seconds)));
        }
    }

    private void giveBirth(net.minecraft.server.level.ServerLevel level) {
        CompoundTag saved = this.kitten;
        setKitten(null, 0);
        if (saved == null) return;
        saved.remove("UUID"); // a cat rebuilt from an older save must not bring the same kitten twice
        net.minecraft.world.entity.Entity child = net.minecraft.world.entity.EntityType.loadEntityRecursive(saved, level, e -> {
            e.moveTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
            return e;
        });
        if (child == null) return;
        level.addFreshEntityWithPassengers(child);
        level.broadcastEntityEvent(this, (byte) 18); // hearts
        this.playSound(net.minecraft.sounds.SoundEvents.CAT_PURREOW, 1.0F, 1.3F);
        if (this.getOwner() instanceof Player owner) {
            owner.sendSystemMessage(Component.translatable("message.kittytalents.kitten_born", this.getName()));
        }
    }

    @Nullable
    @Override
    public Cat getBreedOffspring(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.AgeableMob otherParent) {
        TalentedCat child = com.kittytalents.registry.ModEntities.TALENTED_CAT.get().create(level);
        if (child != null) {
            UUID owner = this.getOwnerUUID();
            if (owner != null) {
                child.setOwnerUUID(owner);
                child.setTame(true, true);
                child.grantStartingPoints(); // tame(player) does this for other cats
            }
            boolean spiritUsed = this.isSpiritCatnipPrimed() ||
                    (otherParent instanceof TalentedCat o && o.isSpiritCatnipPrimed());
            this.setSpiritCatnipPrimed(false);
            if (otherParent instanceof TalentedCat o) {
                o.setSpiritCatnipPrimed(false);
            }

            if (otherParent instanceof TalentedCat otherCat) {
                ProductionTier childTier = CatBreedingManager.getChildTier(this.getProductionTier(), otherCat.getProductionTier());
                CatVariant childVariant = CatBreedingManager.getChildVariant(this.getCatVariant(), otherCat.getCatVariant(), childTier);
                child.setCatVariant(childVariant);
                child.setProductionTier(childTier);
                child.setSkin(this.random.nextBoolean() ? this.getSkin() : otherCat.getSkin());
                child.setFemale(this.random.nextBoolean());
                child.setTrait(com.kittytalents.core.living.CatTrait.inherit(this.getTrait(), otherCat.getTrait(), this.random));
                inheritTalentRank(child, this.random.nextBoolean() ? this : otherCat, this.random.nextBoolean() ? otherCat : this);
                if (spiritUsed) {
                    child.setMutation(CatBreedingManager.MutationType.NEKOMATA);
                } else {
                    CatBreedingManager.MutationType mutation = CatBreedingManager.calculateMutation(this, otherCat, false);
                    child.setMutation(mutation);
                }
            } else {
                child.setCatVariant(this.getCatVariant());
                child.setProductionTier(this.getProductionTier());
                child.setSkin(this.getSkin());
                child.setTrait(com.kittytalents.core.living.CatTrait.inherit(this.getTrait(), this.getTrait(), this.random));
                inheritTalentRank(child, this, this);
                if (spiritUsed) child.setMutation(CatBreedingManager.MutationType.NEKOMATA);
            }
            child.entityData.set(DATA_GROWTH, com.kittytalents.core.living.GrowthStage.NEWBORN.ordinal());
        }
        return child;
    }

    /** A kitten is born with rank 1 in one talent a parent has trained (not Dire talents, not the free standard ones). */
    private static void inheritTalentRank(TalentedCat child, TalentedCat first, TalentedCat second) {
        for (TalentedCat parent : new TalentedCat[]{first, second}) {
            java.util.List<Talent> trained = new java.util.ArrayList<>();
            for (Talent t : Talents.getAll()) {
                if (!t.isStandard() && !t.requiresDireTreat() && t.isAvailable() && parent.getTalentLevel(t) > 0) trained.add(t);
            }
            if (!trained.isEmpty()) {
                child.setTalentLevel(trained.get(parent.getRandom().nextInt(trained.size())), 1);
                return;
            }
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        spawnData = super.finalizeSpawn(level, difficulty, reason, spawnData);

        // Randomize gender
        this.setFemale(this.random.nextBoolean());
        rollTraitIfNone();

        // Randomize appearance: pick from CatVariant or custom skins
        if (this.random.nextFloat() < 0.70F) {
            int vanillaSkin = this.random.nextInt(11);
            this.setSkin(com.kittytalents.core.persist.CatSchema.legacySkin(vanillaSkin));
            this.setCatVariant(CatVariant.values()[vanillaSkin]);
        } else if (this.random.nextFloat() < 0.85F) {
            int specialSkin = 11 + this.random.nextInt(6); // 11..16
            this.setSkin(com.kittytalents.core.persist.CatSchema.legacySkin(specialSkin));
            if (specialSkin == 11) this.setCatVariant(CatVariant.TIGER);
            else if (specialSkin == 12) this.setCatVariant(CatVariant.SNOW_LEOPARD);
            else if (specialSkin == 13) this.setCatVariant(CatVariant.VOID_ENDER);
            else if (specialSkin == 14) this.setCatVariant(CatVariant.GOLDEN_MANEKI);
            else if (specialSkin == 15) this.setCatVariant(CatVariant.GHOST_PHANTOM);
            else if (specialSkin == 16) this.setCatVariant(CatVariant.PANTHER);
        } else {
            CatVariant[] allVariants = CatVariant.values();
            this.setCatVariant(allVariants[this.random.nextInt(allVariants.length)]);
        }

        // Untamed cats default to wander mode
        if (!this.isTame()) {
            this.setCatMode(CatMode.WANDER);
            this.setOrderedToSit(false);
        }

        // Apply Neko Night bonuses if active
        com.kittytalents.event.NekoNightManager.applyNekoNightBonuses(this);

        return spawnData;
    }
}
