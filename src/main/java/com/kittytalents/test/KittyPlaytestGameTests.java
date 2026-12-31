package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.block.KittenIncubatorBlock;
import com.kittytalents.block.KittenIncubatorBlockEntity;
import com.kittytalents.compat.curios.CuriosCompat;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.inventory.CatPackMenu;
import com.kittytalents.network.PacketOpenCatPack;
import com.kittytalents.registry.ModBlocks;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.kittytalents.test.KittyTalentGameTests.joinFakeOwner;
import static com.kittytalents.test.KittyTalentGameTests.leave;

/** What the 6.1.3 playtest on a phone found and asked for (docs/notes/2026-12-25-6.1.3-playtest.md). */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyPlaytestGameTests {
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private static TalentedCat cat(GameTestHelper h, TestPlayer owner, BlockPos at, boolean female) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), at);
        c.tame(owner);
        c.setCatMode(CatMode.FOLLOW);
        c.setOrderedToSit(false);
        c.setFemale(female);
        return c;
    }

    // ---------------------------------------------------------------- Twine: only sky in a cave

    /** The client draws the chunks around the body: at a phone's render distance 32 blocks away was out of them. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTwineBodyStaysInsideTheDrawnChunks(GameTestHelper h) {
        for (int view = 2; view <= 32; view++) {
            // Worst case: the body at the near edge of its chunk still has view chunks drawn past it.
            h.assertTrue(TwineManager.bodyRange(view) <= view * 16 && TwineManager.bodyRange(view) <= 32, "render distance " + view + ": " + TwineManager.bodyRange(view));
        }
        var owner = joinFakeOwner(h, new BlockPos(2, 2, 2)); // a test player asks for the smallest view distance, 2
        try {
            TalentedCat c = cat(h, owner, AT, true);
            owner.moveTo(c.getX() + 6, c.getY(), c.getZ());
            h.assertFalse(TwineManager.bodyLeftBehind(owner, c), "6 blocks away is fine");
            owner.moveTo(c.getX() + 12, c.getY(), c.getZ());
            h.assertTrue(TwineManager.bodyLeftBehind(owner, c), "12 blocks away must follow at render distance 2");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** The view swung up and down by itself: each time the body followed, its own angles reached the client as mouse movement. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTwineBodyFollowsWithoutTurning(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(2, 2, 2));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            owner.setYRot(50.0F);
            owner.setXRot(35.0F);
            TwineManager.bringBody(owner, c);
            h.assertTrue(owner.distanceTo(c) < 4.0F, "the body is with the cat, " + owner.distanceTo(c) + " away");
            h.assertTrue(owner.getYRot() == 50.0F && owner.getXRot() == 35.0F, "the body turned to " + owner.getYRot() + ", " + owner.getXRot());
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** A sitting cat called from another dimension walked around looking seated, and a right-click made it follow. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCalledCatStillSits(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(2, 2, 2));
        try {
            TalentedCat old = cat(h, owner, AT, true);
            old.setCatMode(CatMode.DOCILE);
            var nether = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
            // There and back: each trip makes a fresh copy of the cat.
            BlockPos at = h.absolutePos(AT);
            nether.getChunk(at);
            TalentedCat there = (TalentedCat) com.kittytalents.util.CatTeleport.moveTo(old, nether, net.minecraft.world.phys.Vec3.atBottomCenterOf(at));
            h.assertTrue(there != null && there.isOrderedToSit(), "seated in the Nether");
            TalentedCat c = (TalentedCat) com.kittytalents.util.CatTeleport.moveTo(there, h.getLevel(), net.minecraft.world.phys.Vec3.atBottomCenterOf(at));
            var result = com.kittytalents.network.PacketConductCat.conduct(owner, c, com.kittytalents.network.PacketConductCat.Action.TO_SELF);
            h.assertTrue(result == com.kittytalents.network.PacketConductCat.Result.OK, "called: " + result);
            h.assertTrue(c.isOrderedToSit() && c.getCatMode() == CatMode.DOCILE, "a seated cat stays seated when called");
            c.toggleSit();
            h.assertTrue(c.getCatMode() == CatMode.FOLLOW && !c.isOrderedToSit() && !c.isInSittingPose(), "up again, and not in the sitting pose");
            c.toggleSit();
            h.assertTrue(c.getCatMode() == CatMode.DOCILE && c.isOrderedToSit(), "seated again");
            c.setOrderedToSit(false); // the whistle's Stand: up, but still in Stay mode
            c.toggleSit();
            h.assertTrue(c.getCatMode() == CatMode.DOCILE && c.isOrderedToSit(), "a standing cat in Stay mode sits, it doesn't follow");
            c.discard();
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** Untwining: the player comes out of the cat, standing beside it. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testUntwineStepsOutBesideTheCat(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setNoAi(true);
            TwineManager.start(owner, c);
            com.kittytalents.network.PacketTwineAction.apply(owner, c.getId(), com.kittytalents.network.PacketTwineAction.ActionType.TWINE_STOP, 0.0F);
            h.assertTrue(!TwineManager.isPlayerTwined(owner.getUUID()) && !TwineManager.isBodyHidden(owner.getUUID()), "the session is over");
            h.assertTrue(owner.distanceTo(c) < 2.0F, "beside the cat, not " + owner.distanceTo(c) + " away");
            h.assertTrue(h.getLevel().noCollision(owner), "not inside a block");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** A cat in a hole only a cat fits in: the player wakes up where the body rests. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testUntwineInATightHoleStaysWithTheBody(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setNoAi(true);
            for (BlockPos at : BlockPos.betweenClosed(AT.offset(-2, -1, -2), AT.offset(2, 3, 2)))
                if (!at.equals(AT)) h.setBlock(at, net.minecraft.world.level.block.Blocks.STONE);
            var bed = h.absolutePos(new BlockPos(1, 6, 1));
            owner.setPos(bed.getX() + 0.5D, bed.getY(), bed.getZ() + 0.5D);
            var before = owner.position();
            h.assertTrue(TwineManager.stepOutSpot(owner, c) == null, "no room beside the cat, but got " + TwineManager.stepOutSpot(owner, c));
            TwineManager.start(owner, c);
            com.kittytalents.network.PacketTwineAction.apply(owner, c.getId(), com.kittytalents.network.PacketTwineAction.ActionType.TWINE_STOP, 0.0F);
            h.assertTrue(owner.position().distanceTo(before) < 0.01D, "the player stays where the body was");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** It was put two blocks behind the cat even when that was solid rock. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTwineBodyIsNotPutInsideAWall(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(5, 2, 5));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            for (float yaw : new float[]{0, 90, 180, 270}) {
                c.setYRot(yaw);
                BlockPos wall = c.blockPosition().relative(Direction.fromYRot(yaw).getOpposite(), 2);
                for (int y = 0; y < 3; y++) h.getLevel().setBlockAndUpdate(wall.above(y), Blocks.STONE.defaultBlockState());
                Vec3 at = TwineManager.bodySpotNear(owner, c);
                h.assertTrue(h.getLevel().noCollision(owner, owner.getDimensions(Pose.STANDING).makeBoundingBox(at)), "in the wall at yaw " + yaw);
                h.assertTrue(at.distanceTo(c.position()) <= 2.01D, "next to the cat");
                for (int y = 0; y < 3; y++) h.getLevel().setBlockAndUpdate(wall.above(y), Blocks.AIR.defaultBlockState());
            }
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- breeding takes time

    private static List<TalentedCat> kittens(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(TalentedCat.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(8), TalentedCat::isBaby);
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testKittenIsBornLater(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(5, 2, 5));
        TalentedCat dad = cat(h, owner, AT, false), mom = cat(h, owner, AT.east(), true);
        try {
            dad.setInLove(owner);
            mom.setInLove(owner);
            dad.setSpiritCatnipPrimed(true);
            h.assertTrue(dad.canMate(mom), "ready to breed");
            dad.spawnChildFromBreeding(h.getLevel(), mom);
            h.assertTrue(kittens(h).isEmpty(), "no kitten at once");
            h.assertTrue(mom.isExpecting() && !dad.isExpecting(), "the mother carries it");
            h.assertTrue(mom.getKittenSeconds() == KittyTalentsConfig.COMMON.kittenSeconds.get(), "waits " + mom.getKittenSeconds() + " s");
            h.assertTrue(mom.getAge() > 0 && dad.getAge() > 0 && !mom.isInLove() && !dad.isInLove(), "both need a rest");

            // Not again before the birth, and no catnip wasted on it
            mom.setAge(0);
            dad.setAge(0);
            ItemStack catnip = new ItemStack(ModItems.BREEDING_CATNIP.get(), 2);
            catnip.getItem().interactLivingEntity(catnip, owner, mom, InteractionHand.MAIN_HAND);
            h.assertTrue(catnip.getCount() == 2 && !mom.isInLove(), "catnip refused while expecting");
            mom.setInLove(owner);
            dad.setInLove(owner);
            h.assertFalse(dad.canMate(mom), "no second kitten");
            mom.resetLove();
            dad.resetLove();

            // The wait survives saving; then make it short
            CompoundTag saved = mom.saveWithoutId(new CompoundTag());
            saved.putInt("KittenTicks", 10);
            mom.load(saved);
            h.assertTrue(mom.isExpecting(), "still expecting after loading");
        } finally {
            leave(h, owner);
        }
        java.util.UUID ownerId = owner.getUUID();
        h.runAfterDelay(30, () -> {
            var born = kittens(h);
            h.assertTrue(born.size() == 1, "one kitten, got " + born.size());
            TalentedCat kitten = born.get(0);
            h.assertTrue(ownerId.equals(kitten.getOwnerUUID()) && kitten.isTame(), "belongs to the owner");
            h.assertTrue(kitten.getMutation() == com.kittytalents.entity.CatBreedingManager.MutationType.NEKOMATA, "keeps what was rolled: Spirit Catnip makes a Nekomata");
            h.assertFalse(mom.isExpecting() || mom.saveWithoutId(new CompoundTag()).contains("Kitten"), "and it is over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testKittenAtOnceWhenConfigured(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(5, 2, 5));
        int before = KittyTalentsConfig.COMMON.kittenSeconds.get();
        try {
            KittyTalentsConfig.COMMON.kittenSeconds.set(0);
            TalentedCat dad = cat(h, owner, AT, false), mom = cat(h, owner, AT.east(), true);
            dad.setInLove(owner);
            mom.setInLove(owner);
            dad.spawnChildFromBreeding(h.getLevel(), mom);
            h.assertTrue(kittens(h).size() == 1 && !mom.isExpecting(), "0 seconds: at once");
        } finally {
            KittyTalentsConfig.COMMON.kittenSeconds.set(before);
            leave(h, owner);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- the Incubator takes time

    private static void click(GameTestHelper h, TestPlayer player, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = h.absolutePos(AT);
        ((KittenIncubatorBlock) ModBlocks.KITTEN_INCUBATOR.get()).use(h.getLevel().getBlockState(at), h.getLevel(), at, player,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** By hand, as a player does it. Two 9mm bullets used to make a kitten. */
    @GameTest(template = "empty", timeoutTicks = 320)
    public static void testIncubatorTakesItsTime(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.KITTEN_INCUBATOR.get());
        var be = (KittenIncubatorBlockEntity) h.getBlockEntity(AT);
        var owner = joinFakeOwner(h, new BlockPos(5, 2, 5));
        try {
            ItemStack bullets = TacZCompat.isLoaded() ? ammo() : new ItemStack(Items.IRON_NUGGET, 2);
            int had = bullets.getCount();
            click(h, owner, bullets);
            click(h, owner, bullets);
            h.assertTrue(bullets.getCount() == had && be.getInventory().getStackInSlot(0).isEmpty() && be.getInventory().getStackInSlot(1).isEmpty(), "takes no bullets");
            click(h, owner, new ItemStack(Items.COD));
            click(h, owner, new ItemStack(ModItems.CATNIP.get()));
            h.assertTrue(be.isWorking() && be.secondsLeft() == KittyTalentsConfig.COMMON.incubatorSeconds.get(), "works, " + be.secondsLeft() + " s left");
            click(h, owner, ItemStack.EMPTY);
            h.assertTrue(be.isWorking() && owner.getMainHandItem().isEmpty(), "asking for the time takes nothing out");
        } finally {
            leave(h, owner);
        }
        h.runAfterDelay(240, () -> { // it used to be done after 200
            h.assertTrue(be.getInventory().getStackInSlot(2).isEmpty() && be.isWorking(), "not done yet");
            int left = be.secondsLeft();
            var tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
            be.setProgress(0);
            be.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(be.secondsLeft() == left, "the time survives saving");
            var again = joinFakeOwner(h, new BlockPos(5, 2, 5));
            try {
                again.setShiftKeyDown(true);
                click(h, again, ItemStack.EMPTY);
                h.assertFalse(be.isWorking(), "sneaking takes an ingredient back");
                again.setShiftKeyDown(false);
                click(h, again, new ItemStack(ModItems.CATNIP.get()));
            } finally {
                leave(h, again);
            }
            be.setProgress(KittenIncubatorBlockEntity.maxProgress() - 5);
        });
        h.runAfterDelay(260, () -> {
            h.assertTrue(be.getInventory().getStackInSlot(2).is(ModItems.TALENTED_CAT_SPAWN_EGG.get()), "the kitten is ready");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- ammo pouch and Curios

    private static ItemStack ammo() {
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            ItemStack s = new ItemStack(item, 2);
            if (TacZCompat.isAmmo(s)) return s;
        }
        throw new IllegalStateException("TaCZ has no ammo item");
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testAmmoPouchOpens(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setTalentLevel(com.kittytalents.talent.Talents.KITTY_PACK, 1);
            h.assertTrue(PacketOpenCatPack.apply(owner, c.getId(), false) && owner.containerMenu instanceof CatPackMenu, "the pack opens");
            owner.closeContainer();
            PacketOpenCatPack.apply(owner, c.getId(), true);
            if (!TacZCompat.isLoaded()) {
                h.assertFalse(owner.containerMenu instanceof CatPackMenu, "no pouch without guns");
            } else {
                h.assertTrue(owner.containerMenu instanceof CatPackMenu, "the pouch opens");
                var menu = owner.containerMenu;
                ItemStack ammo = ammo();
                h.assertTrue(menu.slots.size() == 9 + 36, "nine slots and the inventory, got " + menu.slots.size());
                h.assertTrue(menu.getSlot(0).mayPlace(ammo) && !menu.getSlot(0).mayPlace(new ItemStack(Items.IRON_SWORD)), "ammo only");
                owner.getInventory().setItem(9, ammo.copy());
                owner.getInventory().setItem(10, new ItemStack(Items.IRON_SWORD));
                menu.quickMoveStack(owner, 9);
                menu.quickMoveStack(owner, 10);
                h.assertTrue(TacZCompat.isAmmo(c.getAmmoPouch().getItem(0)), "shift-click puts ammo in the cat's own pouch");
                h.assertTrue(owner.getInventory().getItem(10).is(Items.IRON_SWORD) && c.getEquippedWeapon().isEmpty(), "and leaves the sword");
                h.assertTrue(c.getCatPack().isEmpty(), "the pack is another place");
            }
            owner.closeContainer();
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** Playtest: "the Curios icon lights up but doesn't open". The server side, with our slots on the player. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCuriosMenuOpens(GameTestHelper h) {
        if (!CuriosCompat.isLoaded()) { h.succeed(); return; }
        var owner = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            Curios.check(h, owner);
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** Apart, so the class loads without Curios. */
    private static final class Curios {
        static void check(GameTestHelper h, TestPlayer owner) {
            var inv = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(owner).orElseThrow(() -> new IllegalStateException("no Curios inventory"));
            h.assertTrue(inv.getCurios().keySet().containsAll(List.of("belt", "charm", "hands")), "our slots, got " + inv.getCurios().keySet());
            owner.openMenu(new top.theillusivec4.curios.common.inventory.container.CuriosContainerProvider());
            h.assertTrue(owner.containerMenu instanceof top.theillusivec4.curios.common.inventory.container.CuriosContainer, "opened " + owner.containerMenu.getClass());
            ItemStack whistle = new ItemStack(ModItems.KITTY_WHISTLE.get());
            long fits = owner.containerMenu.slots.stream().filter(s -> s instanceof top.theillusivec4.curios.common.inventory.CurioSlot && s.mayPlace(whistle)).count();
            h.assertTrue(fits > 0, "a slot takes the Kitty Whistle");
            owner.closeContainer();
        }
    }

    // ---------------------------------------------------------------- the code audit of 2026-12-25

    /** The last item of a stack empties the hand after the click: what came back must not be in that slot. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testLastOrbAndMilkGiveTheirItemBack(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            net.minecraft.world.item.Item[][] pairs = {{ModItems.EMPTY_LOCATOR_ORB.get(), ModItems.FELINE_LOCATOR_ORB.get()}, {ModItems.CATNIP_MILK_BUCKET.get(), ModItems.CATNIP_BUCKET.get()}};
            for (var pair : pairs) {
                owner.getInventory().clearContent();
                owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pair[0]));
                owner.interactOn(c, InteractionHand.MAIN_HAND);
                h.assertTrue(owner.getInventory().countItem(pair[0]) == 0, pair[0] + " was not used");
                h.assertTrue(owner.getInventory().countItem(pair[1]) == 1, pair[1] + " is gone");
            }
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** The kitten on the way was in the Producer Stick's list and could be rebuilt into a second one. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testUnbornKittenIsNotInTheCatList(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        int seconds = KittyTalentsConfig.COMMON.kittenSeconds.get();
        try {
            KittyTalentsConfig.COMMON.kittenSeconds.set(300);
            TalentedCat mother = cat(h, owner, AT, true), father = cat(h, owner, new BlockPos(3, 2, 2), false);
            var dir = com.kittytalents.core.CatDirectory.get(h.getLevel());
            mother.spawnChildFromBreeding(h.getLevel(), father);
            h.assertTrue(mother.isExpecting(), "a kitten is on the way");
            CompoundTag kitten = mother.saveWithoutId(new CompoundTag()).getCompound("Kitten");
            java.util.UUID id = kitten.hasUUID("UUID") ? kitten.getUUID("UUID") : null;
            h.assertTrue(id != null && dir.getEntry(id) == null, "the unborn kitten is listed");
        } finally {
            KittyTalentsConfig.COMMON.kittenSeconds.set(seconds);
            leave(h, owner);
        }
        h.succeed();
    }

    /** With PvP off (or on the same team) the cat's claw and pounce leave players alone, like the player's own hand. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTwineClawFollowsThePvpRule(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        var stranger = joinFakeOwner(h, new BlockPos(2, 2, 3));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setYRot(0.0F);
            c.setXRot(0.0F);
            boolean hit = com.kittytalents.combat.CatDamage.twineStrikeTarget(c, owner, 2.2D, 0.35D) == stranger;
            h.assertTrue(hit == owner.canHarmPlayer(stranger), "the claw " + (hit ? "hits" : "misses") + ", but the player may" + (owner.canHarmPlayer(stranger) ? "" : " not"));
        } finally {
            leave(h, stranger);
            leave(h, owner);
        }
        h.succeed();
    }

    /** Vanilla moves the rider first, whose arrival brought the cat along a second time: the rider sat on a copy outside the world. */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void testRiddenCatChangesDimensionOnce(GameTestHelper h) {
        var nether = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        BlockPos at = h.absolutePos(AT);
        // The arrival chunk has to be running, or no entity can be looked up in it.
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) nether.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z); // not in time on a busy computer
        nether.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
        h.runAfterDelay(5, () -> rideThroughThePortal(h, nether, at));
    }

    private static void rideThroughThePortal(GameTestHelper h, net.minecraft.server.level.ServerLevel nether, BlockPos at) {
        if (!nether.isPositionEntityTicking(at)) {
            h.runAfterDelay(5, () -> rideThroughThePortal(h, nether, at));
            return;
        }
        var owner = joinFakeOwner(h, new BlockPos(2, 2, 2));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            h.assertTrue(owner.startRiding(c, true), "mounted");
            var there = com.kittytalents.util.CatTeleport.moveTo(c, nether, net.minecraft.world.phys.Vec3.atBottomCenterOf(at));
            h.assertTrue(owner.level() == nether, "the rider arrived");
            h.assertTrue(there != null && nether.getEntity(there.getUUID()) == there, "the cat that arrived is not in the world");
            h.assertTrue(owner.getVehicle() == there, "still mounted on it");
            owner.stopRiding();
            there.discard();
        } finally {
            nether.setChunkForced(at.getX() >> 4, at.getZ() >> 4, false);
            ((net.minecraft.server.level.ServerLevel) owner.level()).removePlayerImmediately(owner, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.succeed();
    }

    /** Six servings, for the player or by hand for a cat, then the empty bucket. Bowls and packs would use it up in one meal. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testChickenBucketHoldsSixServings(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            ItemStack bucket = new ItemStack(ModItems.DEEP_FRIED_CHICKEN_BUCKET.get());
            h.assertTrue(bucket.getMaxStackSize() == 1 && !com.kittytalents.util.CatFoodHelper.isEdibleByCat(bucket, c), "one per slot, and not for bowls or packs");
            for (int i = 1; i <= 6; i++) {
                owner.getFoodData().setFoodLevel(2);
                bucket = bucket.getItem().finishUsingItem(bucket, h.getLevel(), owner);
                h.assertTrue(owner.getFoodData().getFoodLevel() == 10, "serving " + i + " fed the player to " + owner.getFoodData().getFoodLevel());
                h.assertTrue(i < 6 ? bucket.is(ModItems.DEEP_FRIED_CHICKEN_BUCKET.get()) && bucket.getDamageValue() == i : bucket.is(Items.BUCKET), "after serving " + i + ": " + bucket);
            }
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEEP_FRIED_CHICKEN_BUCKET.get()));
            for (int i = 1; i <= 6; i++) {
                c.setHealth(1.0F);
                owner.interactOn(c, InteractionHand.MAIN_HAND);
                h.assertTrue(c.getHealth() > 1.0F, "serving " + i + " healed the cat");
            }
            h.assertTrue(owner.getMainHandItem().is(Items.BUCKET), "the bucket is left, not " + owner.getMainHandItem());
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    /** With TaCZ only: a Twined player's own gun sleeps with them, the cat's gun doesn't. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testOnlyTheCatShootsWhileTwined(GameTestHelper h) {
        if (!TacZCompat.isLoaded()) { h.succeed(); return; }
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setNoAi(true);
            ItemStack gun = TacZCompat.makeGun(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tacz", "ak47"));
            h.assertTrue(WardenArenaTacz.mayShoot(owner, gun), "awake, the player can shoot");
            TwineManager.start(owner, c);
            h.assertTrue(!WardenArenaTacz.mayShoot(owner, gun), "asleep, they can't");
            h.assertTrue(WardenArenaTacz.mayShoot(c, gun), "the cat can");
            TwineManager.endForPlayer(owner, null);
            h.assertTrue(WardenArenaTacz.mayShoot(owner, gun), "and awake again they can");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- 6.1.4: care, loot, seats, starter kit

    /** Healing by petting: 5% of its health, at least a heart, once a second, and never a downed cat. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testPettingHealsOnceASecond(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        TalentedCat c = cat(h, owner, AT, true);
        c.setNoAi(true);
        c.setHunger(100);
        owner.setShiftKeyDown(true);
        c.setHealth(5.0F);
        for (int i = 0; i < 5; i++) com.kittytalents.entity.interact.CatInteractions.handle(c, owner, net.minecraft.world.InteractionHand.MAIN_HAND);
        float once = c.getHealth();
        h.assertTrue(once >= 7.0F && once < 9.0F, "five strokes heal once: " + once);
        h.runAfterDelay(25, () -> {
            try {
                com.kittytalents.entity.interact.CatInteractions.handle(c, owner, net.minecraft.world.InteractionHand.MAIN_HAND);
                h.assertTrue(c.getHealth() >= once + 2.0F, "a second later it heals again: " + c.getHealth());
                c.setIncapacitated(true);
                float down = c.getHealth();
                c.care().healFromPetting();
                h.assertTrue(c.getHealth() == down, "a downed cat is not healed");
                h.succeed();
            } finally {
                leave(h, owner);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testMoodFollowsCare(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setHunger(100);
            c.setBondPoints(com.kittytalents.core.living.CatBond.pointsFor(3));
            c.care().pretend(0, 0, 0);
            c.care().tick(owner);
            h.assertTrue(c.getMood() == com.kittytalents.core.living.CatCare.Mood.HAPPY, "fed, rested and loved: " + c.getMood());
            float happy = c.bondDamageMultiplier();
            c.setBondPoints(0);
            c.setHunger(5);
            c.care().pretend(8 * 24000, 5 * 24000, 0);
            c.care().tick(owner);
            h.assertTrue(c.getMood() == com.kittytalents.core.living.CatCare.Mood.SULKY && c.care().isIgnoringOwner(), "starved and forgotten: " + c.getMood());
            h.assertTrue(c.bondDamageMultiplier() < 1.0F && happy > 1.0F, "mood changes its damage");
            c.gainBond("pet", 1);
            h.assertFalse(c.care().isIgnoringOwner(), "petting ends the sulk");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testBondFadesOnlyWithTheOwnerOnline(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        TalentedCat c = cat(h, owner, AT, true);
        try {
            int full = com.kittytalents.core.living.CatBond.pointsFor(5);
            c.setBondPoints(full);
            c.care().pretend(13 * 24000 - 20, 0, 0);
            c.care().tick(owner);
            h.assertTrue(c.getBondPoints() == full, "13 days are fine");
            c.care().pretend(15 * 24000 - 20, 0, 0);
            c.care().tick(owner);
            boolean online = c.ownerOnline();
            h.assertTrue(online == c.getBondPoints() < full, "online " + online + ", bond " + c.getBondPoints() + " of " + full);
            h.assertTrue(full - c.getBondPoints() <= 2, "slowly: " + (full - c.getBondPoints()));
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testWelcomeHome(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(4, 2, 2));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setNoAi(true);
            long now = h.getLevel().getGameTime();
            c.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            c.care().pretend(0, 0, Math.max(1L, now - 100L));
            c.care().tick(owner);
            h.assertTrue(c.getDeltaMovement().y < 0.1D, "not after five seconds");
            c.care().pretend(0, 0, now - 15L * 24000L);
            c.care().tick(owner);
            if (now > 15L * 24000L) h.assertTrue(c.getDeltaMovement().y > 0.3D, "it jumps up");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    private static net.minecraft.world.entity.item.ItemEntity drop(GameTestHelper h, net.minecraft.world.entity.LivingEntity from, ItemStack stack) {
        var item = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), from.getX(), from.getY(), from.getZ(), stack);
        item.setNoPickUpDelay();
        return item;
    }

    /** One stack per grab, a mastered cat the whole mob, and what the owner carries already goes to the owner. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testRetrieverTakesLoot(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setNoAi(true);
            c.setTalentLevel(com.kittytalents.talent.Talents.PAW_RETRIEVER, 1);
            c.setTalentLevel(com.kittytalents.talent.Talents.KITTY_PACK, 5);
            c.getCatPack().clearContent();
            owner.getInventory().clearContent();
            owner.getInventory().setItem(3, new ItemStack(Items.BONE, 10));
            for (boolean mastered : new boolean[]{false, true}) {
                var zombie = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4, 2, 4));
                zombie.setNoAi(true);
                var drops = new java.util.ArrayList<>(java.util.List.of(drop(h, zombie, new ItemStack(Items.ROTTEN_FLESH, 2)), drop(h, zombie, new ItemStack(Items.IRON_INGOT)), drop(h, zombie, new ItemStack(Items.BONE, 3))));
                com.kittytalents.core.LootPaws.mark(zombie, owner, drops);
                drops.forEach(h.getLevel()::addFreshEntity);
                zombie.discard();
                int got = com.kittytalents.core.LootPaws.grab(c, 8.0D, mastered);
                h.assertTrue(got == (mastered ? 3 : 1), (mastered ? "mastered" : "rank 1") + " took " + got);
                for (int i = 0; i < 3; i++) com.kittytalents.core.LootPaws.grab(c, 8.0D, mastered);
                h.assertTrue(drops.stream().noneMatch(net.minecraft.world.entity.Entity::isAlive), "nothing is left lying around");
            }
            h.assertTrue(owner.getInventory().getItem(3).getCount() == 16, "bones go to the owner's stack: " + owner.getInventory().getItem(3).getCount());
            h.assertTrue(c.getCatPack().countItem(Items.ROTTEN_FLESH) == 4 && c.getCatPack().countItem(Items.BONE) == 0, "the rest goes into the pack");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testSecondSeat(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        var friend = joinFakeOwner(h, new BlockPos(1, 2, 3));
        try {
            TalentedCat c = cat(h, owner, AT, true);
            c.setTalentLevel(com.kittytalents.talent.Talents.CAT_MOUNT, 4);
            h.assertTrue(owner.startRiding(c) && !friend.startRiding(c), "one seat at rank 4");
            c.setTalentLevel(com.kittytalents.talent.Talents.CAT_MOUNT, 5);
            h.assertTrue(friend.startRiding(c) && c.getPassengers().size() == 2, "two at rank 5");
            h.assertTrue(c.getControllingPassenger() == owner, "the owner steers");
            owner.stopRiding();
            h.assertTrue(c.getControllingPassenger() == null, "a guest doesn't");
            friend.stopRiding();
        } finally {
            leave(h, owner);
            leave(h, friend);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testStarterKitOnce(GameTestHelper h) {
        var owner = joinFakeOwner(h, new BlockPos(1, 2, 1));
        try {
            owner.getInventory().clearContent();
            boolean first = com.kittytalents.core.StarterKit.give(owner);
            h.assertFalse(com.kittytalents.core.StarterKit.give(owner), "only once");
            if (first) h.assertTrue(owner.getInventory().countItem(com.kittytalents.registry.ModItems.CAT_FIELD_GUIDE.get()) == 1, "the guide is in it");
        } finally {
            leave(h, owner);
        }
        h.succeed();
    }
}
