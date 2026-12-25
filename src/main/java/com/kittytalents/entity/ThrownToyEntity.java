package com.kittytalents.entity;

import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class ThrownToyEntity extends ThrowableItemProjectile {
    private int groundTicks = 0;

    public ThrownToyEntity(EntityType<? extends ThrownToyEntity> type, Level level) {
        super(type, level);
    }

    public ThrownToyEntity(Level level, LivingEntity shooter) {
        super(ModEntities.THROWN_TOY.get(), shooter, level, new net.minecraft.world.item.ItemStack(ModItems.YARN_BALL.get()));
    }

    public ThrownToyEntity(Level level, double x, double y, double z) {
        super(ModEntities.THROWN_TOY.get(), x, y, z, level, new net.minecraft.world.item.ItemStack(ModItems.YARN_BALL.get()));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.YARN_BALL.get();
    }

    /** A toy that hit a block stays there until a cat takes it, or turns back into an item after 30 seconds. */
    private boolean landed;
    private static final int LANDED_TICKS = 600;

    public boolean hasLanded() { return landed; }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level().isClientSide()) return;
        if (hitResult.getType() == HitResult.Type.BLOCK) {
            // Projectiles are never "on the ground"; left alone it kept its small downward speed and sank through the floor.
            landed = true;
            var at = hitResult.getLocation();
            this.setPos(at.x, at.y, at.z);
            this.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            this.setNoGravity(true);
            this.needsSync = true;
        } else {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.2D, 0.1D, 0.2D));
        }
    }

    @Override
    public void tick() {
        if (landed) {
            this.baseTick();
            if (!this.level().isClientSide() && ++groundTicks > LANDED_TICKS) {
                this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY() + 0.1D, this.getZ(), this.getItem()));
                this.discard();
            }
            return;
        }
        super.tick();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Landed", landed);
        tag.putInt("GroundTicks", groundTicks);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        super.readAdditionalSaveData(tag);
        landed = tag.getBooleanOr("Landed", false);
        groundTicks = tag.getIntOr("GroundTicks", 0);
    }
}
