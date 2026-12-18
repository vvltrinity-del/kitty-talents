"""Hand port of TalentedCat to Minecraft 26.3 (one-off; each replacement must match exactly once)."""
from pathlib import Path

P = Path(__file__).resolve().parents[2] / "src/main/java/com/kittytalents/entity/TalentedCat.java"
s = P.read_text(encoding="utf-8")


def rep(old, new, count=1):
    global s
    n = s.count(old)
    if n != count:
        raise SystemExit(f"expected {count}x, found {n}x: {old[:80]!r}")
    s = s.replace(old, new)


# ---- imports
rep("import net.minecraft.nbt.NbtUtils;\n", "")
rep("import net.minecraft.world.item.ArmorItem;\n", "")
rep("import org.jetbrains.annotations.Nullable;\n",
    "import net.minecraft.world.level.storage.ValueInput;\nimport net.minecraft.world.level.storage.ValueOutput;\n"
    "import com.kittytalents.util.GearCompat;\nimport org.jetbrains.annotations.Nullable;\n")

# ---- synced statuses: no COMPOUND_TAG serializer any more; sync the SNBT text and parse it on read
rep("""    private static final EntityDataAccessor<net.minecraft.nbt.CompoundTag> DATA_STATUSES =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.COMPOUND_TAG);""",
    """    private static final EntityDataAccessor<String> DATA_STATUSES =
            SynchedEntityData.defineId(TalentedCat.class, EntityDataSerializers.STRING);""")
rep("""    public net.minecraft.nbt.CompoundTag getSyncedStatuses() { return this.entityData.get(DATA_STATUSES); }
    public void setSyncedStatuses(net.minecraft.nbt.CompoundTag view) { this.entityData.set(DATA_STATUSES, view); }""",
    """    private String statusesText = "";
    private net.minecraft.nbt.CompoundTag statusesView = new net.minecraft.nbt.CompoundTag();

    public net.minecraft.nbt.CompoundTag getSyncedStatuses() {
        String text = this.entityData.get(DATA_STATUSES);
        if (!text.equals(statusesText)) {
            statusesText = text;
            try {
                statusesView = text.isEmpty() ? new net.minecraft.nbt.CompoundTag() : net.minecraft.nbt.TagParser.parseCompoundFully(text);
            } catch (Exception e) {
                statusesView = new net.minecraft.nbt.CompoundTag();
            }
        }
        return statusesView;
    }

    public void setSyncedStatuses(net.minecraft.nbt.CompoundTag view) {
        this.entityData.set(DATA_STATUSES, view == null || view.isEmpty() ? "" : view.toString());
    }""")

# ---- owner (26.x stores an EntityReference)
rep("""    public TalentedCat(EntityType<? extends Cat> entityType, Level level) {""",
    """    /** 1.20.1's TamableAnimal#getOwnerUUID, kept so the rest of the mod reads the same. */
    @Nullable
    public UUID getOwnerUUID() {
        var ref = this.getOwnerReference();
        return ref == null ? null : ref.getUUID();
    }

    public void setOwnerUUID(@Nullable UUID id) {
        this.setOwnerReference(id == null ? null : net.minecraft.world.entity.EntityReference.of(id));
    }

    public TalentedCat(EntityType<? extends Cat> entityType, Level level) {""")
rep("""            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);""", """            nav.setCanOpenDoors(true);
            nav.getNodeEvaluator().setCanPassDoors(true);""")

# ---- synced data
rep("""    protected void defineSynchedData() {
        super.defineSynchedData();""", """    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);""")
s = s.replace("        this.entityData.define(", "        builder.define(")
rep("builder.define(DATA_STATUSES, new net.minecraft.nbt.CompoundTag());", 'builder.define(DATA_STATUSES, "");')

rep("this.getServer() == null) return true;", "this.level().getServer() == null) return true;")
rep("ownerOnlineCache = this.getServer().getPlayerList()", "ownerOnlineCache = this.level().getServer().getPlayerList()")

# ---- growth scale: getScale() is final now; the age scale feeds both size and rendering
rep("""    @Override
    public float getScale() {
        return getGrowthStage().scale();
    }""", """    @Override
    public float getAgeScale() {
        return getGrowthStage().scale();
    }""")

