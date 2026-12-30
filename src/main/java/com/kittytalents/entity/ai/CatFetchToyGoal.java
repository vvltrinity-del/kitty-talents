package com.kittytalents.entity.ai;

import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.ThrownToyEntity;
import com.kittytalents.talent.Talents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;

public class CatFetchToyGoal extends Goal {
    private final TalentedCat cat;
    private Entity targetEntity;
    private int fetchCooldown = 0;
    private int navCooldown = 0;
    private final com.kittytalents.ai.SkipList<java.util.UUID> unreachable = new com.kittytalents.ai.SkipList<>();
    private double bestDist = Double.MAX_VALUE;
    private int stuckTicks;

    public CatFetchToyGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cat.isTwined() || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()) return false;
        if (cat.getCatMode() == CatMode.DOCILE || cat.getCatMode() == CatMode.STAY) return false;
        if (fetchCooldown > 0) {
            fetchCooldown--;
            return false;
        }

        if (!cat.getCarriedToy().isEmpty()) return true;
        if (!com.kittytalents.ai.SkipList.canLookForPath(cat)) return false;
        // Nobody to bring it to: a tamed cat would pick the same thing up and drop it again, forever.
        boolean ownerHere = cat.getOwner() instanceof Player p && p.level() == cat.level();
        if (cat.isTame() && !ownerHere) return false;
        if (ownerHere && ownerLeft()) return false;

        // Fetch thrown toys
        if (pick(cat.level().getEntitiesOfClass(ThrownToyEntity.class, new AABB(cat.blockPosition()).inflate(16.0D)))) return true;

        // In FETCH mode or with PAW_RETRIEVER talent, fetch dropped items
        return ownerHere && (cat.getCatMode() == CatMode.FETCH || cat.getTalentLevel(Talents.PAW_RETRIEVER) > 0)
                && pick(cat.level().getEntitiesOfClass(ItemEntity.class, new AABB(cat.blockPosition()).inflate(12.0D),
                        i -> i.isAlive() && !i.getItem().isEmpty() && !com.kittytalents.core.LootPaws.isLoot(i)));
    }

    /** The nearest one the cat can walk to. What it can't reach is left alone for a while, so this stays cheap. */
    private boolean pick(List<? extends Entity> things) {
        long now = cat.level().getGameTime();
        Entity best = things.stream().filter(t -> !unreachable.has(t.getUUID(), now))
                .min(java.util.Comparator.comparingDouble(cat::distanceToSqr)).orElse(null);
        if (best == null) return false;
        if (cat.distanceToSqr(best) >= 3.0D && !com.kittytalents.ai.SkipList.canReach(cat, best.blockPosition(), 1.5D)) {
            unreachable.add(best.getUUID(), now, 600);
            return false;
        }
        targetEntity = best;
        return true;
    }

    /** A following cat doesn't let its owner walk away for a stick. */
    private boolean ownerLeft() {
        return cat.getCatMode().followsOwner() && cat.getOwner() != null && cat.distanceToSqr(cat.getOwner()) > 20.0D * 20.0D;
    }

    /** False after 8 seconds without getting closer. */
    private boolean gettingCloser(Entity to) {
        double d = cat.distanceTo(to);
        if (d < bestDist - 0.5D) {
            bestDist = d;
            stuckTicks = 0;
            return true;
        }
        return ++stuckTicks < 80;
    }

    private void dropCarried() {
        cat.level().addFreshEntity(new ItemEntity(cat.level(), cat.getX(), cat.getY(), cat.getZ(), cat.getCarriedToy().copy()));
        cat.setCarriedToy(ItemStack.EMPTY);
        fetchCooldown = 100;
    }

    @Override
    public void start() {
        navCooldown = 0;
        bestDist = Double.MAX_VALUE;
        stuckTicks = 0;
        if (targetEntity != null && cat.getCarriedToy().isEmpty()) {
            cat.getNavigation().moveTo(targetEntity, 1.45D);
        }
    }

    @Override
    public void tick() {
        ItemStack carried = cat.getCarriedToy();
        if (!carried.isEmpty()) {
            // Return item to owner!
            if (cat.getOwner() instanceof Player owner && owner.level() == cat.level() && gettingCloser(owner)) {
                navCooldown++;
                if (navCooldown >= 15 || cat.getNavigation().isDone()) {
                    navCooldown = 0;
                    cat.getNavigation().moveTo(owner, 1.35D);
                }
                if (cat.distanceToSqr(owner) < 6.0D) {
                    // Drop item at owner's feet
                    dropCarried();
                    cat.playSound(com.kittytalents.util.CatSounds.purreow(), 1.0F, 1.2F);
                    if (cat.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.5D, cat.getZ(), 2, 0.1D, 0.1D, 0.1D, 0.02D);
                    }
                }
            } else {
                dropCarried();
            }
            return;
        }

        if (targetEntity == null || !targetEntity.isAlive()) return;
        if (ownerLeft() || !gettingCloser(targetEntity)) {
            unreachable.add(targetEntity.getUUID(), cat.level().getGameTime(), 600);
            targetEntity = null; // ends the goal
            return;
        }

        navCooldown++;
        if (navCooldown >= 15 || cat.getNavigation().isDone()) {
            navCooldown = 0;
            cat.getNavigation().moveTo(targetEntity, 1.45D);
        }

        if (cat.distanceToSqr(targetEntity) < 3.0D) {
            // Pounce and grab!
            cat.playSound(SoundEvents.FOX_BITE, 1.0F, 1.2F);
            cat.playSound(com.kittytalents.util.CatSounds.purr(), 1.0F, 1.0F);
            if (cat.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cat.getX(), cat.getY() + 0.3D, cat.getZ(), 3, 0.1D, 0.1D, 0.1D, 0.02D);
            }

            if (targetEntity instanceof ThrownToyEntity toy) {
                cat.setCarriedToy(toy.getItem().copy());
                toy.discard();
            } else if (targetEntity instanceof ItemEntity itemEntity) {
                cat.setCarriedToy(itemEntity.getItem().copy());
                itemEntity.discard();
            }
            targetEntity = null;
            bestDist = Double.MAX_VALUE; // now back to the owner
            stuckTicks = 0;
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (cat.isTwined() || cat.isIncapacitated() || cat.isOrderedToSit() || cat.isSleeping()) return false;
        return !cat.getCarriedToy().isEmpty() || (targetEntity != null && targetEntity.isAlive());
    }

    @Override
    public void stop() {
        targetEntity = null;
        navCooldown = 0;
    }
}
