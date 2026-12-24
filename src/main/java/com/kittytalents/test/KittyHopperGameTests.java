package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.block.CatFoodBowlBlockEntity;
import com.kittytalents.block.CatRiceMillBlockEntity;
import com.kittytalents.block.KittenIncubatorBlockEntity;
import com.kittytalents.block.KittyFeedingStationBlockEntity;
import com.kittytalents.block.KittyHabitatBlockEntity;
import com.kittytalents.block.KittyWorkStationBlockEntity;
import com.kittytalents.block.TreatOvenBlockEntity;
import com.kittytalents.registry.ModBlocks;
import com.kittytalents.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import com.kittytalents.loader.neoforge.gametest.PrefixGameTestTemplate;

/** Real hoppers against every block with an inventory: above, beside and below. */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyHopperGameTests {
    private static final BlockPos AT = new BlockPos(3, 3, 3);

    private static BlockEntity place(GameTestHelper h, Block block) {
        h.setBlock(AT, block.defaultBlockState());
        return h.getLevel().getBlockEntity(h.absolutePos(AT));
    }

    private static HopperBlockEntity hopper(GameTestHelper h, BlockPos rel, Direction facing, ItemStack... items) {
        h.setBlock(rel, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        var hopper = (HopperBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(rel));
        for (int i = 0; i < items.length; i++) hopper.setItem(i, items[i]);
        return hopper;
    }

    private static HopperBlockEntity above(GameTestHelper h, ItemStack... items) { return hopper(h, AT.above(), Direction.DOWN, items); }
    private static HopperBlockEntity beside(GameTestHelper h, ItemStack... items) { return hopper(h, AT.west(), Direction.EAST, items); }
    private static HopperBlockEntity below(GameTestHelper h) { return hopper(h, AT.below(), Direction.NORTH); }

    private static int count(Container c, Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    private static void slot(GameTestHelper h, ItemStack got, Item item, int count, String what) {
        h.assertTrue(got.is(item) && got.getCount() == count, what + ": expected " + count + " " + item + ", got " + got);
    }

    /** Supplies go in from the side, products come out at the bottom, and the supplies stay. */
    @GameTest(template = "arena", timeoutTicks = 120)
    public static void testHoppersAtTheWorkStation(GameTestHelper h) {
        var inv = ((KittyWorkStationBlockEntity) place(h, ModBlocks.KITTY_WORK_STATION.get())).getInventory();
        inv.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 3));
        beside(h, new ItemStack(Items.COD, 2));
        above(h, new ItemStack(Items.OAK_SAPLING, 2));
        var out = below(h);
        h.runAfterDelay(80, () -> {
            int cod = 0, saplings = 0;
            for (int i = KittyWorkStationBlockEntity.SUPPLY_START; i < KittyWorkStationBlockEntity.SUPPLY_END; i++) {
                if (inv.getStackInSlot(i).is(Items.COD)) cod += inv.getStackInSlot(i).getCount();
                if (inv.getStackInSlot(i).is(Items.OAK_SAPLING)) saplings += inv.getStackInSlot(i).getCount();
            }
            h.assertTrue(cod == 2, "2 cod from the side hopper in the supply slots, found " + cod);
            h.assertTrue(saplings == 2, "2 saplings from the hopper above in the supply slots, found " + saplings);
            h.assertTrue(count(out, Items.IRON_INGOT) == 3, "3 ingots in the hopper below, found " + count(out, Items.IRON_INGOT));
            h.assertTrue(count(out, Items.COD) + count(out, Items.OAK_SAPLING) == 0, "supplies must not leave at the bottom");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void testHoppersAtTheHabitat(GameTestHelper h) {
        var inv = ((KittyHabitatBlockEntity) place(h, ModBlocks.KITTY_HABITAT.get())).getInventory();
        inv.setStackInSlot(4, new ItemStack(Items.IRON_INGOT, 3));
        above(h, new ItemStack(Items.COOKED_COD, 2));
        beside(h, new ItemStack(ModItems.RESOURCE_CATALYST.get(), 1), new ItemStack(Items.DIRT, 1));
        var out = below(h);
        h.runAfterDelay(80, () -> {
            slot(h, inv.getStackInSlot(KittyHabitatBlockEntity.SLOT_FOOD_IN), Items.COOKED_COD, 2, "food from above");
            slot(h, inv.getStackInSlot(KittyHabitatBlockEntity.SLOT_CATALYST_IN), ModItems.RESOURCE_CATALYST.get(), 1, "catalyst from the side");
            h.assertTrue(count(out, Items.IRON_INGOT) == 3 && count(out, Items.COOKED_COD) == 0,
                    "only the products leave at the bottom: " + count(out, Items.IRON_INGOT) + " ingots, " + count(out, Items.COOKED_COD) + " cod");
            h.succeed();
        });
    }

    /** Fuel from a side hopper must reach the fuel slot, like at a furnace, instead of filling the ingredient slots. */
    @GameTest(template = "arena", timeoutTicks = 120)
    public static void testHoppersAtTheTreatOven(GameTestHelper h) {
        var inv = ((TreatOvenBlockEntity) place(h, ModBlocks.TREAT_OVEN.get())).getInventory();
        inv.setStackInSlot(TreatOvenBlockEntity.SLOT_OUTPUT, new ItemStack(Items.COOKIE, 3));
        above(h, new ItemStack(Items.DIRT, 2));
        beside(h, new ItemStack(Items.COAL, 3));
        var out = below(h);
        h.runAfterDelay(80, () -> {
            slot(h, inv.getStackInSlot(TreatOvenBlockEntity.SLOT_ING_0), Items.DIRT, 2, "ingredient from above");
            slot(h, inv.getStackInSlot(TreatOvenBlockEntity.SLOT_FUEL), Items.COAL, 3, "coal from the side");
            h.assertTrue(count(out, Items.COOKIE) == 3 && count(out, Items.DIRT) + count(out, Items.COAL) == 0, "only the result leaves at the bottom");
            h.succeed();
        });
    }

    /** The mill only takes what it can mill, in its input slot, and a hopper below takes the result, not the grain. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void testHoppersAtTheRiceMill(GameTestHelper h) {
        var mill = (CatRiceMillBlockEntity) place(h, ModBlocks.CAT_RICE_MILL.get());
        var inv = mill.getInventory();
        inv.setStackInSlot(0, new ItemStack(Items.WHEAT, 60));
        mill.setWaterLevel(4);
        var in = above(h, new ItemStack(Items.WHEAT, 8), new ItemStack(Items.DIRT, 1));
        var out = below(h);
        h.runAfterDelay(110, () -> {
            h.assertTrue(count(out, Items.WHEAT) == 0, "wheat must stay in the mill, but " + count(out, Items.WHEAT) + " left at the bottom");
            h.assertTrue(count(out, ModItems.RICE_GRAIN.get()) == 2, "the milled rice should be in the hopper, found " + count(out, ModItems.RICE_GRAIN.get()));
            h.assertTrue(!inv.getStackInSlot(1).is(Items.WHEAT) && count(in, Items.DIRT) == 1, "only the result belongs in the output slot, and dirt stays out");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void testHoppersAtTheIncubator(GameTestHelper h) {
        var inv = ((KittenIncubatorBlockEntity) place(h, ModBlocks.KITTEN_INCUBATOR.get())).getInventory();
        inv.setStackInSlot(2, new ItemStack(ModItems.TALENTED_CAT_SPAWN_EGG.get()));
        inv.setStackInSlot(0, new ItemStack(Items.COD, 5));
        inv.setStackInSlot(1, new ItemStack(ModItems.CATNIP.get(), 5));
        var out = below(h);
        h.runAfterDelay(60, () -> {
            h.assertTrue(count(out, ModItems.TALENTED_CAT_SPAWN_EGG.get()) == 1, "the egg should be in the hopper below");
            h.assertTrue(count(out, Items.COD) + count(out, ModItems.CATNIP.get()) == 0, "the ingredients must stay");
            inv.setStackInSlot(0, ItemStack.EMPTY);
            above(h, new ItemStack(Items.COD, 64));
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(!inv.getStackInSlot(2).is(Items.COD), "a hopper must not fill the output slot");
            h.assertTrue(inv.getStackInSlot(0).is(Items.COD), "cod from above should be in an input slot");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 80)
    public static void testHoppersFillBowlAndFeedingStation(GameTestHelper h) {
        var bowl = ((CatFoodBowlBlockEntity) place(h, ModBlocks.CAT_FOOD_BOWL.get())).getInventory();
        above(h, new ItemStack(Items.COD, 2), new ItemStack(Items.DIRT, 1));
        BlockPos other = new BlockPos(6, 3, 3);
        h.setBlock(other, ModBlocks.FEEDING_STATION.get().defaultBlockState());
        var station = ((KittyFeedingStationBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(other))).getInventory();
        hopper(h, other.above(), Direction.DOWN, new ItemStack(Items.COD, 2), new ItemStack(Items.DIRT, 1));
        h.runAfterDelay(50, () -> {
            slot(h, bowl.getStackInSlot(0), Items.COD, 2, "bowl");
            slot(h, station.getStackInSlot(0), Items.COD, 2, "feeding station");
            for (int i = 1; i < 4; i++) h.assertTrue(bowl.getStackInSlot(i).isEmpty() && station.getStackInSlot(i).isEmpty(), "dirt is not cat food");
            h.succeed();
        });
    }

    /** Taking the result with the empty off hand while the inventory is full: it must end up on the ground, not vanish. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void testFullInventoryDoesNotEatTheResult(GameTestHelper h) {
        var player = KittyTalentGameTests.joinFakeOwner(h, new BlockPos(5, 3, 3));
        try {
            for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(AT)), Direction.UP, h.absolutePos(AT), false);
            var level = h.getLevel();
            var mill = (CatRiceMillBlockEntity) place(h, ModBlocks.CAT_RICE_MILL.get());
            mill.getInventory().setStackInSlot(1, new ItemStack(ModItems.RICE_GRAIN.get(), 5));
            ((com.kittytalents.block.CatRiceMillBlock) ModBlocks.CAT_RICE_MILL.get()).use(level.getBlockState(h.absolutePos(AT)), level, h.absolutePos(AT), player, net.minecraft.world.InteractionHand.OFF_HAND, hit);
            h.assertTrue(mill.getInventory().getStackInSlot(1).isEmpty(), "the mill gave its rice");
            var incubator = (KittenIncubatorBlockEntity) place(h, ModBlocks.KITTEN_INCUBATOR.get());
            incubator.getInventory().setStackInSlot(2, new ItemStack(ModItems.TALENTED_CAT_SPAWN_EGG.get()));
            ((com.kittytalents.block.KittenIncubatorBlock) ModBlocks.KITTEN_INCUBATOR.get()).use(level.getBlockState(h.absolutePos(AT)), level, h.absolutePos(AT), player, net.minecraft.world.InteractionHand.OFF_HAND, hit);
            int rice = 0, eggs = 0;
            for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4.0D))) {
                if (item.getItem().is(ModItems.RICE_GRAIN.get())) rice += item.getItem().getCount();
                if (item.getItem().is(ModItems.TALENTED_CAT_SPAWN_EGG.get())) eggs += item.getItem().getCount();
            }
            h.assertTrue(rice == 5 && eggs == 1, "5 rice and 1 egg should lie on the ground, found " + rice + " and " + eggs);
            h.succeed();
        } finally {
            KittyTalentGameTests.leave(h, player);
        }
    }
}