# ---- tools
rep("""            if (getEquippedTool().getItem() instanceof net.minecraft.world.item.DiggerItem digger) {
                if (digger.isCorrectToolForDrops(state)) {
                    this.level().destroyBlock(frontPos, true, this);
                    getEquippedTool().hurtAndBreak(1, this, c -> {
                        c.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                        c.setEquippedTool(ItemStack.EMPTY);
                    });""", """            if (GearCompat.isDigger(getEquippedTool())) {
                if (getEquippedTool().isCorrectToolForDrops(state)) {
                    this.level().destroyBlock(frontPos, true, this);
                    GearCompat.damage(this, getEquippedTool(), 1, () -> {
                        this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                        this.setEquippedTool(ItemStack.EMPTY);
                    });""")

# eye height moves into the dimensions
rep("""    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.85F;
    }

""", "")
rep("""    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(getCatScale());
    }""", """    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions d = super.getDefaultDimensions(pose).scale(getCatScale());
        return d.withEyeHeight(d.height() * 0.85F);
    }""")

# client-only lookups (DistExecutor is gone; these branches only run on the client)
rep("""            return net.minecraftforge.fml.DistExecutor.unsafeCallWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.kittytalents.client.twine.ClientTwineState.bodyPosition());""",
    """            return com.kittytalents.client.twine.ClientTwineState.bodyPosition();""")

rep("""    public void customServerAiStep() {""", """    protected void customServerAiStep(ServerLevel level) {""")
rep("""        super.customServerAiStep();""", """        super.customServerAiStep(level);""")

# ---- armor
rep("""        if (stack.getItem() instanceof ArmorItem armor) {
            int slot = switch (armor.getType()) {
                case HELMET -> 1;
                case CHESTPLATE -> 2;
                case LEGGINGS -> 3;
                case BOOTS -> 4;
            };
            if (slot > 0) {""", """        if (GearCompat.isArmor(stack)) {
            int slot = GearCompat.armorSlot(stack);
            if (slot > 0) {""")
rep("""                } else if (current.getItem() instanceof ArmorItem curArmor && armor.getDefense() > curArmor.getDefense()) {""",
    """                } else if (GearCompat.isArmor(current) && GearCompat.armor(stack) > GearCompat.armor(current)) {""")
rep("""            stack.getItem() instanceof net.minecraft.world.item.SwordItem ||""", """            GearCompat.isSword(stack) ||""")
rep("""        if (stack.getItem() instanceof net.minecraft.world.item.DiggerItem ||""", """        if (GearCompat.isDigger(stack) ||""")
rep("""            if (getArmorSlotItem(i).getItem() instanceof ArmorItem armorItem) {
                t.armor += armorItem.getDefense();
                t.armorToughness += armorItem.getToughness();
            }""", """            ItemStack armorItem = getArmorSlotItem(i);
            if (GearCompat.isArmor(armorItem)) {
                t.armor += GearCompat.armor(armorItem);
                t.armorToughness += GearCompat.toughness(armorItem);
            }""")
rep("""    private void setBase(net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {""",
    """    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {""")

rep("""    public boolean causeFallDamage(float distance, float damageMultiplier, DamageSource source) {""",
    """    public boolean causeFallDamage(double distance, float damageMultiplier, DamageSource source) {""")

# ---- melee
rep("""    public boolean doHurtTarget(Entity entity) {""", """    public boolean doHurtTarget(ServerLevel level, Entity entity) {""")
rep("""            damage += 4.0F;
            if (entity instanceof LivingEntity livingTarget) {
                damage += net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(getEquippedWeapon(), livingTarget.getMobType());
                int fireAspect = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT, getEquippedWeapon());
                if (fireAspect > 0) {
                    livingTarget.igniteForSeconds(fireAspect * 4);
                }
                int knockback = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK, getEquippedWeapon());
                if (knockback > 0) {
                    livingTarget.knockback(knockback * 0.5F, (double) net.minecraft.util.Mth.sin(this.getYRot() * ((float) Math.PI / 180F)), (double) (-net.minecraft.util.Mth.cos(this.getYRot() * ((float) Math.PI / 180F))));
                }
            }
            if (!this.level().isClientSide()) {
                getEquippedWeapon().hurtAndBreak(1, this, (cat) -> {
                    this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                    equipment.set(CatEquipment.Slot.WEAPON, ItemStack.EMPTY);
                    syncEquipment();
                });
            }""", """            damage += 4.0F;
            // Sharpness, Smite, Bane... (fire aspect and knockback apply after the hit, below).
            damage = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(level, getEquippedWeapon(), entity,
                    this.damageSources().mobAttack(this), damage);
            GearCompat.damage(this, getEquippedWeapon(), 1, () -> {
                this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                equipment.set(CatEquipment.Slot.WEAPON, ItemStack.EMPTY);
                syncEquipment();
            });""")
