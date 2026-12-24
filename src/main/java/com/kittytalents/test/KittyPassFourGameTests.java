package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.ai.CatTargeting;
import com.kittytalents.ai.goal.CatPerchGoal;
import com.kittytalents.block.CatTreeBlock;
import com.kittytalents.block.KittyHabitatBlockEntity;
import com.kittytalents.combat.CatRole;
import com.kittytalents.core.base.BaseAreas;
import com.kittytalents.core.base.BaseDefense;
import com.kittytalents.core.base.BasePatrol;
import com.kittytalents.core.base.BaseTerrainSafety;
import com.kittytalents.core.living.CatBond;
import com.kittytalents.core.living.CatTrait;
import com.kittytalents.core.living.HabitatModifiers;
import com.kittytalents.entity.CatBreedingManager;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.WhistleCommand;
import com.kittytalents.network.PacketWhistleCommand;
import com.kittytalents.registry.ModBlocks;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.util.CatFoodHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import com.kittytalents.loader.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.kittytalents.test.KittyTalentGameTests.joinFakeOwner;
import static com.kittytalents.test.KittyTalentGameTests.leave;

/** 5.0 pass 4: new features. */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyPassFourGameTests {

    /** Chicken and Rice is the top meal (+50 hunger); Deep Fried Chicken drops to +27. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testChickenAndRiceIsTheTopMeal(GameTestHelper h) {
        int rice = CatFoodHelper.getFoodValues(new ItemStack(ModItems.CHICKEN_AND_RICE.get()), null).hunger;
        int chicken = CatFoodHelper.getFoodValues(new ItemStack(ModItems.DEEP_FRIED_CHICKEN.get()), null).hunger;
        h.assertTrue(rice == 50 && chicken == 27, "chicken and rice " + rice + ", chicken " + chicken);
        h.assertTrue(CatFoodHelper.isEdibleByCat(new ItemStack(ModItems.CHICKEN_AND_RICE.get()), null), "cats eat it");
        h.succeed();
    }

    private static KittyHabitatBlockEntity habitat(GameTestHelper h, BlockPos rel, CatTrait trait) {
        h.setBlock(rel, ModBlocks.KITTY_HABITAT.get().defaultBlockState());
        BlockPos abs = h.absolutePos(rel);
        KittyHabitatBlockEntity be = (KittyHabitatBlockEntity) h.getLevel().getBlockEntity(abs);
        HabitatModifiers.loaded(h.getLevel(), abs);
        if (trait != null) {
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), rel.above());
            c.setTrait(trait);
            be.setWorker(c); // houses it
        }
        return be;
    }

    /** Shy works faster alone; a neighbour takes that away; a Brave neighbour adds the foreman bonus. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void testHabitatTraitsAndNeighbours(GameTestHelper h) {
        KittyHabitatBlockEntity shy = habitat(h, new BlockPos(5, 2, 5), CatTrait.SHY);
        BlockPos shyPos = h.absolutePos(new BlockPos(5, 2, 5));
        h.assertTrue(shy.workerTrait() == CatTrait.SHY, "housed trait read from the stored cat");
        float alone = HabitatModifiers.compute(h.getLevel(), shyPos, shy).speed();
        h.assertTrue(Math.abs(alone - 1.2F) < 0.001F, "Shy alone should be 1.2x, was " + alone);
        habitat(h, new BlockPos(8, 2, 5), CatTrait.BRAVE); // 3 blocks away: a neighbour and a foreman
        float withBrave = HabitatModifiers.compute(h.getLevel(), shyPos, shy).speed();
        h.assertTrue(Math.abs(withBrave - 1.05F) < 0.001F, "Shy with a Brave neighbour should be 1.05x, was " + withBrave);
        KittyHabitatBlockEntity lazy = habitat(h, new BlockPos(15, 2, 15), CatTrait.LAZY);
        var mods = HabitatModifiers.compute(h.getLevel(), h.absolutePos(new BlockPos(15, 2, 15)), lazy);
        h.assertTrue(mods.hunger() == 0 && Math.abs(mods.speed() - 0.9F) < 0.001F, "Lazy: no hunger, 0.9x speed");
        h.succeed();
    }

    /** Captain: needs bond 10; promoting a second cat makes the first step down. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testCaptainNeedsBondAndIsOnePerOwner(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            TalentedCat a = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
            TalentedCat b = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 1));
            a.tame(fp);
            b.tame(fp);
            h.assertFalse(a.promoteToCaptain(), "bond 0 can't be Captain");
            a.setBondPoints(CatBond.pointsFor(TalentedCat.CAPTAIN_BOND));
            b.setBondPoints(CatBond.pointsFor(TalentedCat.CAPTAIN_BOND));
            h.assertTrue(a.promoteToCaptain() && a.isCaptain(), "bond 10 promotes");
            h.assertTrue(b.promoteToCaptain() && b.isCaptain(), "second cat promoted");
            h.assertFalse(a.isCaptain(), "the first Captain steps down");
            b.demoteCaptain();
            h.succeed();
        } finally {
            leave(h, fp);
        }
    }

    /**
     * 5.2 (user rule): one Captain of your own at a time, but Captains you are only trusted on don't count, however
     * many owners trust you. Promoting your next cat replaces only your own Captain, and you can't promote someone
     * else's cat (Captain stays owner-only).
     */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTrustedCaptainsDontCountTowardYourOwn(GameTestHelper h) {
        var you = joinFakeOwner(h, new BlockPos(3, 2, 3));
        var friend = joinFakeOwner(h, new BlockPos(4, 2, 3));
        var third = joinFakeOwner(h, new BlockPos(3, 2, 4));
        try {
            TalentedCat yours = captainReady(h, you, new BlockPos(1, 2, 1));
            TalentedCat friends = captainReady(h, friend, new BlockPos(2, 2, 1));
            TalentedCat thirds = captainReady(h, third, new BlockPos(1, 2, 2));
            friends.setTrustRole(you.getUUID(), com.kittytalents.core.perm.TrustRole.FULL);
            thirds.setTrustRole(you.getUUID(), com.kittytalents.core.perm.TrustRole.FULL);
            h.assertTrue(yours.promoteToCaptain() && friends.promoteToCaptain() && thirds.promoteToCaptain(), "all three promoted");
            h.assertTrue(yours.isCaptain() && friends.isCaptain() && thirds.isCaptain(),
                    "your Captain plus the two you are trusted on");

            TalentedCat yoursNext = captainReady(h, you, new BlockPos(2, 2, 2));
            h.assertTrue(yoursNext.promoteToCaptain(), "your next cat promoted");
            h.assertFalse(yours.isCaptain(), "your old Captain steps down");
            h.assertTrue(friends.isCaptain() && thirds.isCaptain(), "the trusted Captains stay Captains");

            TalentedCat friendsOther = captainReady(h, friend, new BlockPos(3, 2, 1));
            friendsOther.setTrustRole(you.getUUID(), com.kittytalents.core.perm.TrustRole.FULL);
            h.assertFalse(com.kittytalents.network.PacketCaptain.apply(you, friendsOther.getId(), true),
                    "a trusted player can't promote the owner's cat");
            h.assertTrue(friends.isCaptain() && !friendsOther.isCaptain(), "the friend's Captain is unchanged");

            yoursNext.demoteCaptain();
            friends.demoteCaptain();
            thirds.demoteCaptain();
            h.succeed();
        } finally {
            leave(h, you);
            leave(h, friend);
            leave(h, third);
        }
    }

    private static TalentedCat captainReady(GameTestHelper h, net.minecraft.world.entity.player.Player owner, BlockPos at) {
        TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), at);
        cat.tame(owner);
        cat.setBondPoints(CatBond.pointsFor(TalentedCat.CAPTAIN_BOND));
        return cat;
    }

    /** Base areas: add two touching areas and merge them; a guard post puts the cat in Guard mode anchored there. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testBaseAreasAndGuardPost(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(3, 2, 3));
        try {
            BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
            String dim = h.getLevel().dimension().location().toString();
            BlockPos o = h.absolutePos(BlockPos.ZERO);
            BaseAreas.Area a = bases.add(fp.getUUID(), dim, o, o.offset(4, 0, 4));
            BaseAreas.Area b = bases.add(fp.getUUID(), dim, o.offset(5, 0, 0), o.offset(8, 0, 4));
            h.assertTrue(a != null && b != null, "areas added");
            h.assertTrue(bases.merge(fp.getUUID(), a.id()) == 1, "touching areas merge");
            var merged = bases.of(fp.getUUID()).stream().filter(x -> x.id() == a.id()).findFirst().orElseThrow();
            h.assertTrue(merged.sizeX() == 9 && merged.sizeZ() == 5, "merged size " + merged.sizeX() + "x" + merged.sizeZ());
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
            c.tame(fp);
            BlockPos post = h.absolutePos(new BlockPos(4, 1, 4));
            c.setGuardPost(post);
            h.assertTrue(c.getCatMode() == CatMode.GUARD && post.equals(c.getModeAnchor()), "guard post anchors a Guard cat");
            bases.delete(fp.getUUID(), a.id());
            h.succeed();
        } finally {
            leave(h, fp);
        }
    }

    /** A Guard cat without a post in a base area patrols: its anchor moves to a border waypoint. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void testGuardCatPatrolsItsBase(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(15, 2, 15));
        try {
            BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
            String dim = h.getLevel().dimension().location().toString();
            BaseAreas.Area area = bases.add(fp.getUUID(), dim, h.absolutePos(new BlockPos(2, 1, 2)), h.absolutePos(new BlockPos(20, 3, 20)));
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(10, 2, 10));
            c.tame(fp);
            c.setOrderedToSit(false);
            c.setCatMode(CatMode.GUARD);
            BasePatrol.tick(c);
            BlockPos anchor = c.getModeAnchor();
            boolean onBorder = anchor != null && (anchor.getX() == area.min().getX() + 1 || anchor.getX() == area.max().getX() - 1
                    || anchor.getZ() == area.min().getZ() + 1 || anchor.getZ() == area.max().getZ() - 1);
            h.assertTrue(onBorder, "patrol anchor should be on the border, was " + anchor);
            bases.delete(fp.getUUID(), area.id());
            h.succeed();
        } finally {
            leave(h, fp);
        }
    }

    /** Promotion needs the max level, follows the role, and a changed role is no longer promoted. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testRolePromotionNeedsMaxLevel(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        c.setCatRole(CatRole.DPS);
        h.assertFalse(c.promoteRole(), "a low-level cat can't be promoted");
        c.setCatLevel(com.kittytalents.config.KittyTalentsConfig.COMMON.maxCatLevel.get());
        h.assertTrue(c.promoteRole() && c.isPromoted(), "a max-level cat is promoted");
        c.setCatRole(CatRole.TANK);
        h.assertFalse(c.isPromoted(), "the promotion belongs to the DPS role");
        c.setCatRole(CatRole.DPS);
        h.assertTrue(c.isPromoted(), "back in DPS it is promoted again");
        h.succeed();
    }

    /** A Nekomata grows wisps over time; other cats don't. */
    @GameTest(template = "empty", timeoutTicks = 260)
    public static void testNekomataGrowsWisps(GameTestHelper h) {
        TalentedCat neko = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        neko.setMutation(CatBreedingManager.MutationType.NEKOMATA);
        TalentedCat plain = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 2));
        h.succeedWhen(() -> {
            h.assertTrue(neko.getWisps() >= 1, "the Nekomata should have a wisp");
            h.assertTrue(plain.getWisps() == 0, "a plain cat has none");
        });
    }

    /** Whistle GUARD_BASE requires a Base Pin area, assigns all responding cats to it, and pairs them in teams of 2. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testWhistleGuardBaseAssignsBaseAndPairs(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(16, 2, 16));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        BaseAreas.Area area = null;
        try {
            TalentedCat c1 = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(8, 2, 8));
            TalentedCat c2 = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(10, 2, 8));
            TalentedCat c3 = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(12, 2, 8));
            TalentedCat c4 = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(26, 2, 26));
            for (TalentedCat c : List.of(c1, c2, c3, c4)) c.tame(fp);
            c4.setOrderedToSit(true);

            h.assertTrue(PacketWhistleCommand.apply(fp, WhistleCommand.GUARD_BASE.ordinal()) == 0,
                    "GUARD_BASE should respond 0 when no base exists");

            area = bases.add(fp.getUUID(), dim, h.absolutePos(new BlockPos(4, 1, 4)), h.absolutePos(new BlockPos(22, 4, 22)));
            int count = PacketWhistleCommand.apply(fp, WhistleCommand.GUARD_BASE.ordinal());
            h.assertTrue(count == 4, "GUARD_BASE should assign all 4 cats, got " + count);
            for (TalentedCat c : List.of(c1, c2, c3, c4)) {
                h.assertTrue(c.getCatMode() == CatMode.GUARD, "cat should be in GUARD mode");
                h.assertFalse(c.isOrderedToSit(), "cat should stand up");
                h.assertTrue(c.getGuardedBaseId() == area.id(), "cat should track guardedBaseId");
            }
            h.assertTrue(BasePatrol.TEAM_SIZE == 2, "patrol team size should be 2");
            h.assertTrue(BasePatrol.patrollers(h.getLevel(), c1, area).size() == 4, "all 4 cats form 2 pairs");
            h.succeed();
        } finally {
            if (area != null) bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        }
    }

    /** Captains take Cat Tree priority over normal cats protecting a base. */
    @GameTest(template = "arena", timeoutTicks = 300)
    public static void testCaptainTakesCatTreePriorityOverNormalCat(GameTestHelper h) {
        CatPerchGoal.setSearchChanceForTests(1);
        var fp = joinFakeOwner(h, new BlockPos(16, 2, 16));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        BaseAreas.Area area = bases.add(fp.getUUID(), dim,
                h.absolutePos(new BlockPos(2, 1, 2)), h.absolutePos(new BlockPos(26, 6, 26)));
        BlockPos lower = new BlockPos(14, 2, 14);
        var tree = ModBlocks.CAT_TREE.get().defaultBlockState();
        h.setBlock(lower, tree);
        h.setBlock(lower.above(), tree.setValue(CatTreeBlock.HALF, DoubleBlockHalf.UPPER));
        Vec3 perch = CatTreeBlock.perchOf(tree, h.absolutePos(lower));

        TalentedCat normal = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(12, 2, 14));
        normal.tame(fp);
        BasePatrol.assignGuardBase(h.getLevel(), normal, area);

        TalentedCat captain = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(18, 2, 14));
        captain.tame(fp);
        captain.setBondPoints(CatBond.pointsFor(TalentedCat.CAPTAIN_BOND));
        captain.promoteToCaptain();
        BasePatrol.assignGuardBase(h.getLevel(), captain, area);
        BasePatrol.tick(captain);

        h.succeedWhen(() -> {
            h.assertTrue(captain.perchedOnCatTree, "Captain should perch on the Cat Tree");
            h.assertTrue(captain.distanceToSqr(perch) < 0.6D, "Captain should sit on the perch");
            h.assertFalse(normal.perchedOnCatTree, "Normal cat must yield the Cat Tree to the Captain");
            CatPerchGoal.setSearchChanceForTests(240);
            bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        });
    }

    /** Base patrol waypoints include Cat Trees inside and within extended vision beyond the base border. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testPatrolIncludesNearbyCatTreesInVision(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(16, 2, 16));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        BaseAreas.Area area = bases.add(fp.getUUID(), dim,
                h.absolutePos(new BlockPos(4, 1, 4)), h.absolutePos(new BlockPos(16, 4, 16)));
        try {
            BlockPos treeLower = new BlockPos(22, 2, 10); // 6 blocks beyond the east border
            var tree = ModBlocks.CAT_TREE.get().defaultBlockState();
            h.setBlock(treeLower, tree);
            h.setBlock(treeLower.above(), tree.setValue(CatTreeBlock.HALF, DoubleBlockHalf.UPPER));

            TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(15, 2, 10));
            cat.tame(fp);
            BasePatrol.assignGuardBase(h.getLevel(), cat, area);

            BlockPos absUpper = h.absolutePos(treeLower.above());
            List<BlockPos> trees = BasePatrol.findNearbyCatTrees(h.getLevel(), area, cat);
            h.assertTrue(trees.contains(absUpper), "Nearby Cat Tree in extended vision should be discovered");

            List<BlockPos> wps = BasePatrol.patrolWaypoints(h.getLevel(), area, cat);
            BlockPos absLower = h.absolutePos(treeLower);
            boolean hasTreeSpot = wps.stream().anyMatch(p -> p.distSqr(absLower) <= 4);
            h.assertTrue(hasTreeSpot, "Patrol waypoints should include a dry spot beside the nearby Cat Tree");
            h.succeed();
        } finally {
            bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        }
    }

    /** Base guards receive an approximate dry-land position for valid enemies inside the base. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testBaseDefenseApproximateEnemyPositionInBase(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(6, 2, 6));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        BaseAreas.Area area = bases.add(fp.getUUID(), dim,
                h.absolutePos(new BlockPos(2, 1, 2)), h.absolutePos(new BlockPos(28, 4, 28)));
        try {
            TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(6, 2, 6));
            cat.tame(fp);
            BasePatrol.assignGuardBase(h.getLevel(), cat, area);

            Mob zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(24, 2, 24));
            zombie.setNoAi(true);

            BasePatrol.tick(cat);
            BlockPos approx = cat.getBaseInvestigatePos();
            h.assertTrue(approx != null, "Cat should get approximate intruder position");
            h.assertTrue(area.containsStrict(dim, approx), "Approximate position must be inside the base");
            h.assertTrue(BaseTerrainSafety.isDryStandable(h.getLevel(), approx), "Approximate position must be dry standable");
            h.assertTrue(approx.distSqr(zombie.blockPosition()) <= 25.0D,
                    "Approximate position should be near the intruder, distSqr=" + approx.distSqr(zombie.blockPosition()));
            h.succeed();
        } finally {
            bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        }
    }

    /** Base defense ignores out-of-bounds mobs and mobs trapped in unfilled holes/creeper craters. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testBaseDefenseIgnoresOutOfBoundsAndHoleMobs(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(6, 4, 6));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        // Raised dry deck y=1..3 (walking surface y=4) so carving a 2-block pit down to y=1 stays above arena void.
        for (int x = 2; x <= 28; x++) {
            for (int z = 2; z <= 28; z++) {
                for (int y = 1; y <= 3; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
                }
            }
        }
        // Carve a 2x2 pit (walls at y=2..3, solid floor at y=1).
        for (int x = 16; x <= 17; x++) {
            for (int z = 16; z <= 17; z++) {
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR.defaultBlockState());
                h.setBlock(new BlockPos(x, 3, z), Blocks.AIR.defaultBlockState());
            }
        }
        BaseAreas.Area area = bases.add(fp.getUUID(), dim,
                h.absolutePos(new BlockPos(4, 3, 4)), h.absolutePos(new BlockPos(22, 6, 22)));
        try {
            TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(8, 4, 8));
            cat.tame(fp);
            BasePatrol.assignGuardBase(h.getLevel(), cat, area);

            Mob holeZombie = h.spawn(EntityType.ZOMBIE, new BlockPos(16, 2, 16));
            holeZombie.setNoAi(true);
            Mob outZombie = h.spawn(EntityType.ZOMBIE, new BlockPos(26, 4, 26));
            outZombie.setNoAi(true);

            h.assertFalse(BaseDefense.isValidBaseTarget(cat, area, holeZombie), "Hole-trapped zombie must be rejected");
            h.assertTrue(CatTargeting.score(cat, holeZombie, List.of()) == 0.0F, "Hole-trapped zombie must score 0");
            h.assertFalse(BaseDefense.isValidBaseTarget(cat, area, outZombie), "Out-of-bounds zombie must be rejected");
            h.assertTrue(CatTargeting.score(cat, outZombie, List.of()) == 0.0F, "Out-of-bounds zombie must score 0");

            BasePatrol.tick(cat);
            h.assertTrue(cat.getBaseInvestigatePos() == null, "Ignored mobs must not trigger baseInvestigatePos");
            h.succeed();
        } finally {
            bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        }
    }

    /** Base guards do not target enemies or set patrol waypoints across a river, unless a dry bridge connects them. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testBaseDefenseAndPatrolDoNotCrossRiver(GameTestHelper h) {
        var fp = joinFakeOwner(h, new BlockPos(6, 4, 14));
        BaseAreas bases = BaseAreas.get(h.getLevel().getServer());
        String dim = h.getLevel().dimension().location().toString();
        for (int x = 2; x <= 28; x++) {
            for (int z = 2; z <= 28; z++) {
                for (int y = 1; y <= 3; y++) {
                    h.setBlock(new BlockPos(x, y, z), (x >= 14 && x <= 17 && y >= 2)
                            ? Blocks.WATER.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        BaseAreas.Area area = bases.add(fp.getUUID(), dim,
                h.absolutePos(new BlockPos(4, 3, 4)), h.absolutePos(new BlockPos(26, 6, 26)));
        try {
            TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(8, 4, 14));
            cat.tame(fp);
            BasePatrol.assignGuardBase(h.getLevel(), cat, area);

            Mob farZombie = h.spawn(EntityType.ZOMBIE, new BlockPos(22, 4, 14));
            farZombie.setNoAi(true);

            h.assertFalse(BaseTerrainSafety.isDryReachable(cat, farZombie.blockPosition()),
                    "Zombie across river must not be dry-reachable");
            h.assertFalse(BaseDefense.isValidBaseTarget(cat, area, farZombie),
                    "Zombie across river must not be a valid base target");
            h.assertTrue(CatTargeting.score(cat, farZombie, List.of()) == 0.0F,
                    "Zombie across river must score 0");

            BasePatrol.tick(cat);
            BlockPos anchor = cat.getModeAnchor();
            int riverWestX = h.absolutePos(new BlockPos(14, 4, 14)).getX();
            h.assertTrue(anchor != null && anchor.getX() < riverWestX,
                    "Patrol waypoint must stay on the cat's dry west bank, got " + anchor);

            // Build a 2-wide dry bridge across the river; far bank should now become dry-reachable.
            for (int x = 14; x <= 17; x++) {
                h.setBlock(new BlockPos(x, 3, 14), Blocks.OAK_PLANKS.defaultBlockState());
                h.setBlock(new BlockPos(x, 3, 15), Blocks.OAK_PLANKS.defaultBlockState());
            }
            h.assertTrue(BaseTerrainSafety.isDryReachable(cat, farZombie.blockPosition()),
                    "Dry bridge across river should make far bank dry-reachable");
            h.succeed();
        } finally {
            bases.delete(fp.getUUID(), area.id());
            leave(h, fp);
        }
    }
}
