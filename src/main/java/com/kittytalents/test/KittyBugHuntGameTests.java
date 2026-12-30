package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.ThrownToyEntity;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.kittytalents.test.KittyTalentGameTests.joinFakeOwner;
import static com.kittytalents.test.KittyTalentGameTests.leave;

/** One test per bug found by reading every feature of 6.1.2 (docs/notes/2026-12-24-bug-hunt.md). */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyBugHuntGameTests {
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private static TalentedCat cat(GameTestHelper h, net.minecraftforge.common.util.FakePlayer owner) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.tame(owner);
        c.setCatMode(CatMode.FOLLOW);
        c.setOrderedToSit(false);
        return c;
    }

    /** A real right-click, as the server handles it. */
    private static void click(net.minecraftforge.common.util.FakePlayer player, net.minecraft.world.entity.Entity target, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.interactOn(target, InteractionHand.MAIN_HAND);
    }

    private static int inInventory(net.minecraftforge.common.util.FakePlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    private static List<ItemEntity> onGround(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(3, 2, 3))).inflate(7), i -> i.getItem().is(item));
    }

    private interface Body { void run(net.minecraftforge.common.util.FakePlayer owner); }

    private static void with(GameTestHelper h, Body body) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            body.run(owner);
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** The mod's items must reach the cat instead of only toggling sit (and must not toggle it as well). */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testModItemsWorkOnYourOwnCat(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            ItemStack clipboard = new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get());
            click(owner, c, clipboard);
            h.assertTrue(com.kittytalents.util.ItemNbt.get(clipboard).hasUUID("CatUUID"), "the clipboard selected the cat");
            h.assertFalse(c.isOrderedToSit(), "and the cat did not sit down");
            c.setHealth(5.0F);
            click(owner, c, new ItemStack(ModItems.HEALING_TREAT.get()));
            h.assertTrue(c.getHealth() > 5.0F, "the Healing Treat healed");
            h.assertFalse(c.isOrderedToSit(), "still standing");
            ItemStack carrier = new ItemStack(ModItems.CAT_CARRIER.get());
            click(owner, c, carrier);
            h.assertTrue(c.isRemoved() && com.kittytalents.util.ItemNbt.get(carrier).contains("StoredCat"), "the cat is in the carrier");
        });
    }

    /** In creative the game hands items a copy of the stack; the cat went into that copy and was gone. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCreativeCarrierKeepsTheCat(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            owner.getAbilities().instabuild = true;
            click(owner, c, new ItemStack(ModItems.CAT_CARRIER.get()));
            h.assertTrue(c.isRemoved(), "picked up");
            h.assertTrue(com.kittytalents.util.ItemNbt.get(owner.getMainHandItem()).contains("StoredCat"), "the carrier in the hand holds the cat");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testRevivingGivesTheBucketBackAndTheCatGetsUp(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setIncapacitated(true);
            click(owner, c, new ItemStack(Items.MILK_BUCKET));
            h.assertFalse(c.isIncapacitated(), "revived");
            h.assertTrue(inInventory(owner, Items.BUCKET) == 1, "the bucket came back");
            h.assertFalse(c.isOrderedToSit(), "a following cat gets up again");
            c.setIncapacitated(true);
            click(owner, c, new ItemStack(ModItems.WARM_MILK.get()));
            h.assertTrue(inInventory(owner, Items.GLASS_BOTTLE) == 1, "the bottle came back");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTreatBagTakesOnlyWhatFits(GameTestHelper h) {
        with(h, owner -> {
            var bagItem = (com.kittytalents.item.CatnipTreatBagItem) ModItems.TREAT_BAG.get();
            ItemStack bag = new ItemStack(bagItem);
            bagItem.setStoredTreats(bag, 560);
            owner.setItemInHand(InteractionHand.MAIN_HAND, bag);
            owner.getInventory().setItem(10, new ItemStack(ModItems.CATNIP_TREAT.get(), 40));
            owner.getInventory().setItem(11, new ItemStack(ModItems.DIRE_TREAT.get(), 1));
            bagItem.use(h.getLevel(), owner, InteractionHand.MAIN_HAND);
            h.assertTrue(bagItem.getStoredTreats(bag) == 576, "the bag is full: " + bagItem.getStoredTreats(bag));
            h.assertTrue(inInventory(owner, ModItems.CATNIP_TREAT.get()) == 24, "the rest stays: " + inInventory(owner, ModItems.CATNIP_TREAT.get()));
            h.assertTrue(inInventory(owner, ModItems.DIRE_TREAT.get()) == 1, "a Dire Treat is not a plain treat");
        });
    }

    /** It used to sink through the floor and never turn into an item. */
    @GameTest(template = "empty", timeoutTicks = 760)
    public static void testAThrownToyStaysAndComesBack(GameTestHelper h) {
        ThrownToyEntity toy = new ThrownToyEntity(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 4, 3.5)).x,
                h.absolutePos(new BlockPos(3, 4, 3)).getY(), h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 4, 3.5)).z);
        toy.setItem(new ItemStack(ModItems.YARN_BALL.get()));
        h.getLevel().addFreshEntity(toy);
        double[] y = new double[1];
        h.runAfterDelay(60, () -> {
            h.assertTrue(toy.hasLanded(), "landed");
            y[0] = toy.getY();
        });
        h.runAfterDelay(500, () -> h.assertTrue(toy.isAlive() && Math.abs(toy.getY() - y[0]) < 0.01, "it stays where it landed"));
        h.runAfterDelay(720, () -> {
            h.assertTrue(toy.isRemoved() && onGround(h, ModItems.YARN_BALL.get()).size() == 1, "after 30 seconds it is an item");
            h.succeed();
        });
    }

    private static List<ItemEntity> drops(GameTestHelper h, ItemStack... stacks) {
        List<ItemEntity> list = new ArrayList<>();
        for (ItemStack s : stacks) list.add(new ItemEntity(h.getLevel(), 0, 0, 0, s));
        return list;
    }

    /** Hunter Cat and Nekomata double loot, never what the victim carried. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testBonusLootNeverCopiesCarriedItems(GameTestHelper h) {
        with(h, owner -> {
            var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
            zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            com.kittytalents.talent.effect.BonusDrops.remember(zombie);
            var list = drops(h, new ItemStack(Items.ROTTEN_FLESH, 2), new ItemStack(Items.DIAMOND_SWORD));
            com.kittytalents.talent.effect.BonusDrops.add(zombie, list);
            com.kittytalents.talent.effect.BonusDrops.add(zombie, list);
            int flesh = 0, swords = 0;
            for (ItemEntity i : list) { if (i.getItem().is(Items.ROTTEN_FLESH)) flesh += i.getItem().getCount(); else swords++; }
            h.assertTrue(swords == 1, "one sword, got " + swords);
            h.assertTrue(flesh == 6, "two bonuses add two copies of the loot, got " + flesh);
            for (var victim : List.of(h.spawn(EntityType.DONKEY, new BlockPos(5, 2, 5)), (net.minecraft.world.entity.LivingEntity) owner)) {
                var carried = drops(h, new ItemStack(Items.DIAMOND, 64));
                com.kittytalents.talent.effect.BonusDrops.add(victim, carried);
                h.assertTrue(carried.size() == 1, "nothing extra from " + victim);
            }
        });
    }

    /** The whole way: a real kill of a chested donkey by a Nekomata with mastered Hunter Cat. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testKillingAChestedDonkeyDropsItsChestOnce(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setNekomata(true);
            c.setTalentLevel(Talents.HUNTER_CAT, 5);
            var donkey = h.spawn(EntityType.DONKEY, new BlockPos(4, 2, 4));
            donkey.setChest(true);
            donkey.getSlot(400).set(new ItemStack(Items.CHEST));
            donkey.hurt(h.getLevel().damageSources().mobAttack(c), 1000);
            h.assertTrue(donkey.isDeadOrDying(), "dead");
            int chests = onGround(h, Items.CHEST).stream().mapToInt(i -> i.getItem().getCount()).sum();
            h.assertTrue(chests <= 1, "its chest dropped once, got " + chests);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "kt_neko_night")
    public static void testNekoNightLeavesOwnedCatsAlone(GameTestHelper h) {
        with(h, owner -> {
            var level = h.getLevel();
            com.kittytalents.event.NekoNightManager.startNekoNight(level);
            try {
                for (int i = 0; i < 40; i++) {
                    TalentedCat c = ModEntities.TALENTED_CAT.get().create(level);
                    c.moveTo(h.absolutePos(AT).getX(), h.absolutePos(AT).getY(), h.absolutePos(AT).getZ());
                    c.tame(owner);
                    c.setProductionTier(com.kittytalents.entity.ProductionTier.NETHERITE);
                    level.addFreshEntity(c); // as after a Carrier, a portal or a Habitat
                    h.assertTrue(c.getProductionTier() == com.kittytalents.entity.ProductionTier.NETHERITE, "kept its tier");
                    h.assertTrue(c.getMutation() != com.kittytalents.entity.CatBreedingManager.MutationType.NEKOMATA, "no free mutation");
                    c.discard();
                }
            } finally {
                com.kittytalents.event.NekoNightManager.stopNekoNight(level);
            }
        });
    }

    /** Started by command during the day, it used to end within a second. It lasts until the next morning. */
    @GameTest(template = "empty", timeoutTicks = 100, batch = "kt_neko_day")
    public static void testNekoNightStartedByDayLastsUntilMorning(GameTestHelper h) {
        var level = h.getLevel();
        long before = level.getDayTime();
        long day = before - before % 24000L + 24000L;
        level.setDayTime(day + 1000L);
        com.kittytalents.event.NekoNightManager.startNekoNight(level);
        h.runAfterDelay(25, () -> {
            boolean byDay = com.kittytalents.event.NekoNightManager.isNekoNight(level);
            level.setDayTime(day + 18000L);
            h.runAfterDelay(25, () -> {
                boolean atMidnight = com.kittytalents.event.NekoNightManager.isNekoNight(level);
                level.setDayTime(day + 23500L);
                h.runAfterDelay(25, () -> {
                    boolean atSunrise = com.kittytalents.event.NekoNightManager.isNekoNight(level);
                    com.kittytalents.event.NekoNightManager.stopNekoNight(level);
                    level.setDayTime(before);
                    h.assertTrue(byDay, "still on a second after a start by day");
                    h.assertTrue(atMidnight, "still on at midnight");
                    h.assertTrue(!atSunrise, "over at sunrise");
                    h.succeed();
                });
            });
        });
    }

    /** What the server forgets when it stops: a Neko Night used to go on in the next singleplayer world. */
    @GameTest(template = "empty", timeoutTicks = 20, batch = "kt_neko_forget")
    public static void testNekoNightIsForgottenWhenTheServerStops(GameTestHelper h) {
        com.kittytalents.event.NekoNightManager.startNekoNight(h.getLevel());
        com.kittytalents.event.NekoNightManager.clearAll();
        h.assertTrue(!com.kittytalents.event.NekoNightManager.isNekoNight(h.getLevel()), "forgotten");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTreatConversionKeepsAgeSitAndPoints(GameTestHelper h) {
        with(h, owner -> {
            var vanilla = h.spawn(EntityType.CAT, AT);
            vanilla.tame(owner);
            vanilla.setAge(-12000);
            vanilla.setOrderedToSit(true);
            click(owner, vanilla, new ItemStack(ModItems.CATNIP_TREAT.get()));
            var found = h.getLevel().getEntitiesOfClass(TalentedCat.class, new AABB(h.absolutePos(AT)).inflate(3), c -> c.isOwnedBy(owner));
            h.assertTrue(found.size() == 1, "one Talented Cat, got " + found.size());
            TalentedCat c = found.get(0);
            h.assertTrue(c.isBaby(), "still a kitten");
            h.assertTrue(c.isOrderedToSit(), "still sitting");
            h.assertTrue(c.getSkillPoints() == TalentedCat.startingSkillPoints() + 1, "starting points plus the bonus, got " + c.getSkillPoints());
            h.assertTrue(c.getTrait() != com.kittytalents.core.living.CatTrait.NONE, "it has a personality");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTreatOnAnUninstalledCatGivesItBack(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setCatLevel(60);
            com.kittytalents.core.VanillaRevert.toVanilla(c);
            var box = new AABB(h.absolutePos(AT)).inflate(3);
            for (var v : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cat.class, box, x -> !(x instanceof TalentedCat))) {
                click(owner, v, new ItemStack(ModItems.CATNIP_TREAT.get()));
            }
            var back = h.getLevel().getEntitiesOfClass(TalentedCat.class, box, x -> x.isOwnedBy(owner));
            h.assertTrue(back.size() == 1 && back.get(0).getCatLevel() == 60, "the level 60 cat is back: " + back);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testBredKittensHaveStartingPoints(GameTestHelper h) {
        with(h, owner -> {
            var kitten = (TalentedCat) cat(h, owner).getBreedOffspring(h.getLevel(), cat(h, owner));
            h.assertTrue(kitten.getSkillPoints() >= TalentedCat.startingSkillPoints(), "got " + kitten.getSkillPoints());
        });
    }

    /** Shift-clicking a better piece with a full inventory: the old one used to be deleted. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testShiftClickedArmorReturnsTheOldPiece(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, owner);
        c.setTalentLevel(Talents.KITTY_PACK, 2);
        c.setTalentLevel(Talents.CAT_ARMOR, 0);
        c.setArmorSlotItem(2, new ItemStack(Items.LEATHER_CHESTPLATE));
        for (int i = 0; i < 36; i++) owner.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        owner.getInventory().setItem(0, new ItemStack(Items.IRON_CHESTPLATE));
        var menu = new com.kittytalents.inventory.CatPackMenu(1, owner.getInventory(), c);
        h.assertTrue(menu.slots.size() == 12 + 36, "rank 2 opens exactly 12 slots, got " + (menu.slots.size() - 36));
        menu.quickMoveStack(owner, 12 + 27);
        h.assertTrue(c.getArmorSlotItem(2).is(Items.IRON_CHESTPLATE), "equipped");
        owner.getInventory().setItem(1, new ItemStack(Items.NETHERITE_HELMET));
        menu.quickMoveStack(owner, 12 + 28);
        h.assertTrue(c.getArmorSlotItem(1).isEmpty(), "netherite needs Cat Armor rank 3 here too");
        h.runAfterDelay(5, () -> {
            boolean kept = inInventory(owner, Items.LEATHER_CHESTPLATE) + onGround(h, Items.LEATHER_CHESTPLATE).size() == 1;
            leave(h, owner);
            h.assertTrue(kept, "the old chestplate is back in the inventory");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testFoundItemsOnlyGoIntoSlotsYouCanOpen(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            h.assertTrue(c.addToOpenPack(new ItemStack(Items.DIAMOND)).getCount() == 1, "no pack, nothing stored");
            c.setTalentLevel(Talents.KITTY_PACK, 1);
            int stored = 0;
            for (int i = 0; i < 10; i++) if (c.addToOpenPack(new ItemStack(Items.DIAMOND_SWORD)).isEmpty()) stored++;
            h.assertTrue(stored == 6, "rank 1 has 6 slots, stored " + stored);
        });
    }

    /** Armor counts: only damage that gets through can down a cat. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testArmoredCatSurvivesAHitItCanTake(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, owner);
        Item[] set = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
        for (int i = 0; i < 4; i++) c.setArmorSlotItem(i + 1, new ItemStack(set[i]));
        h.runAfterDelay(5, () -> { // worn armor counts from the next tick on
            c.setHealth(10.0F);
            c.combat().setNineLivesReadyAt(Long.MAX_VALUE);
            ItemStack helmet = c.getArmorSlotItem(1);
            int damage = helmet.getDamageValue();
            var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
            zombie.setNoAi(true);
            float taken = c.getDamageTaken();
            c.hurt(h.getLevel().damageSources().mobAttack(zombie), 12.0F);
            c.hurt(h.getLevel().damageSources().mobAttack(zombie), 12.0F); // inside the hurt cooldown: nothing lands
            leave(h, owner);
            h.assertFalse(c.isIncapacitated(), "12 damage through full netherite is not lethal at 10 health");
            h.assertTrue(Math.abs(c.getDamageTaken() - taken - (10.0F - c.getHealth())) < 0.1F,
                    "the statistic is the health really lost: " + (c.getDamageTaken() - taken) + ", health " + c.getHealth());
            h.assertTrue(helmet.getDamageValue() - damage == 1, "one landed hit, one durability");
            h.succeed();
        });
    }

    /** Hits raised after the old check (Neko Night, Marked) used to kill an "immortal" cat for good. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testALethalHitDownsTheCat(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.combat().setNineLivesReadyAt(Long.MAX_VALUE);
            var source = h.getLevel().damageSources().mobAttack(h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4)));
            c.setHealth(0.0F); // what the game does once every bonus is counted
            c.die(source);
            h.assertTrue(c.isIncapacitated() && c.getHealth() > 0 && !c.isRemoved(), "downed, not dead");
        });
    }

    /** A dead cat's gear is dropped once; its slots are empty before vanilla rolls its own equipment drops. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testGearDropsOnce(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setEquippedWeapon(new ItemStack(Items.DIAMOND_SWORD));
            c.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(c.isDeadOrDying(), "/kill still kills");
            h.assertTrue(c.getEquippedWeapon().isEmpty() && onGround(h, Items.DIAMOND_SWORD).size() == 1, "one sword");
        });
    }

    // ---------------------------------------------------------------- whistle, clipboard, co-owners

    private static int whistle(net.minecraftforge.common.util.FakePlayer p, com.kittytalents.entity.WhistleCommand cmd) {
        return com.kittytalents.network.PacketWhistleCommand.apply(p, cmd.ordinal());
    }

    /** A real right-click on a block, as the server handles it. */
    private static void clickBlock(GameTestHelper h, net.minecraftforge.common.util.FakePlayer player, BlockPos rel, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos pos = h.absolutePos(rel);
        player.getCooldowns().removeCooldown(held.getItem());
        player.gameMode.useItemOn(player, h.getLevel(), held, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWhistleBuffsFollowTheRules(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            var regen = net.minecraft.world.effect.MobEffects.REGENERATION;
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.PURR_BUFF) == 0 && !owner.hasEffect(regen), "no Purr Medic, no healing");
            c.setTalentLevel(Talents.PURR_MEDIC, 1);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.PURR_BUFF) == 1 && owner.hasEffect(regen), "a Purr Medic heals");
            owner.removeAllEffects();
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.PURR_BUFF) == 0 && !owner.hasEffect(regen), "but not again at once");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.FRENZY) == 1, "Frenzy starts");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.FRENZY) == 0, "and has the milk's cooldown");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.ROAR_HISS) == 1
                    && whistle(owner, com.kittytalents.entity.WhistleCommand.ROAR_HISS) == 0, "one hiss at a time");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testMountTakeoffPutsThePlayerOnTheCat(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setTalentLevel(Talents.SKY_FELINE, 1);
            c.setTalentLevel(Talents.CAT_MOUNT, 1);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.FLY) == 1 && owner.getVehicle() == c && c.getVehicle() == null, "the player rides the cat");
            owner.stopRiding();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWhistleOnlyCountsCatsThatDoSomething(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.ATTACK_TARGET) == 0, "nothing was hit yet");
            var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
            owner.setLastHurtMob(zombie);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.ATTACK_TARGET) == 1 && c.getTarget() == zombie, "attacks the mob the owner hit");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.FETCH) == 0, "no Paw Retriever");
            c.setTalentLevel(Talents.PAW_RETRIEVER, 1);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.FETCH) == 1 && c.getCatMode() == CatMode.FETCH, "fetches");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.EAT) == 0, "no bowl");
            c.setCatJob(com.kittytalents.work.CatJob.FARMER);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.CLOCK_IN) == 1 && c.isClockedIn(), "clocks in");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.CLOCK_OUT) == 1 && !c.isClockedIn() && c.isOrderedToSit(), "clocks out and sits");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWhistleLeavesDownedCatsAlone(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setIncapacitated(true);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.HUNT) == 0 && c.getCatMode() == CatMode.FOLLOW, "a downed cat takes no orders");
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.LOCATE) == 1, "but can be located");
        });
    }

    /** The nearest cat WITH a pack, and the screen stays open past 8 blocks while the player may use it. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWhistleOpensTheNearestPack(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat near = cat(h, owner), far = cat(h, owner);
            far.moveTo(far.getX() - 1, far.getY(), far.getZ() - 1);
            far.setTalentLevel(Talents.KITTY_PACK, 2);
            h.assertTrue(whistle(owner, com.kittytalents.entity.WhistleCommand.INVENTORY) == 1, "a cat without a pack is passed over");
            var menu = new com.kittytalents.inventory.CatPackMenu(1, owner.getInventory(), far);
            far.setPos(owner.getX() + 15, owner.getY(), owner.getZ());
            h.assertTrue(menu.stillValid(owner), "still open at 15 blocks");
            far.setOwnerUUID(java.util.UUID.randomUUID());
            h.assertFalse(menu.stillValid(owner), "closes when the player may no longer use it");
            near.discard();
        });
    }

    /** Lava, water and fire are "replaceable", so they used to count as a free spot. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testSafeSpotAvoidsHarm(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            h.getLevel().setBlockAndUpdate(at.offset(x, 8, z), net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState());
        }
        h.assertTrue(com.kittytalents.network.PacketConductCat.findSafeSpotAround(h.getLevel(), at.above(9)) == null, "a magma floor is no safe spot");
        h.getLevel().setBlockAndUpdate(at.offset(2, 8, 2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        h.assertTrue(at.offset(2, 9, 2).equals(com.kittytalents.network.PacketConductCat.findSafeSpotAround(h.getLevel(), at.above(9))), "the one stone is");
        h.getLevel().setBlockAndUpdate(at.offset(2, 9, 2), net.minecraft.world.level.block.Blocks.POWDER_SNOW.defaultBlockState());
        h.assertTrue(com.kittytalents.network.PacketConductCat.findSafeSpotAround(h.getLevel(), at.above(9)) == null, "not with powder snow on it");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 8; y <= 9; y++) {
            h.getLevel().setBlockAndUpdate(at.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    /** One clipboard used to fill any number of Habitats with a cat that was already housed. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testClipboardHousesACatOnce(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            BlockPos one = new BlockPos(4, 2, 4), two = new BlockPos(1, 2, 4);
            h.setBlock(one, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
            h.setBlock(two, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
            ItemStack clipboard = new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get());
            click(owner, c, clipboard);
            var copy = clipboard.copy();
            clickBlock(h, owner, one, clipboard);
            var first = (com.kittytalents.block.KittyHabitatBlockEntity) h.getBlockEntity(one);
            h.assertTrue(first.hasStoredCat() && c.isRemoved(), "housed");
            h.assertFalse(com.kittytalents.util.ItemNbt.get(clipboard).hasUUID("CatUUID"), "the selection is used up");
            clickBlock(h, owner, two, copy); // a clipboard that still names the cat
            h.assertFalse(((com.kittytalents.block.KittyHabitatBlockEntity) h.getBlockEntity(two)).hasWorker(), "no phantom worker");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testClipboardStopsWithoutTrust(GameTestHelper h) {
        net.minecraftforge.common.util.FakePlayer owner = joinFakeOwner(h, new BlockPos(3, 2, 3)), friend = joinFakeOwner(h, new BlockPos(1, 2, 3));
        try {
            TalentedCat c = cat(h, owner);
            c.addTrustedPlayer(friend.getUUID(), "Friend");
            c.setTrustRole(friend.getUUID(), com.kittytalents.core.perm.TrustRole.FULL);
            BlockPos at = new BlockPos(4, 2, 4);
            h.setBlock(at, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
            ItemStack clipboard = new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get());
            click(friend, c, clipboard);
            h.assertTrue(com.kittytalents.util.ItemNbt.get(clipboard).hasUUID("CatUUID"), "a Full co-owner can select it");
            c.setTalentLevel(Talents.CAT_MOUNT, 1);
            friend.startRiding(c);
            com.kittytalents.network.PacketManageTrust.apply(owner, c.getId(), com.kittytalents.network.PacketManageTrust.REMOVE, friend.getUUID().toString());
            h.assertTrue(friend.getVehicle() == null, "a removed co-owner gets off");
            clickBlock(h, friend, at, clipboard);
            h.assertFalse(c.isRemoved() || com.kittytalents.util.ItemNbt.get(clipboard).hasUUID("CatUUID"), "the clipboard forgot the cat");
            h.succeed();
        } finally {
            leave(h, owner);
            leave(h, friend);
        }
    }

    /** The first corner of an area counts only in the dimension it was clicked in. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCornersKeepTheirDimension(GameTestHelper h) {
        with(h, owner -> {
            ItemStack pin = new ItemStack(ModItems.BASE_PIN.get());
            BlockPos at = new BlockPos(2, 1, 2);
            h.setBlock(at, net.minecraft.world.level.block.Blocks.STONE);
            com.kittytalents.util.ItemNbt.edit(pin, t -> {
                t.put("CornerA", net.minecraft.nbt.NbtUtils.writeBlockPos(h.absolutePos(new BlockPos(5, 1, 5))));
                t.putString("CornerDim", "minecraft:the_nether");
            });
            clickBlock(h, owner, at, pin);
            var tag = com.kittytalents.util.ItemNbt.get(pin);
            h.assertTrue(tag.contains("CornerA") && h.absolutePos(at).equals(net.minecraft.nbt.NbtUtils.readBlockPos(tag.getCompound("CornerA"))), "the click is a new first corner");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTrackerPointsTheRightWay(GameTestHelper h) {
        String[][] want = {{"0", "-9", "North ("}, {"9", "0", "East ("}, {"0", "9", "South ("}, {"-9", "0", "West ("}, {"9", "9", "South-East"}};
        for (String[] w : want) {
            String got = com.kittytalents.item.KittyTrackerItem.getDirectionString(0, 0, Double.parseDouble(w[0]), Double.parseDouble(w[1]));
            h.assertTrue(got.startsWith(w[2]), w[2] + " but got " + got);
        }
        h.succeed();
    }

    /** A promoted Mage pays with health; the cast key and the AI asked for Energy first. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWarlockCanCastWithoutEnergy(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            var ability = com.kittytalents.ability.CatAbilities.INFERNO_SPIN;
            c.setEnergy(0);
            h.assertFalse(ability.canAfford(c), "a normal cat needs Energy");
            c.setCatRole(com.kittytalents.combat.CatRole.MAGE);
            c.setCatLevel(com.kittytalents.config.KittyTalentsConfig.COMMON.maxCatLevel.get());
            h.assertTrue(c.promoteRole(), "promoted");
            c.setHealth(c.getMaxHealth());
            h.assertTrue(ability.canAfford(c), "a Warlock pays with health");
            c.setHealth(1.0F);
            h.assertFalse(ability.canAfford(c), "but not its last");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testRepeatedPacketsAreDropped(GameTestHelper h) {
        with(h, owner -> {
            h.assertTrue(com.kittytalents.network.RateLimit.allow(owner, "test", 5), "the first goes through");
            h.assertFalse(com.kittytalents.network.RateLimit.allow(owner, "test", 5), "the second in the same tick does not");
            h.assertTrue(com.kittytalents.network.RateLimit.allow(owner, "other", 5), "each kind on its own");
        });
    }

    // ---------------------------------------------------------------- jobs, stations, machines

    private static net.minecraft.world.level.block.Block STATION() { return com.kittytalents.registry.ModBlocks.KITTY_WORK_STATION.get(); }

    private static TalentedCat worker(GameTestHelper h, BlockPos at, com.kittytalents.work.CatJob job) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), at);
        c.setCatLevel(20);
        c.setTalentLevel(Talents.LOGISTICS_WHISKERS, 5);
        for (var talent : List.of(Talents.KITTY_TOOLS, Talents.GREEN_PAW, Talents.TIMBER_CLAWS)) c.setTalentLevel(talent, 1);
        c.setHunger(120);
        c.setCatJob(job);
        return c;
    }

    private static com.kittytalents.block.KittyWorkStationBlockEntity station(GameTestHelper h, BlockPos at) {
        h.setBlock(at, STATION());
        return (com.kittytalents.block.KittyWorkStationBlockEntity) h.getBlockEntity(at);
    }

    private static int stationCount(com.kittytalents.block.KittyWorkStationBlockEntity s, Item item, int from, int to) {
        int n = 0;
        for (int i = from; i < to; i++) if (s.getInventory().getStackInSlot(i).is(item)) n += s.getInventory().getStackInSlot(i).getCount();
        return n;
    }

    private static int packCount(TalentedCat c, Item item) {
        return c.getCatPack().countItem(item);
    }

    /** "age" and "stage" are no sign of a ripe crop: stems, cane and saplings were harvested to nothing. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testOnlyRealCropsAreRipe(GameTestHelper h) {
        for (var b : List.of(net.minecraft.world.level.block.Blocks.MELON_STEM, net.minecraft.world.level.block.Blocks.PUMPKIN_STEM,
                net.minecraft.world.level.block.Blocks.SUGAR_CANE, net.minecraft.world.level.block.Blocks.CACTUS, net.minecraft.world.level.block.Blocks.OAK_SAPLING,
                net.minecraft.world.level.block.Blocks.MANGROVE_PROPAGULE, net.minecraft.world.level.block.Blocks.BAMBOO, net.minecraft.world.level.block.Blocks.KELP,
                net.minecraft.world.level.block.Blocks.FIRE)) {
            h.assertTrue(com.kittytalents.work.WorkerFakePlayer.cropAge(b.defaultBlockState()) == null, b + " is no crop");
        }
        for (var b : List.of(net.minecraft.world.level.block.Blocks.WHEAT, net.minecraft.world.level.block.Blocks.BEETROOTS, net.minecraft.world.level.block.Blocks.PITCHER_CROP)) {
            h.assertTrue(com.kittytalents.work.WorkerFakePlayer.cropAge(b.defaultBlockState()) != null, b + " is a crop");
        }
        h.succeed();
    }

    /** Wheat into the station, the seeds beyond 16 as well, and the player's diamonds stay where they lie. */
    @GameTest(template = "arena", timeoutTicks = 300)
    public static void testFarmerDeliversAndPlants(GameTestHelper h) {
        BlockPos at = new BlockPos(8, 2, 8);
        var s = station(h, at);
        s.getInventory().setStackInSlot(18, new ItemStack(Items.WHEAT_SEEDS, 3)); // seeds only in the station
        TalentedCat c = worker(h, at.east(2), com.kittytalents.work.CatJob.FARMER);
        for (int i = 0; i < 3; i++) c.getCatPack().setItem(i, new ItemStack(Items.NETHER_WART, 64));
        BlockPos soil = at.offset(3, -1, 2), ripe = at.offset(0, 0, 3);
        // Wet, or it can dry to dirt before the cat gets there.
        h.setBlock(soil, net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
        h.setBlock(ripe.below(), net.minecraft.world.level.block.Blocks.FARMLAND);
        h.setBlock(ripe, ((net.minecraft.world.level.block.CropBlock) net.minecraft.world.level.block.Blocks.WHEAT).getStateForAge(7));
        h.spawnItem(Items.DIAMOND, 8.5F, 2.0F, 12.0F);
        s.bindWorker(c);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(soil.above()).is(net.minecraft.world.level.block.Blocks.WHEAT), "wheat planted on " + h.getBlockState(soil) + ": " + c.getWorkStatus() + " at " + h.relativePos(c.blockPosition()));
            h.assertTrue(stationCount(s, Items.WHEAT, 0, 18) >= 1, "wheat in the station: " + c.getWorkStatus());
            h.assertTrue(stationCount(s, Items.NETHER_WART, 0, 18) == 176 && packCount(c, Items.NETHER_WART) == 16, "16 wart kept, the rest delivered");
            h.assertTrue(packCount(c, Items.DIAMOND) == 0, "the diamond is not the farmer's");
        });
    }

    /** It waited for 25 full pack slots; now it brings things in as soon as nothing is left to do. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void testCollectorBringsItsHaulIn(GameTestHelper h) {
        BlockPos at = new BlockPos(8, 2, 8);
        var s = station(h, at);
        TalentedCat c = worker(h, at.east(2), com.kittytalents.work.CatJob.COLLECTOR);
        h.spawnItem(Items.GOLD_INGOT, 10.5F, 2.0F, 11.5F);
        s.bindWorker(c);
        h.succeedWhen(() -> h.assertTrue(stationCount(s, Items.GOLD_INGOT, 0, 18) == 1, "gold in the station's output: " + c.getWorkStatus()));
    }

    /** With a full pack it used to pick things up and drop them again, for experience each time. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void testFullCollectorLeavesItems(GameTestHelper h) {
        TalentedCat c = worker(h, new BlockPos(8, 2, 8), com.kittytalents.work.CatJob.COLLECTOR);
        for (int i = 0; i < c.getCatPack().getContainerSize(); i++) c.getCatPack().setItem(i, new ItemStack(Items.DIRT, 64));
        var item = h.spawnItem(Items.GOLD_INGOT, 9.5F, 2.0F, 9.5F);
        c.setClockedIn(true);
        h.runAfterDelay(80, () -> {
            h.assertTrue(item.isAlive() && c.getJobData().getJobXp() == 0, "left alone, and no experience");
            h.succeed();
        });
    }

    /** First the chest with room; and a station takes goods in its output slots, not between the supplies. */
    @GameTest(template = "arena", timeoutTicks = 300)
    public static void testCourierFindsRoom(GameTestHelper h) {
        BlockPos in = new BlockPos(5, 2, 5), full = new BlockPos(8, 2, 5), empty = new BlockPos(8, 2, 9);
        for (BlockPos p : List.of(in, full, empty)) h.setBlock(p, net.minecraft.world.level.block.Blocks.CHEST);
        var fullChest = (net.minecraft.world.Container) h.getBlockEntity(full);
        for (int i = 0; i < 27; i++) fullChest.setItem(i, new ItemStack(Items.DIRT, 64));
        ((net.minecraft.world.Container) h.getBlockEntity(in)).setItem(0, new ItemStack(Items.IRON_INGOT, 8));
        TalentedCat c = worker(h, new BlockPos(6, 2, 7), com.kittytalents.work.CatJob.COURIER);
        c.getJobData().addLinkedInput(h.absolutePos(in));
        c.getJobData().addLinkedOutput(h.absolutePos(full));
        c.getJobData().addLinkedOutput(h.absolutePos(empty));
        c.setClockedIn(true);
        h.succeedWhen(() -> h.assertTrue(((net.minecraft.world.Container) h.getBlockEntity(empty)).countItem(Items.IRON_INGOT) == 8, "iron in the second chest: " + c.getWorkStatus()));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWorkersFillOnlyTheOutputSlots(GameTestHelper h) {
        var s = station(h, AT);
        for (int i = 0; i < 18; i++) s.getInventory().setStackInSlot(i, new ItemStack(Items.DIRT, 64));
        ItemStack left = com.kittytalents.work.WorkInventoryHelper.insertIntoPos(h.getLevel(), h.absolutePos(AT), new ItemStack(Items.COBBLESTONE, 64), false);
        h.assertTrue(left.getCount() == 64 && stationCount(s, Items.COBBLESTONE, 0, 24) == 0, "the supply slots stay free");
        h.succeed();
    }

    /** A bound cat obeys its owner; redstone only counts when it changes. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void testStationDoesNotOverrideOrders(GameTestHelper h) {
        var s = station(h, AT);
        TalentedCat c = worker(h, new BlockPos(4, 2, 4), com.kittytalents.work.CatJob.COLLECTOR);
        s.bindWorker(c);
        c.setCatMode(CatMode.DOCILE);
        h.runAfterDelay(50, () -> {
            h.assertTrue(c.getCatMode() == CatMode.DOCILE && !c.isClockedIn(), "still resting");
            c.setCatMode(CatMode.WORK);
            c.setClockedIn(true);
            h.setBlock(AT.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(100, () -> {
            h.assertFalse(c.isClockedIn(), "redstone stops the work");
            h.setBlock(AT.above(), net.minecraft.world.level.block.Blocks.AIR);
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(c.isClockedIn(), "and lets it go on");
            h.setBlock(AT, net.minecraft.world.level.block.Blocks.AIR);
            h.assertTrue(c.getJobData().getStationPos() == null, "a broken station has no workers");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testStationMakesRoomForOneMore(GameTestHelper h) {
        var s = station(h, AT);
        TalentedCat[] c = new TalentedCat[3];
        for (int i = 0; i < 3; i++) s.bindWorker(c[i] = worker(h, new BlockPos(4, 2, 2 + i), com.kittytalents.work.CatJob.COLLECTOR));
        h.assertTrue(s.getBoundWorkers().size() == 2 && c[0].getJobData().getStationPos() == null && c[2].getJobData().getStationPos() != null, "the first cat made room");
        h.assertTrue(s.getSpeedBonus() == 0, "no upgrades yet");
        s.getInventory().insertItem(22, new ItemStack(ModItems.UPGRADE_PRODUCTIVITY_6.get(), 5), false);
        h.assertTrue(s.getInventory().getStackInSlot(22).getCount() == 1 && Math.abs(s.getSpeedBonus() - 0.3) < 1e-6, "one upgrade per slot, 30%");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testClipboardBindsToTheStation(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            BlockPos at = new BlockPos(4, 2, 4);
            var s = station(h, at);
            ItemStack clipboard = new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get());
            click(owner, c, clipboard);
            clickBlock(h, owner, at, clipboard);
            h.assertTrue(s.getBoundWorkers().contains(c.getUUID()), "bound, not a screen");
        });
    }

    /** The ninth worker is refused (server config, 8 by default). */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWorkerLimit(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat last = null;
            for (int i = 0; i < 9; i++) {
                last = cat(h, owner);
                last.setCatJob(com.kittytalents.work.CatJob.FARMER);
                last.setClockedIn(true);
                h.assertTrue(last.isClockedIn() == i < 8, "worker " + (i + 1));
            }
        });
    }

    /** A 2x2 dark oak is replanted as one; logs with a player's leaves on them are no tree. */
    @GameTest(template = "arena", timeoutTicks = 400)
    public static void testLumberjackKnowsTrees(GameTestHelper h) {
        BlockPos tree = new BlockPos(6, 2, 6), cabin = new BlockPos(14, 2, 6);
        var log = net.minecraft.world.level.block.Blocks.DARK_OAK_LOG;
        List<BlockPos> trunk = List.of(tree, tree.east(), tree.south(), tree.south().east());
        for (BlockPos p : trunk) {
            h.setBlock(p.below(), net.minecraft.world.level.block.Blocks.DIRT);
            for (int y = 0; y < 3; y++) h.setBlock(p.above(y), log);
            h.setBlock(p.above(3), net.minecraft.world.level.block.Blocks.DARK_OAK_LEAVES);
        }
        h.setBlock(cabin, net.minecraft.world.level.block.Blocks.OAK_LOG);
        for (int i = 1; i <= 4; i++) h.setBlock(cabin.above(i), net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        TalentedCat c = worker(h, new BlockPos(10, 2, 8), com.kittytalents.work.CatJob.LUMBERJACK);
        c.setTalentLevel(Talents.KITTY_TOOLS, 5);
        c.setClockedIn(true);
        h.succeedWhen(() -> {
            for (BlockPos p : trunk) h.assertTrue(h.getBlockState(p).is(net.minecraft.world.level.block.Blocks.DARK_OAK_SAPLING), "a sapling, not " + h.getBlockState(p) + ": " + c.getWorkStatus() + " at " + h.relativePos(c.blockPosition()));
            h.assertBlockPresent(net.minecraft.world.level.block.Blocks.OAK_LOG, cabin);
        });
    }

    /** A cow somebody else fed on the way must not be culled instead, and pets never are. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void testRancherSparesTheHerd(GameTestHelper h) {
        var culling = com.kittytalents.config.KittyTalentsConfig.COMMON.rancherCulling;
        boolean before = culling.get();
        culling.set(true);
        BlockPos at = new BlockPos(8, 2, 8);
        List<net.minecraft.world.entity.animal.Cow> cows = new ArrayList<>();
        for (int i = 0; i < 2; i++) cows.add(h.spawn(EntityType.COW, at.offset(i * 2, 0, 3)));
        TalentedCat c = worker(h, at, com.kittytalents.work.CatJob.RANCHER);
        c.getCatPack().setItem(0, new ItemStack(Items.WHEAT, 1)); // enough for one cow
        c.setClockedIn(true);
        h.runAfterDelay(160, () -> {
            culling.set(before);
            for (var cow : cows) h.assertTrue(cow.isAlive() && cow.getHealth() == cow.getMaxHealth(), "no cow was hurt");
            h.succeed();
        });
    }

    /** A housed cat works as well as it was trained. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testHousedCatUsesItsTalents(GameTestHelper h) {
        h.setBlock(AT, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
        var be = (com.kittytalents.block.KittyHabitatBlockEntity) h.getBlockEntity(AT);
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 4));
        c.setTalentLevel(Talents.MOLE_CAT, 4);
        be.houseWorker(c);
        h.assertTrue(be.workerTalent(Talents.MOLE_CAT) == 4 && be.workerTalent(Talents.FISHER_CAT) == 0, "Mole Cat 4 counts inside");
        be.getInventory().insertItem(0, new ItemStack(ModItems.UPGRADE_PRODUCTIVITY_6.get(), 9), false);
        h.assertTrue(be.getInventory().getStackInSlot(0).getCount() == 1, "one upgrade per slot");
        h.setBlock(AT.above(), net.minecraft.world.level.block.Blocks.STONE); // a roof
        TalentedCat out = be.releaseHousedCat(h.absolutePos(AT.above()));
        h.assertTrue(out != null && !out.isInWall(), "released beside it, not inside the stone");
        h.succeed();
    }

    /** What doesn't fit in the inventory stays in the machine. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testFullInventoryLosesNothing(GameTestHelper h) {
        with(h, owner -> {
            h.setBlock(AT, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
            var be = (com.kittytalents.block.KittyHabitatBlockEntity) h.getBlockEntity(AT);
            for (int i = 4; i < 8; i++) be.getInventory().setStackInSlot(i, new ItemStack(Items.IRON_INGOT, 64));
            for (int i = 1; i < 36; i++) owner.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            owner.setShiftKeyDown(true);
            clickBlock(h, owner, AT, ItemStack.EMPTY);
            int left = 0;
            for (int i = 4; i < 8; i++) left += be.getInventory().getStackInSlot(i).getCount();
            h.assertTrue(left + inInventory(owner, Items.IRON_INGOT) == 256 && inInventory(owner, Items.IRON_INGOT) == 64, "64 taken, 192 left, not " + left);
            owner.setShiftKeyDown(false);

            BlockPos tub = new BlockPos(4, 2, 4);
            h.setBlock(tub, com.kittytalents.registry.ModBlocks.CAT_BATH.get());
            ((com.kittytalents.block.CatBathBlockEntity) h.getBlockEntity(tub)).setWaterLevel(3);
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clickBlock(h, owner, tub, new ItemStack(Items.BUCKET, 2));
            h.assertTrue(inInventory(owner, Items.WATER_BUCKET) + onGround(h, Items.WATER_BUCKET).size() == 1, "the water bucket is somewhere");
        });
    }

    /** Shift-clicking onto a stack changed it without telling the block, so a restart lost or doubled items. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testShiftClickIsSaved(GameTestHelper h) {
        with(h, owner -> {
            var s = station(h, AT);
            s.getInventory().setStackInSlot(18, new ItemStack(Items.WHEAT, 10));
            owner.getInventory().setItem(9, new ItemStack(Items.WHEAT, 20));
            var menu = new com.kittytalents.inventory.KittyWorkStationMenu(1, owner.getInventory(), s);
            var chunk = h.getLevel().getChunkAt(h.absolutePos(AT));
            chunk.setUnsaved(false);
            menu.quickMoveStack(owner, 24);
            h.assertTrue(stationCount(s, Items.WHEAT, 0, 22) == 30 && chunk.isUnsaved(), "30 wheat, and the chunk will be saved");
        });
    }

    /** Any two things made a spawn egg: dirt and dirt, for example. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testIncubatorWantsFoodAndCatnip(GameTestHelper h) {
        BlockPos other = new BlockPos(4, 2, 4);
        h.setBlock(AT, com.kittytalents.registry.ModBlocks.KITTEN_INCUBATOR.get());
        h.setBlock(other, com.kittytalents.registry.ModBlocks.KITTEN_INCUBATOR.get());
        var good = ((com.kittytalents.block.KittenIncubatorBlockEntity) h.getBlockEntity(AT)).getInventory();
        var bad = ((com.kittytalents.block.KittenIncubatorBlockEntity) h.getBlockEntity(other)).getInventory();
        h.assertTrue(good.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1 && good.insertItem(1, new ItemStack(Items.COD), true).getCount() == 1, "wrong things are refused");
        h.assertTrue(good.insertItem(0, new ItemStack(Items.COD), false).isEmpty() && good.insertItem(1, new ItemStack(ModItems.CATNIP.get()), false).isEmpty(), "cod and catnip go in");
        bad.setStackInSlot(0, new ItemStack(Items.DIRT));
        bad.setStackInSlot(1, new ItemStack(Items.DIRT));
        h.runAfterDelay(20, () -> { // skip the minutes of waiting, for both
            for (BlockPos at : List.of(AT, other)) {
                ((com.kittytalents.block.KittenIncubatorBlockEntity) h.getBlockEntity(at)).setProgress(com.kittytalents.block.KittenIncubatorBlockEntity.maxProgress() - 5);
            }
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(good.getStackInSlot(2).is(ModItems.TALENTED_CAT_SPAWN_EGG.get()), "a kitten");
            h.assertTrue(bad.getStackInSlot(2).isEmpty() && bad.getStackInSlot(0).getCount() == 1, "dirt makes no kitten");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testBathWashesEveryCat(GameTestHelper h) {
        h.setBlock(AT, com.kittytalents.registry.ModBlocks.CAT_BATH.get());
        ((com.kittytalents.block.CatBathBlockEntity) h.getBlockEntity(AT)).setWaterLevel(3);
        List<TalentedCat> cats = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 2 + i));
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 6000));
            cats.add(c);
        }
        h.succeedWhen(() -> cats.forEach(c -> h.assertFalse(c.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "washed clean")));
    }

    // ---------------------------------------------------------------- combat and talents

    private static net.minecraft.world.entity.monster.Zombie dummy(GameTestHelper h, BlockPos at) {
        var z = h.spawn(EntityType.ZOMBIE, at);
        z.setNoAi(true);
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // no burning in the sun
        z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
        z.setHealth(400);
        return z;
    }

    private static float hit(TalentedCat c, net.minecraft.world.entity.LivingEntity victim, float amount) {
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurt(c.damageSources().mobAttack(c), amount);
        return before - victim.getHealth();
    }

    /** Behind the target and looking at it; not with a wall there, and not across the map. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testShadowStrikeLandsBehind(GameTestHelper h) {
        with(h, owner -> {
            var z = dummy(h, new BlockPos(3, 2, 3));
            z.setYRot(0); // looks south
            TalentedCat c = cat(h, owner);
            c.moveTo(z.getX(), z.getY(), z.getZ() + 2);
            c.setTarget(z);
            c.setEnergy(100);
            var strike = com.kittytalents.ability.CatAbilities.get("shadow_strike");
            h.assertTrue(strike.tryCast(c, owner), "cast");
            h.assertTrue(c.getZ() < z.getZ() - 1, "behind a target that looks south, at z " + (c.getZ() - z.getZ()));
            h.assertTrue(c.getLookAngle().dot(z.position().subtract(c.position()).normalize()) > 0.7, "looking at it");
        });
    }

    /** Dual Strike's second hit reset the combo each time, so a Nekomata never got to its finisher. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void testTwoHitsInOneStrikeKeepTheCombo(GameTestHelper h) {
        var z = dummy(h, new BlockPos(3, 2, 3));
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 3));
        c.setNoAi(true);
        for (int i = 0; i < 4; i++) {
            int step = i + 1;
            h.runAfterDelay(5 + i * 20, () -> {
                hit(c, z, 2);
                hit(c, z, 2);
                h.assertTrue(c.combat().comboStep == step, "step " + step + ", not " + c.combat().comboStep);
                if (step == 4) h.succeed();
            });
        }
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testDodgingFireEarnsNothing(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTalentLevel(Talents.FELINE_REFLEXES, 5);
        var z = dummy(h, new BlockPos(3, 2, 4));
        c.setEnergy(20);
        c.combat().dodgeEnd = c.combat().perfectDodgeEnd = h.getLevel().getGameTime() + 10;
        c.hurt(c.damageSources().inFire(), 1);
        h.assertTrue(c.getEnergy() == 20, "nothing for dodging fire");
        c.hurt(z.damageSources().mobAttack(z), 1);
        c.hurt(z.damageSources().mobAttack(z), 1);
        h.assertTrue(c.getEnergy() == 45, "25 for the first attack only: " + c.getEnergy());
        c.combat().dodgeEnd = -1;
        for (int i = 0; i < 60; i++) {
            c.setHealth(c.getMaxHealth());
            c.invulnerableTime = 0;
            c.hurt(c.damageSources().drown(), 1);
            h.assertTrue(c.getHealth() < c.getMaxHealth(), "nobody parries drowning");
        }
        h.succeed();
    }

    /** 0.70 for a Healer, weak elements and so on left pests alive. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testExterminatorKillsAtOnce(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTalentLevel(Talents.MOUSER, Talents.MOUSER.getMaxLevel());
        c.setCatRole(com.kittytalents.combat.CatRole.HEALER);
        h.assertTrue(com.kittytalents.talent.effect.TalentEngine.isMastered(c, Talents.MOUSER), "mastered");
        var spider = h.spawn(EntityType.SPIDER, new BlockPos(3, 2, 3));
        c.doHurtTarget(spider);
        h.assertTrue(spider.isDeadOrDying(), "dead, not at " + spider.getHealth());
        h.succeed();
    }

    /** Poison, burn, bleed and shock kills belong to the cat that caused them. */
    @GameTest(template = "empty", timeoutTicks = 80)
    public static void testPoisonKillsCountForTheCat(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setNoAi(true);
        var pillager = h.spawn(EntityType.PILLAGER, new BlockPos(4, 2, 4));
        pillager.setNoAi(true);
        pillager.setHealth(1);
        com.kittytalents.combat.FelineStatusEffects.applyStatus(pillager, com.kittytalents.combat.FelineStatusType.POISON, 2, 60, c);
        h.succeedWhen(() -> {
            h.assertTrue(pillager.isDeadOrDying(), "poisoned to death");
            h.assertTrue(pillager.getLastDamageSource() != null && pillager.getLastDamageSource().getEntity() == c, "by the cat");
        });
    }

    /** 1.3 x 1.25 and 0.8 x 0.85; the guide says 30% and 20%. */
    @GameTest(template = "empty", timeoutTicks = 20, batch = "neko_night_damage")
    public static void testNekoNightDamageCountsOnce(GameTestHelper h) {
        var z = dummy(h, new BlockPos(3, 2, 3));
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
        z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setNoAi(true);
        c.setTalentLevel(Talents.CRITICAL_CLAWS, 0);
        c.setCatRole(com.kittytalents.combat.CatRole.TANK); // no crits
        float plain = hit(c, z, 10);
        c.combat().comboStep = 0;
        c.combat().comboExpiry = 0;
        com.kittytalents.event.NekoNightManager.startNekoNight(h.getLevel());
        try {
            z.removeAllEffects();
            com.kittytalents.combat.FelineStatusEffects.clearAllStatuses(z);
            float night = hit(c, z, 10);
            h.assertTrue(Math.abs(night - plain * 0.8F) < 0.05F, "20% less, not " + night + " of " + plain);
        } finally {
            com.kittytalents.event.NekoNightManager.stopNekoNight(h.getLevel());
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testHissFliesPastFriends(GameTestHelper h) {
        var z = dummy(h, new BlockPos(3, 2, 6));
        var villager = h.spawn(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        villager.setNoAi(true);
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(3, 2, 1));
        c.setNoAi(true);
        c.setTarget(z);
        for (int i = 0; i < 2; i++) {
            var p = new com.kittytalents.entity.FelineHissProjectileEntity(h.getLevel(), c, 5);
            p.setPos(c.getX(), c.getY() + 0.6, c.getZ());
            p.shoot(0, 0.05, 1, 1.3F, 0);
            if (i == 1) p.setFollowUp();
            h.getLevel().addFreshEntity(p);
        }
        h.succeedWhen(() -> {
            h.assertTrue(villager.getHealth() == villager.getMaxHealth(), "the villager is fine");
            h.assertTrue(z.getHealth() <= 390.5F, "both shots hurt the zombie: " + z.getHealth());
        });
    }

    /** /kill and the void are final, and the recharge is saved with the cat. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testGuardianRechargeIsSaved(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.combat().guardianReadyAt = 123456;
        var tag = c.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        TalentedCat again = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 4));
        again.load(tag);
        h.assertTrue(again.combat().guardianReadyAt == 123456, "still recharging after a reload");
        again.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void testGatePurrClosesBehindAnOrder(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, owner);
        c.setNoAi(true);
        c.setTalentLevel(Talents.GATE_PURR, Talents.GATE_PURR.getMaxLevel());
        BlockPos gate = new BlockPos(3, 2, 4), iron = new BlockPos(4, 2, 3);
        h.setBlock(gate, net.minecraft.world.level.block.Blocks.OAK_FENCE_GATE);
        h.setBlock(iron, net.minecraft.world.level.block.Blocks.IRON_DOOR);
        var open = net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
        h.runAfterDelay(30, () -> {
            h.assertTrue(h.getBlockState(gate).getValue(open), "the gate opens");
            h.assertFalse(h.getBlockState(iron).getValue(open), "the iron door doesn't");
            c.discard();
        });
        h.runAfterDelay(70, () -> {
            h.assertFalse(h.getBlockState(gate).getValue(open), "closed after the cat was gone");
            leave(h, owner);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCelestialPurrAndSoulFlame(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setCatLevel(50);
            c.setEnergy(200);
            int before = c.getEnergy();
            h.assertFalse(com.kittytalents.ability.CatAbilities.get("soul_flame_barrage").tryCast(c, owner), "nobody to hit");
            h.assertTrue(c.getEnergy() == before, "so no Energy spent");
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 600));
            h.assertTrue(com.kittytalents.ability.CatAbilities.get("celestial_purr").tryCast(c, owner), "cast");
            h.assertFalse(c.hasEffect(net.minecraft.world.effect.MobEffects.WITHER), "Wither is a debuff too");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testExpressDeliveryStartsWithTheJob(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTalentLevel(Talents.LOGISTICS_WHISKERS, Talents.LOGISTICS_WHISKERS.getMaxLevel());
        var speed = net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED;
        double idle = c.getAttributeBaseValue(speed);
        c.setCatMode(CatMode.WORK);
        h.assertTrue(c.getAttributeBaseValue(speed) > idle * 1.1, "faster at work");
        c.setCatMode(CatMode.WANDER);
        h.assertTrue(Math.abs(c.getAttributeBaseValue(speed) - idle) < 1e-6, "and back");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTwineDodgeBlocksTheHit(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setEnergy(50);
            h.assertTrue(com.kittytalents.entity.TwineMoves.executeDodge(c, owner, 1), "dodged");
            float health = c.getHealth();
            var z = dummy(h, new BlockPos(5, 2, 5));
            c.hurt(z.damageSources().mobAttack(z), 13);
            h.assertTrue(c.getHealth() == health, "the hit missed");
        });
    }

    // ---------------------------------------------------------------- behaviour and events

    /** Goals tick every second tick: "tickCount % 10 == 0" never came true for cats with an odd id. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testNightProwlerWorksForEveryCat(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTalentLevel(Talents.NIGHT_PROWLER, 1);
        var creeper = h.spawn(EntityType.CREEPER, new BlockPos(4, 2, 2));
        var goal = new com.kittytalents.entity.ai.CatCreeperWardenGoal(c);
        for (int tick = 1; tick <= 11; tick += 2) {
            c.tickCount = tick;
            goal.tick();
        }
        h.assertTrue(creeper.getDeltaMovement().horizontalDistance() > 0.3, "the creeper is pushed away");
        h.succeed();
    }

    /** The vanilla sit goal sits a cat down whose owner is offline; guards and workers stopped. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void testCatWithOwnerAwayKeepsStanding(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTame(true);
        c.setOwnerUUID(java.util.UUID.randomUUID());
        c.setCatMode(CatMode.GUARD);
        c.setOrderedToSit(false);
        h.runAfterDelay(60, () -> {
            h.assertFalse(c.isInSittingPose(), "not told to sit");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testSittingCatStillSitsAfterLoading(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setOrderedToSit(true);
            var tag = new net.minecraft.nbt.CompoundTag();
            c.saveWithoutId(tag);
            c.discard();
            TalentedCat again = ModEntities.TALENTED_CAT.get().create(h.getLevel());
            again.load(tag);
            h.assertTrue(again.isOrderedToSit(), "still told to sit");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTamedHorsesAndPetsAreFriends(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            var horse = h.spawn(EntityType.HORSE, new BlockPos(4, 2, 4));
            h.assertFalse(com.kittytalents.ai.CatTargeting.isFriendly(c, horse), "a wild horse is no friend");
            horse.setTamed(true);
            h.assertTrue(com.kittytalents.ai.CatTargeting.isFriendly(c, horse), "a tamed one is");
        });
    }

    /** A cat in Stay or Guard walked back to where it stood before it was carried or called. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCarriedCatHoldsTheNewPlace(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            c.setGuardPost(c.blockPosition().offset(500, 0, 0));
            c.holdThisPlace();
            h.assertTrue(c.getGuardPost() == null && c.blockPosition().equals(c.getModeAnchor()), "anchor at " + c.getModeAnchor());
            BlockPos post = c.blockPosition().offset(3, 0, 0);
            c.setGuardPost(post);
            c.holdThisPlace();
            h.assertTrue(post.equals(c.getGuardPost()), "a post right here stays");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testMilestonesAreNotSkipped(GameTestHelper h) {
        h.assertTrue(com.kittytalents.cinematics.CinematicTriggers.highestMilestone(8, 12) == 10, "8 to 12 passes 10");
        h.assertTrue(com.kittytalents.cinematics.CinematicTriggers.highestMilestone(10, 12) == 0, "10 was before");
        h.assertTrue(com.kittytalents.cinematics.CinematicTriggers.highestMilestone(9, 31) == 30, "the highest one");
        h.succeed();
    }

    /** Runs a goal by hand: the brain has others that would interfere. */
    private static boolean run(net.minecraft.world.entity.ai.goal.Goal goal, boolean[] going) {
        if (!going[0]) {
            if (!goal.canUse()) return false;
            goal.start();
            going[0] = true;
        } else if (!goal.canContinueToUse()) {
            goal.stop();
            going[0] = false;
            return false;
        }
        goal.tick();
        return true;
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void testSoulTorchStaysASoulTorch(GameTestHelper h) {
        // Walls and a roof: cats only place torches in the dark, and a lamp in the test next door lit this one up.
        for (BlockPos at : BlockPos.betweenClosed(0, 2, 0, 7, 6, 7)) {
            if (at.getX() == 0 || at.getX() == 7 || at.getZ() == 0 || at.getZ() == 7 || at.getY() == 6) h.setBlock(at, net.minecraft.world.level.block.Blocks.STONE);
        }
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTalentLevel(Talents.TORCH_KITTY, 5);
        c.setTalentLevel(Talents.NIGHT_PROWLER, 0);
        c.getCatPack().addItem(new ItemStack(Items.SOUL_TORCH, 3));
        c.goalSelector.removeAllGoals(g -> true);
        var goal = new com.kittytalents.entity.ai.CatPlaceTorchGoal(c);
        boolean[] going = {false};
        h.onEachTick(() -> run(goal, going));
        h.succeedWhen(() -> {
            var box = new AABB(h.absolutePos(new BlockPos(3, 2, 3))).inflate(6);
            h.assertTrue(h.getLevel().getBlockStates(box).noneMatch(s -> s.is(net.minecraft.world.level.block.Blocks.TORCH)), "a plain torch from soul torches");
            h.assertTrue(h.getLevel().getBlockStates(box).anyMatch(s -> s.is(net.minecraft.world.level.block.Blocks.SOUL_TORCH)), "a soul torch stands");
        });
    }

    /** The bed goal could never run for a downed cat, so a bed never saved one. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void testDownedCatRecoversOnItsBed(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTame(true);
        c.setOwnerUUID(java.util.UUID.randomUUID());
        h.setBlock(AT, com.kittytalents.registry.ModBlocks.CAT_BED.get());
        c.setHomeBedPos(h.absolutePos(AT));
        c.setIncapacitated(true);
        h.succeedWhen(() -> h.assertFalse(c.isIncapacitated(), "up again, health " + c.getHealth()));
    }

    /** The nearest bowl stands behind glass: the cat starved in front of it. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void testHungryCatSkipsABowlBehindAWall(GameTestHelper h) {
        BlockPos shut = new BlockPos(3, 2, 1), open = new BlockPos(1, 2, 6);
        for (BlockPos at : List.of(shut, open)) {
            h.setBlock(at, com.kittytalents.registry.ModBlocks.CAT_FOOD_BOWL.get());
            ((com.kittytalents.block.CatFoodBowlBlockEntity) h.getBlockEntity(at)).getInventory().setStackInSlot(0, new ItemStack(Items.COOKED_COD, 16));
        }
        for (int x = 0; x <= 6; x++) for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(x, y, 2), net.minecraft.world.level.block.Blocks.GLASS);
        for (int x = 0; x <= 6; x++) h.setBlock(new BlockPos(x, 5, 1), net.minecraft.world.level.block.Blocks.GLASS);
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(3, 2, 3));
        c.goalSelector.removeAllGoals(g -> true);
        c.setHunger(50);
        var goal = new com.kittytalents.entity.ai.CatEatFromBowlGoal(c);
        boolean[] going = {false};
        h.onEachTick(() -> run(goal, going));
        h.succeedWhen(() -> h.assertTrue(c.getHunger() > 50, "ate from the open bowl, stands at " + h.relativePos(c.blockPosition())));
    }

    /** With its owner away a cat picked the same item up and dropped it, forever. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void testNoFetchingWithoutOwner(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        c.setTame(true);
        c.setOwnerUUID(java.util.UUID.randomUUID());
        c.setCatMode(CatMode.FETCH);
        c.setOrderedToSit(false);
        h.spawnItem(Items.STICK, 4, 2, 4);
        h.runAfterDelay(60, () -> {
            h.assertTrue(c.getCarriedToy().isEmpty() && onGround(h, Items.STICK).size() == 1, "the stick stays where it is");
            h.succeed();
        });
    }

    /** Unaware target round a corner: melee left it to the stalk and the pounce, and neither could see it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void testCatGoesForATargetRoundTheCorner(GameTestHelper h) {
        for (int z = 0; z <= 4; z++) for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(3, y, z), net.minecraft.world.level.block.Blocks.STONE);
        var victim = dummy(h, new BlockPos(5, 2, 1));
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        c.setCatMode(CatMode.AGGRESSIVE);
        h.onEachTick(() -> { if (c.getTarget() != victim) c.setTarget(victim); });
        h.succeedWhen(() -> h.assertTrue(victim.getHealth() < 400, "the cat gets to it"));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testNoCatnipForCreativePlayers(GameTestHelper h) {
        with(h, owner -> {
            owner.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            BlockPos at = h.absolutePos(AT);
            var grass = net.minecraft.world.level.block.Blocks.GRASS.defaultBlockState();
            for (int i = 0; i < 150; i++) {
                com.kittytalents.event.ForgeEvents.onBlockBreak(new net.minecraftforge.event.level.BlockEvent.BreakEvent(h.getLevel(), at, grass, owner));
            }
            h.assertTrue(onGround(h, ModItems.CATNIP.get()).isEmpty(), "no catnip");
        });
    }

    // ---------------------------------------------------------------- screens, guns and data

    /** The G card offered the skill on V, the server refused it, and the card was stuck for good. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testAbilityCardsSkipSkillsInOtherSlots(GameTestHelper h) {
        var ids = com.kittytalents.ability.CatAbilities.getSkills().stream().map(com.kittytalents.ability.CatAbility::getId).toList();
        String v = "feline_dash", b = "healing_purr", g = "feline_hiss";
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < ids.size() * 2; i++) {
            g = com.kittytalents.core.component.CatLoadout.next(ids, g, List.of(v, b));
            h.assertFalse(g.equals(v) || g.equals(b), "offers " + g + " twice");
            seen.add(g);
        }
        h.assertTrue(seen.size() == ids.size() - 2, "reaches every other skill, got " + seen.size() + " of " + (ids.size() - 2));
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testSleepingBodyUsesNothing(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            h.assertTrue(com.kittytalents.entity.TwineManager.start(owner, c), "twined");
            ItemStack pearls = new ItemStack(Items.ENDER_PEARL, 4);
            owner.setItemInHand(InteractionHand.MAIN_HAND, pearls);
            owner.gameMode.useItem(owner, h.getLevel(), pearls, InteractionHand.MAIN_HAND);
            int left = owner.getMainHandItem().getCount();
            com.kittytalents.entity.TwineManager.endForPlayer(owner, null);
            h.assertTrue(left == 4, "the body threw a pearl, " + left + " left");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCooldownsReachTheTwinedClient(GameTestHelper h) {
        TalentedCat server = h.spawn(ModEntities.TALENTED_CAT.get(), AT), client = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        server.setAbilityCooldown("catnip_frenzy", 1234);
        client.setAbilityCooldown("apex_predator", 99); // guessed, and refused by the server
        client.combat().readCooldowns(server.combat().writeCooldowns());
        h.assertTrue(client.getAbilityCooldown("catnip_frenzy") == 1234, "the real cast");
        h.assertTrue(client.getAbilityCooldown("apex_predator") == server.getAbilityCooldown("apex_predator"), "the guess is gone");
        h.succeed();
    }

    /** These were code, so JEI and datapacks didn't know them. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testOvenRecipesAreData(GameTestHelper h) {
        Item[][] bakes = {{ModItems.CATNIP.get(), Items.WHEAT, ModItems.CATNIP_TREAT.get()}, {ModItems.CATNIP.get(), Items.GOLD_INGOT, ModItems.SUPER_CATNIP_TREAT.get()},
                {ModItems.CATNIP.get(), Items.DIAMOND, ModItems.MASTER_CATNIP_TREAT.get()}, {Items.COOKED_SALMON, ModItems.RICE_BOWL.get(), ModItems.SALMON_SUSHI.get()}};
        for (Item[] bake : bakes) {
            var in = new net.minecraft.world.SimpleContainer(new ItemStack(bake[0]), new ItemStack(bake[1]), ItemStack.EMPTY);
            var recipe = h.getLevel().getRecipeManager().getRecipeFor(com.kittytalents.registry.ModRecipes.TREAT_BAKING_TYPE.get(), in, h.getLevel());
            h.assertTrue(recipe.isPresent() && recipe.get().getResult().is(bake[2]), "a recipe for " + bake[2]);
        }
        h.succeed();
    }

    private static ItemStack gun(String id) {
        return com.kittytalents.compat.tacz.TacZCompat.makeGun(new net.minecraft.resources.ResourceLocation("tacz", id));
    }

    /** With TaCZ only: counting, stowing and the magazine (skipped without it). */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testGunAmmoIsCountedRight(GameTestHelper h) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) { h.succeed(); return; }
        for (String id : List.of("uzi", "ak47", "glock_17")) {
            ItemStack gun = gun(id);
            for (int n : new int[]{0, 1, 7}) {
                com.kittytalents.compat.tacz.TacZCompat.setAmmoCount(gun, n);
                int got = com.kittytalents.compat.tacz.TacZCompat.getAmmoCount(gun);
                h.assertTrue(got == n, id + " with " + n + " rounds counts " + got);
            }
        }
        ItemStack mini = gun("minigun");
        com.kittytalents.compat.tacz.TacZCompat.setAmmoCount(mini, 50);
        h.assertTrue(com.kittytalents.compat.tacz.TacZCompat.getMaxAmmoCount(mini) == 0 && com.kittytalents.compat.tacz.TacZCompat.getAmmoCount(mini) == 0,
                "the Minigun has no magazine");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testEmptyGunIsNotHidden(GameTestHelper h) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) { h.succeed(); return; }
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), AT);
        ItemStack gun = gun("ak47");
        com.kittytalents.compat.tacz.TacZCompat.setAmmoCount(gun, 0);
        c.setTalentLevel(Talents.KITTY_PACK, 0);
        c.setEquippedWeapon(gun);
        com.kittytalents.compat.tacz.TacZCompat.handleEmptyAmmoSwapOrStow(c);
        h.assertTrue(c.hasEquippedGun() && !c.canShoot(), "without a pack it keeps the empty gun");
        c.setTalentLevel(Talents.KITTY_PACK, 1);
        com.kittytalents.compat.tacz.TacZCompat.handleEmptyAmmoSwapOrStow(c);
        h.assertTrue(!c.hasEquippedGun() && !c.getCatPack().getItem(0).isEmpty(), "with one it stows it where the owner can see it");
        h.succeed();
    }

    /** It never noticed its stock target, as everything it made went straight into the station. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testGunsmithStopsAtItsTarget(GameTestHelper h) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) { h.succeed(); return; }
        var s = station(h, new BlockPos(4, 2, 2));
        TalentedCat c = worker(h, AT, com.kittytalents.work.CatJob.GUNSMITH);
        c.setTalentLevel(Talents.CAT_ARMORY, 5);
        c.getJobData().setStationPos(h.absolutePos(new BlockPos(4, 2, 2)));
        c.getJobData().setStockTarget(150);
        c.goalSelector.removeAllGoals(g -> true);
        for (Item i : List.of(Items.COPPER_INGOT, Items.GUNPOWDER, Items.IRON_INGOT, Items.GOLD_INGOT)) c.getCatPack().addItem(new ItemStack(i, 64));
        int crafts = 0;
        while (crafts < 50 && com.kittytalents.compat.tacz.TacZCompat.canCraftSelectedGunsmithRecipe(c)) {
            com.kittytalents.compat.tacz.TacZCompat.craftSelectedGunsmithRecipe(c);
            crafts++;
        }
        h.assertTrue(crafts > 0 && crafts < 50, "stops at the target, crafted " + crafts + " times, recipes " + com.kittytalents.compat.tacz.TacZCompat.getAvailableGunsmithRecipes(h.getLevel(), c.getCatLevel()).size());
        java.util.Set<String> kinds = new java.util.HashSet<>();
        for (int i = 0; i < s.getInventory().getSlots(); i++) {
            ItemStack made = s.getInventory().getStackInSlot(i);
            if (com.kittytalents.compat.tacz.TacZCompat.isAmmo(made)) kinds.add(made.getHoverName().getString());
        }
        h.assertTrue(kinds.size() <= 1, "one kind only: " + kinds);
        h.assertTrue(com.kittytalents.compat.tacz.TacZCompat.isGunsmithStockFull(c), "and says that its stock is full");
        h.succeed();
    }

    /** After every craft it emptied the whole pack into the station, the owner's netherite armor included. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testGunsmithLeavesYourGearInThePack(GameTestHelper h) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) { h.succeed(); return; }
        var s = station(h, new BlockPos(4, 2, 2));
        TalentedCat c = worker(h, AT, com.kittytalents.work.CatJob.GUNSMITH);
        c.setTalentLevel(Talents.CAT_ARMORY, 5);
        c.getJobData().setStationPos(h.absolutePos(new BlockPos(4, 2, 2)));
        c.goalSelector.removeAllGoals(g -> true);
        c.getCatPack().addItem(new ItemStack(Items.NETHERITE_CHESTPLATE));
        for (Item i : List.of(Items.COPPER_INGOT, Items.GUNPOWDER, Items.IRON_INGOT, Items.GOLD_INGOT)) c.getCatPack().addItem(new ItemStack(i, 64));
        h.assertTrue(com.kittytalents.compat.tacz.TacZCompat.craftSelectedGunsmithRecipe(c), "it crafts");
        boolean ammo = false, other = false;
        for (int i = 0; i < s.getInventory().getSlots(); i++) {
            ItemStack in = s.getInventory().getStackInSlot(i);
            if (com.kittytalents.compat.tacz.TacZCompat.isAmmo(in)) ammo = true;
            else if (!in.isEmpty()) other = true;
        }
        h.assertTrue(ammo && !other, "the station gets the ammo and nothing else");
        h.assertTrue(c.getCatPack().countItem(Items.NETHERITE_CHESTPLATE) == 1, "the armor stays in the pack");
        h.succeed();
    }

    /** Material put in the pack of a working cat goes to the supply slots; its gear stays. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void testWorkerRefillsTheStationFromItsPack(GameTestHelper h) {
        var s = station(h, new BlockPos(4, 2, 2));
        TalentedCat c = worker(h, AT, com.kittytalents.work.CatJob.LUMBERJACK);
        s.bindWorker(c);
        for (int i = 0; i < 3; i++) c.getCatPack().addItem(new ItemStack(Items.OAK_SAPLING, 64));
        c.getCatPack().addItem(new ItemStack(Items.NETHERITE_CHESTPLATE));
        int from = com.kittytalents.block.KittyWorkStationBlockEntity.SUPPLY_START, to = com.kittytalents.block.KittyWorkStationBlockEntity.SUPPLY_END;
        com.kittytalents.work.WorkInventoryHelper.restockSupplies(c, s, i -> i.is(net.minecraft.tags.ItemTags.SAPLINGS), i -> 64);
        h.assertTrue(stationCount(s, Items.OAK_SAPLING, from, to) == 64 && packCount(c, Items.OAK_SAPLING) == 128, "one stack for the station, got " + stationCount(s, Items.OAK_SAPLING, from, to));
        for (int i = from; i < to; i++) if (s.getInventory().getStackInSlot(i).is(Items.OAK_SAPLING)) s.getInventory().setStackInSlot(i, new ItemStack(Items.OAK_SAPLING, 1));
        h.succeedWhen(() -> { // and the working cat does it by itself
            h.assertTrue(stationCount(s, Items.OAK_SAPLING, from, to) == 64, "not refilled: " + stationCount(s, Items.OAK_SAPLING, from, to) + ", " + c.getWorkStatus());
            h.assertTrue(stationCount(s, Items.NETHERITE_CHESTPLATE, from, to) == 0, "the armor is no material");
        });
    }

    /** The limit could not be changed at all. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testStockLimitCanBeChanged(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            h.assertTrue(c.getStockLimit() == 100, "100 at first, not " + c.getStockLimit());
            var menu = new com.kittytalents.inventory.CatTalentMenu(1, owner.getInventory(), c);
            menu.clickMenuButton(owner, com.kittytalents.inventory.CatTalentMenu.BUTTON_MORE_STOCK);
            h.assertTrue(c.getStockLimit() == 150 && c.getJobData().getStockTarget() == 150, "150 next, not " + c.getStockLimit());
            menu.clickMenuButton(owner, com.kittytalents.inventory.CatTalentMenu.BUTTON_LESS_STOCK);
            menu.clickMenuButton(owner, com.kittytalents.inventory.CatTalentMenu.BUTTON_LESS_STOCK);
            h.assertTrue(c.getStockLimit() == 90, "then 100 and 90, not " + c.getStockLimit());
        });
    }

    /** Producing uses food, more for a higher tier, and makes no more of the better things. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testHabitatUsesFoodByTier(GameTestHelper h) {
        int[] left = new int[2];
        var tiers = List.of(com.kittytalents.entity.ProductionTier.STANDARD, com.kittytalents.entity.ProductionTier.NETHERITE);
        for (int t = 0; t < 2; t++) {
            BlockPos at = new BlockPos(2 + 3 * t, 2, 2);
            h.setBlock(at, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
            var be = (com.kittytalents.block.KittyHabitatBlockEntity) h.getBlockEntity(at);
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), at.above());
            c.setHunger(120); // so that it is not the worker who eats
            be.assignWorker(c.getUUID(), "Worker", com.kittytalents.entity.CatVariant.TABBY, tiers.get(t), 1, false, "");
            c.setProductionTier(tiers.get(t));
            BlockPos abs = h.absolutePos(at);
            for (int i = 0; i < 50; i++) com.kittytalents.block.KittyHabitatBlockEntity.tick(h.getLevel(), abs, be.getBlockState(), be);
            h.assertTrue(be.getProgress() == 0 && be.getStatus() == com.kittytalents.block.KittyHabitatBlockEntity.Status.NO_SUPPLIES, "nothing without food, but " + be.getStatus());
            be.getInventory().setStackInSlot(com.kittytalents.block.KittyHabitatBlockEntity.SLOT_FOOD_IN, new ItemStack(Items.COOKED_COD, 64));
            for (int i = 0; i < 20000 && be.getTotalCycles() < 20; i++) {
                c.setHunger(120);
                com.kittytalents.block.KittyHabitatBlockEntity.tick(h.getLevel(), abs, be.getBlockState(), be);
            }
            h.assertTrue(be.getTotalCycles() == 20, "worked, " + be.getTotalCycles() + " cycles, " + be.getStatus());
            left[t] = 64 - be.getInventory().getStackInSlot(com.kittytalents.block.KittyHabitatBlockEntity.SLOT_FOOD_IN).getCount();
        }
        h.assertTrue(left[0] == 2 && left[1] == 20, "20 products use 2 food for Standard and 20 for Netherite, not " + left[0] + " and " + left[1]);
        for (var tier : com.kittytalents.entity.ProductionTier.values()) h.assertTrue(tier.getProductionResult().getCount() == 1, tier + " makes one");
        h.succeed();
    }

    // ---------------------------------------------------------------- the 26.3 Fabric playtest (2026-12-25)

    /** At the cap every treat still gave a skill point, so a stack of Dire Treats gave as many as you liked. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTreatsStopAtTheLevelCap(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            int cap = com.kittytalents.config.KittyTalentsConfig.COMMON.maxCatLevel.get();
            c.setDireAwakened(true);
            c.setCatLevel(cap - 1);
            c.setSkillPoints(0);
            ItemStack treats = new ItemStack(com.kittytalents.registry.ModItems.DIRE_TREAT.get(), 5);
            click(owner, c, treats);
            h.assertTrue(c.getCatLevel() == cap && c.getSkillPoints() == 1 && treats.getCount() == 4,
                    "the last level: level " + c.getCatLevel() + ", " + c.getSkillPoints() + " points, " + treats.getCount() + " treats");
            click(owner, c, treats);
            click(owner, c, treats);
            h.assertTrue(c.getCatLevel() == cap && c.getSkillPoints() == 1 && treats.getCount() == 4,
                    "at the cap: level " + c.getCatLevel() + ", " + c.getSkillPoints() + " points, " + treats.getCount() + " treats");
        });
    }

    /** The Treat Oven burns each fuel as long as a furnace does. On 26.3 every fuel lasted 200 ticks. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testOvenFuelsLastAsLongAsInAFurnace(GameTestHelper h) {
        net.minecraft.world.item.Item[] fuels = { Items.LAVA_BUCKET, Items.COAL, Items.STICK };
        int[] ticks = { 20000, 1600, 100 };
        BlockPos[] at = { new BlockPos(1, 2, 1), new BlockPos(3, 2, 1), new BlockPos(1, 2, 3) };
        var ovens = new com.kittytalents.block.TreatOvenBlockEntity[fuels.length];
        for (int i = 0; i < fuels.length; i++) {
            h.setBlock(at[i], com.kittytalents.registry.ModBlocks.TREAT_OVEN.get());
            ovens[i] = (com.kittytalents.block.TreatOvenBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at[i]));
            var inv = ovens[i].getInventory();
            inv.setStackInSlot(0, new ItemStack(com.kittytalents.registry.ModItems.CATNIP.get(), 8));
            inv.setStackInSlot(1, new ItemStack(Items.WHEAT, 8));
            inv.setStackInSlot(2, new ItemStack(Items.COD, 8));
            inv.setStackInSlot(com.kittytalents.block.TreatOvenBlockEntity.SLOT_FUEL, new ItemStack(fuels[i]));
        }
        h.runAfterDelay(10, () -> {
            for (int i = 0; i < fuels.length; i++) {
                h.assertTrue(ovens[i].getMaxBurnTime() == ticks[i] && ovens[i].getBurnTime() > ticks[i] - 20,
                        fuels[i] + " should burn " + ticks[i] + " ticks, burns " + ovens[i].getMaxBurnTime() + ", left " + ovens[i].getBurnTime());
            }
            h.assertTrue(ovens[0].getInventory().getStackInSlot(com.kittytalents.block.TreatOvenBlockEntity.SLOT_FUEL).is(Items.BUCKET), "the bucket stays");
            h.succeed();
        });
    }

    /** A Twined cat floats up from the bottom, dives on sneak and stays at the surface without help. */
    @GameTest(template = "arena", timeoutTicks = 260)
    public static void testTwinedCatSwims(GameTestHelper h) {
        for (int x = 3; x <= 7; x++) for (int z = 3; z <= 7; z++) for (int y = 2; y <= 5; y++) {
            boolean wall = x == 3 || x == 7 || z == 3 || z == 7;
            h.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER);
        }
        var owner = joinFakeOwner(h, new BlockPos(9, 2, 5));
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(5, 2, 5));
        c.tame(owner);
        double surface = h.absolutePos(new BlockPos(5, 5, 5)).getY() + 8.0D / 9.0D;
        h.assertTrue(com.kittytalents.entity.TwineManager.start(owner, c), "twined");
        double[] low = { Double.MAX_VALUE };
        h.onEachTick(() -> {
            if (c.tickCount > 80 && c.tickCount <= 130) low[0] = Math.min(low[0], c.getY());
            if (c.tickCount == 131) c.setShiftKeyDown(true);
        });
        h.runAfterDelay(200, () -> {
            double dived = c.getY();
            com.kittytalents.entity.TwineManager.endForPlayer(owner, null);
            leave(h, owner);
            h.assertTrue(low[0] > surface - 0.45D && low[0] < surface, "it should float with its head out: feet " + (surface - low[0]) + " below the surface");
            h.assertTrue(dived < surface - 1.5D, "sneak should dive, is " + (surface - dived) + " below the surface");
            h.succeed();
        });
    }

    /** The rider's own client moves a ridden cat, so this only checks that the cat pushes itself up. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testRiddenCatFloats(GameTestHelper h) {
        for (int x = 3; x <= 7; x++) for (int z = 3; z <= 7; z++) for (int y = 2; y <= 5; y++) {
            boolean wall = x == 3 || x == 7 || z == 3 || z == 7;
            h.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER);
        }
        var owner = joinFakeOwner(h, new BlockPos(9, 2, 5));
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(5, 2, 5));
        c.tame(owner);
        c.setCatMode(CatMode.FOLLOW);
        c.setOrderedToSit(false);
        h.assertTrue(owner.startRiding(c), "riding");
        h.runAfterDelay(5, () -> {
            boolean riding = c.getControllingPassenger() == owner, wet = c.isInWater();
            c.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            c.travel(net.minecraft.world.phys.Vec3.ZERO);
            double up = c.getDeltaMovement().y;
            owner.stopRiding();
            leave(h, owner);
            h.assertTrue(riding && wet, "ridden " + riding + ", in water " + wet);
            h.assertTrue(up > 0.0D, "a ridden cat under water should go up, moves " + up);
            h.succeed();
        });
    }

    /** A downed cat on its owner's head goes where they go, and gets better in the bed it is put down on. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void testDownedCatIsCarriedToABed(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        TalentedCat c = cat(h, owner);
        BlockPos bed = new BlockPos(5, 2, 5);
        h.setBlock(bed, com.kittytalents.registry.ModBlocks.CAT_BED.get());
        c.setIncapacitated(true);
        owner.setPos(c.getX() + 1.0D, c.getY(), c.getZ());
        h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.CARRY, c.getId(), null, net.minecraft.core.Direction.UP) && c.isCarriedBy(owner), "picked up");
        h.assertFalse(c.isPickable() || c.isPushable(), "in nobody's way");
        var to = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 2, 5)));
        owner.setPos(to.x, to.y, to.z);
        h.runAfterDelay(5, () -> {
            h.assertTrue(c.distanceToSqr(to.add(0.0D, owner.getBbHeight(), 0.0D)) < 0.1D, "on the head, not at " + c.position());
            h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.CARRY, -1, h.absolutePos(bed), net.minecraft.core.Direction.UP) && !c.isCarried(), "put down");
            h.assertTrue(c.blockPosition().equals(h.absolutePos(bed)) && h.absolutePos(bed).equals(c.getHomeBedPos()), "on the bed, not at " + h.relativePos(c.blockPosition()));
            h.succeedWhen(() -> {
                h.assertFalse(c.isIncapacitated(), "up again");
                leave(h, owner);
            });
        });
    }

    /** Its carrier leaves: the cat stays where they were. A stranger can't take it. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testCarriedCatStaysWhenItsCarrierLeaves(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, owner);
        c.setOrderedToSit(true);
        var stranger = joinFakeOwner(h, new BlockPos(3, 2, 4));
        h.assertFalse(com.kittytalents.core.HandsFree.apply(stranger, com.kittytalents.core.HandsFree.Kind.CARRY, c.getId(), null, net.minecraft.core.Direction.UP), "a stranger can't");
        leave(h, stranger);
        h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.CARRY, c.getId(), null, net.minecraft.core.Direction.UP), "its owner can");
        h.runAfterDelay(5, () -> leave(h, owner));
        h.runAfterDelay(20, () -> {
            h.assertTrue(!c.isCarried() && c.isAlive() && c.onGround(), "back on the ground, at " + h.relativePos(c.blockPosition()));
            h.succeed();
        });
    }

    /** The tools work without being in the hand, and the hand gets its own item back. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testToolsWorkFromThePack(GameTestHelper h) {
        with(h, owner -> {
            TalentedCat c = cat(h, owner);
            owner.setPos(c.getX() + 1.0D, c.getY(), c.getZ());
            ItemStack sword = new ItemStack(Items.IRON_SWORD), bag = new ItemStack(ModItems.TREAT_BAG.get()), board = new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get());
            owner.setItemInHand(InteractionHand.MAIN_HAND, sword);
            h.assertFalse(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.TREATS, -1, null, net.minecraft.core.Direction.UP), "no bag, no treats");
            owner.getInventory().setItem(20, bag);
            owner.getInventory().setItem(21, board);
            owner.getInventory().setItem(22, new ItemStack(ModItems.CATNIP_TREAT.get(), 3));
            var treats = (com.kittytalents.item.CatnipTreatBagItem) bag.getItem();
            h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.TREATS, -1, null, net.minecraft.core.Direction.UP) && treats.getStoredTreats(owner.getInventory().getItem(20)) == 3, "treats put away");
            c.setHunger(40);
            h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.TREATS, -1, null, net.minecraft.core.Direction.UP) && c.getHunger() > 40, "the hungry cat nearby is fed");
            h.assertTrue(com.kittytalents.core.HandsFree.apply(owner, com.kittytalents.core.HandsFree.Kind.CLIPBOARD, c.getId(), null, net.minecraft.core.Direction.UP)
                    && com.kittytalents.util.ItemNbt.get(owner.getInventory().getItem(21)).contains("CatName"), "the clipboard selects the cat");
            h.assertTrue(owner.getMainHandItem() == sword && owner.getInventory().getItem(20).is(ModItems.TREAT_BAG.get()), "everything is where it was");
        });
    }
}
