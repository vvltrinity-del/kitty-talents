package com.kittytalents.work.jobs;

import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.work.AbstractCatJobGoal;
import com.kittytalents.work.CatJob;
import com.kittytalents.work.WorkInventoryHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class RancherJobGoal extends AbstractCatJobGoal {
    /** What the cat walked over for. It does that or nothing: a cow that no longer needs feeding must not be culled instead. */
    private enum Action { PICK_UP, SHEAR, BREED, CULL }

    @Nullable
    private Animal targetAnimal = null;
    private Action action = Action.PICK_UP;

    public RancherJobGoal(TalentedCat cat) {
        super(cat, CatJob.RANCHER);
    }

    @Override
    protected int getBaseTaskDurationTicks() {
        return 25;
    }

    @Override
    protected double getInteractReachSqr() {
        return 9.0D;
    }

    @Override
    protected boolean scansArea() {
        return false;
    }

    private boolean wanted(ItemEntity ie) {
        return ie.isAlive() && cat.getJobData().getFilter().matches(ie.getItem()) && WorkInventoryHelper.hasRoomInCatPack(cat, ie.getItem());
    }

    private BlockPos go(Action what, Animal animal) {
        action = what;
        targetAnimal = animal;
        return animal.blockPosition();
    }

    /** Farm animals only: nobody's pet, nothing with a name or on a lead. */
    private static boolean mayCull(Animal a) {
        return a.isAlive() && !a.isBaby() && !a.hasCustomName() && !a.isLeashed()
                && !(a instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame())
                && !(a instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse && horse.isTamed());
    }

    private static final java.util.Set<net.minecraft.world.item.Item> FEED = java.util.Set.of(net.minecraft.world.item.Items.WHEAT, net.minecraft.world.item.Items.CARROT,
            net.minecraft.world.item.Items.POTATO, net.minecraft.world.item.Items.BEETROOT, net.minecraft.world.item.Items.WHEAT_SEEDS, net.minecraft.world.item.Items.BEETROOT_SEEDS,
            net.minecraft.world.item.Items.MELON_SEEDS, net.minecraft.world.item.Items.PUMPKIN_SEEDS, net.minecraft.world.item.Items.DANDELION);

    @Override
    protected java.util.function.Predicate<net.minecraft.world.item.ItemStack> materials() {
        return s -> FEED.contains(s.getItem());
    }

    @Override
    @Nullable
    protected BlockPos findNextTask(int scanBudget) {
        AABB box = AABB.of(getWorkArea());
        List<Animal> animals = cat.level().getEntitiesOfClass(Animal.class, box, a -> a != cat && !(a instanceof TalentedCat) && a.isAlive() && !isBlacklisted(a.blockPosition()));

        // 1. Collect animal product drops (eggs, feathers, wool, leather, meat)
        List<ItemEntity> drops = cat.level().getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive);
        for (ItemEntity ie : drops) {
            if (wanted(ie) && !isBlacklisted(ie.blockPosition())) {
                action = Action.PICK_UP;
                targetAnimal = null;
                return ie.blockPosition();
            }
        }

        // 2. Shear ready sheep
        for (Animal a : animals) {
            if (a instanceof Sheep sheep && sheep.readyForShearing()) {
                return go(Action.SHEAR, sheep);
            }
        }

        // Count species populations
        Map<EntityType<?>, List<Animal>> bySpecies = new HashMap<>();
        for (Animal a : animals) {
            bySpecies.computeIfAbsent(a.getType(), k -> new ArrayList<>()).add(a);
        }

        int cap = KittyTalentsConfig.COMMON.rancherAnimalCap.get();

        // 3. Breed animals below cap if feed is available
        for (Map.Entry<EntityType<?>, List<Animal>> entry : bySpecies.entrySet()) {
            List<Animal> list = entry.getValue();
            if (list.size() >= 2 && list.size() < cap) {
                for (Animal a : list) {
                    if (!a.isBaby() && a.getAge() == 0 && a.canFallInLove()) {
                        if (WorkInventoryHelper.hasSupply(cat, a::isFood)) return go(Action.BREED, a);
                    }
                }
            }
        }

        // 4. Optional culling of surplus adult animals above cap
        if (KittyTalentsConfig.COMMON.rancherCulling.get()) {
            for (List<Animal> list : bySpecies.values()) {
                List<Animal> adults = list.stream().filter(RancherJobGoal::mayCull).toList();
                if (adults.size() > cap) return go(Action.CULL, adults.get(0));
            }
        }

        return null;
    }

    @Override
    protected boolean isTaskStillValid(BlockPos pos) {
        if (targetAnimal != null) {
            return targetAnimal.isAlive();
        }
        return true;
    }

    @Override
    protected boolean executeTask(BlockPos pos) {
        if (!(cat.level() instanceof ServerLevel sl)) return false;

        // Pickup nearby drops first
        AABB pickupBox = new AABB(pos).inflate(2.5D);
        boolean pickedUp = false;
        for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, pickupBox, ItemEntity::isAlive)) {
            if (wanted(ie)) {
                WorkInventoryHelper.storeProducedItem(cat, ie.getItem().copy());
                ie.discard();
                pickedUp = true;
            }
        }
        if (pickedUp && targetAnimal == null) return true;

        if (targetAnimal == null || !targetAnimal.isAlive()) return false;
        Animal animal = targetAnimal;
        targetAnimal = null;

        // Shear Sheep
        if (action == Action.SHEAR && animal instanceof Sheep sheep && sheep.readyForShearing()) {
            // Vanilla's shear() drops the wool on the ground; the cat keeps it (1 to 3, as vanilla).
            List<ItemStack> woolDrops = List.of(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(sheep.getColor().getName() + "_wool")), 1 + sheep.getRandom().nextInt(3)));
            sheep.setSheared(true);
            for (ItemStack w : woolDrops) collect(sl, sheep.blockPosition(), w);
            sl.playSound(null, sheep, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        // Breed Animal
        if (action == Action.BREED && !animal.isBaby() && animal.getAge() == 0 && animal.canFallInLove()) {
            ItemStack feed = WorkInventoryHelper.extractMatchingSupply(cat, animal::isFood, 1);
            if (feed.isEmpty()) return false;
            animal.setInLove(null);
            sl.playSound(null, animal, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
            return true;
        }

        // Cull surplus if enabled, and only while there still is one
        if (action == Action.CULL && KittyTalentsConfig.COMMON.rancherCulling.get() && mayCull(animal)
                && sl.getEntitiesOfClass(Animal.class, AABB.of(getWorkArea()), a -> a.getType() == animal.getType() && mayCull(a)).size()
                > KittyTalentsConfig.COMMON.rancherAnimalCap.get()) {
            animal.hurt(cat.damageSources().mobAttack(cat), 20.0F);
            return true;
        }
        return false;
    }
}