rep("""        boolean hurt = entity.hurt(this.damageSources().mobAttack(this), damage);
        if (hurt) {""", """        DamageSource attack = this.damageSources().mobAttack(this);
        boolean hurt = entity.hurtServer(level, attack, damage);
        if (hurt) {
            if (!getEquippedWeapon().isEmpty()) {
                net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffectsWithItemSource(level, entity, attack, getEquippedWeapon());
            }""")
rep("""                doHurtTarget(entity);
                this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP""", """                doHurtTarget(level, entity);
                this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP""")

# ---- incoming damage
rep("""    public boolean hurt(DamageSource source, float amount) {
        // Void / kill damage must always apply, otherwise a downed cat below the world falls forever.
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }""", """    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // Void / kill damage must always apply, otherwise a downed cat below the world falls forever.
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(level, source, amount);
        }""")
rep("""                    final int slot = i;
                    stack.hurtAndBreak(1, this, (cat) -> {
                        cat.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                        cat.setArmorSlotItem(slot, ItemStack.EMPTY);
                    });""", """                    final int slot = i;
                    GearCompat.damage(this, stack, 1, () -> {
                        this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                        this.setArmorSlotItem(slot, ItemStack.EMPTY);
                    });""")
rep("""        return super.hurt(source, amount);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {""", """        return super.hurtServer(level, source, amount);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {""")

# ---- client authority: replaces 1.20.1's lerpTo / lerpHeadTo / aiStep lerp overrides and isControlledByLocalInstance.
start = s.index("    @Override\n    public void lerpTo(double x, double y, double z")
end = s.index("    /** Set by the stress tests on the cats they spawn")
s = s[:start] + s[end:]
rep("""    @Override
    public void aiStep() {
        if (this.level().isClientSide() && this.isControlledByLocalInstance()) {
            this.lerpSteps = 0;
            this.lerpHeadSteps = 0;
        }
        super.aiStep();
    }

""", "")
rep("""    @Override
    public boolean isControlledByLocalInstance() {
        if (this.level().isClientSide()) {
            if (isTwined()) {
                return net.minecraftforge.fml.DistExecutor.unsafeCallWhenOn(
                        net.minecraftforge.api.distmarker.Dist.CLIENT,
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

    @Override
    public double getPassengersRidingOffset() {
        return (double) this.getDimensions(this.getPose()).height * 0.75D;
    }""", """    /** The Twined player's client moves this cat itself (like a ridden horse); other clients interpolate. */
    @Override
    protected boolean isLocalClientAuthoritative() {
        if (isTwined()) return com.kittytalents.client.twine.ClientTwineState.isTwinedWith(this.getId());
        return super.isLocalClientAuthoritative();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0.0D, dimensions.height() * 0.75D, 0.0D);
    }""")

rep("""                    this.kill();""", """                    this.kill((ServerLevel) this.level());""")

# ---- saving
rep("""    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);""", """    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();""")
rep("""        tag.put("JobData", jobData.save());
    }""", """        tag.put("JobData", jobData.save());
        com.kittytalents.util.NbtCompat.write(output, tag);
    }""")
rep("""    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);""", """    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = com.kittytalents.util.NbtCompat.read(input);""")

# ---- breeding / spawning
rep("""        TalentedCat child = com.kittytalents.registry.ModEntities.TALENTED_CAT.get().create(level);""",
    """        TalentedCat child = com.kittytalents.registry.ModEntities.TALENTED_CAT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);""")
rep("""                child.setTame(true);""", """                child.setTame(true, false);""")
rep("""    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        spawnData = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);""",
    """    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData spawnData) {
        spawnData = super.finalizeSpawn(level, difficulty, reason, spawnData);""")

P.write_text(s, encoding="utf-8")
print("TalentedCat ported")
