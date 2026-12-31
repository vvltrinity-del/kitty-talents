package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.interact.CatInteractions;
import com.kittytalents.event.NekoNightManager;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.talent.Talents;
import com.kittytalents.work.CatJob;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import com.kittytalents.loader.neoforge.gametest.PrefixGameTestTemplate;

import static com.kittytalents.test.KittyTalentGameTests.joinFakeOwner;
import static com.kittytalents.test.KittyTalentGameTests.leave;

/** Fixes from the 4.0 playtest (2026-11-10). */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyPlaytestFixGameTests {

    /**
     * A Sorter standing on the roof right above its output chest (within 3 blocks, but with a block in between) used
     * to count as "arrived" and deposit through the roof. It must walk down and stand beside the chest.
     */
    @GameTest(template = "arena", timeoutTicks = 400)
    public static void testSorterWalksToChestNotAboveIt(GameTestHelper h) {
        BlockPos chestRel = new BlockPos(10, 2, 8);
        h.setBlock(chestRel, Blocks.CHEST);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) h.setBlock(chestRel.offset(dx, 1, dz), Blocks.STONE); // a 3x3 roof over it
        }
        BlockPos chest = h.absolutePos(chestRel);
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), chestRel.above(2)); // on the roof, 1.5 blocks from the chest
        c.setTalentLevel(Talents.LOGISTICS_WHISKERS, 5);
        c.setTalentLevel(Talents.KITTY_PACK, 5);
        c.setCatLevel(15); // Sorter needs level 10
        c.setHunger(120);
        c.getCatPack().setItem(0, new ItemStack(Items.IRON_INGOT, 8));
        c.setCatJob(CatJob.SORTER);
        c.getJobData().addLinkedOutput(chest);
        c.setClockedIn(true);
        h.assertTrue(c.getCatMode() == CatMode.WORK, "clocked-in sorter should be in WORK mode");
        double roofY = c.getY();
        boolean[] depositedFromRoof = new boolean[1];
        h.onEachTick(() -> {
            if (h.getLevel().getBlockEntity(chest) instanceof ChestBlockEntity be && be.countItem(Items.IRON_INGOT) > 0
                    && c.getY() > roofY - 0.5D) depositedFromRoof[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertFalse(depositedFromRoof[0], "the sorter deposited through the roof");
            h.assertTrue(h.getLevel().getBlockEntity(chest) instanceof ChestBlockEntity be && be.countItem(Items.IRON_INGOT) == 8,
                    "the iron should end up in the chest (cat at y " + c.getY() + ", status " + c.getWorkStatus() + ")");
            h.assertTrue(c.getY() < roofY - 0.5D, "the cat should have come down to the chest");
        });
    }

    /** Mounting makes a sitting cat stand up, and a ridden cat cannot be sat down. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void testCannotRideASittingCat(GameTestHelper h) {
        TestPlayer p = joinFakeOwner(h, new BlockPos(3, 2, 2));
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        c.tame(p);
        c.setTalentLevel(Talents.CAT_MOUNT, 1);
        c.setCatMode(CatMode.DOCILE);
        c.setOrderedToSit(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        CatInteractions.handle(c, p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == c, "the owner should be riding");
        h.assertTrue(!c.isOrderedToSit() && !c.isInSittingPose() && c.getCatMode() == CatMode.FOLLOW,
                "a mounted cat must be standing (sit " + c.isOrderedToSit() + ", mode " + c.getCatMode() + ")");
        c.setOrderedToSit(true); // e.g. a whistle or the screen while riding
        h.runAfterDelay(5, () -> {
            try {
                h.assertTrue(!c.isOrderedToSit() && p.getVehicle() == c, "a ridden cat must not stay sat");
                h.succeed();
            } finally {
                p.stopRiding();
                leave(h, p);
            }
        });
    }

    /** A stick opens the screen and nothing else: neither hand's pass may mount the cat. Twine works from the saddle. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testStickNeverMountsAndTwineDismounts(GameTestHelper h) {
        TestPlayer p = joinFakeOwner(h, new BlockPos(3, 2, 2));
        try {
            TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
            c.tame(p);
            c.setTalentLevel(Talents.CAT_MOUNT, 1);
            CatMode mode = c.getCatMode();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            CatInteractions.handle(c, p, InteractionHand.OFF_HAND);
            h.assertTrue(p.getVehicle() == null && c.getCatMode() == mode, "the empty off hand must do nothing while the main hand holds a stick");
            // Riding, then Twine: the rider hops off and the session starts.
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            CatInteractions.handle(c, p, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getVehicle() == c, "riding");
            h.assertTrue(com.kittytalents.network.PacketTwineAction.apply(p, c.getId(),
                    com.kittytalents.network.PacketTwineAction.ActionType.TWINE_START, 0), "Twine should start from the saddle");
            h.assertTrue(p.getVehicle() == null && c.isTwinedWith(p), "dismounted and twined");
            com.kittytalents.entity.TwineManager.endForPlayer(p, "test");
            // In a boat: it turned the sleeping body every frame, and the Twined view with it.
            var boat = h.spawn(net.minecraft.world.entity.EntityType.BOAT, new BlockPos(3, 2, 2));
            h.assertTrue(p.startRiding(boat, true), "in the boat");
            h.assertTrue(com.kittytalents.network.PacketTwineAction.apply(p, c.getId(),
                    com.kittytalents.network.PacketTwineAction.ActionType.TWINE_START, 0), "Twine should start from a boat");
            h.assertTrue(!p.isPassenger() && c.isTwinedWith(p), "the body gets out of the boat");
            com.kittytalents.entity.TwineManager.endForPlayer(p, "test");
            boat.discard();
            h.succeed();
        } finally {
            leave(h, p);
        }
    }

    /** Neko Night's monster buffs end at sunrise, also on a monster that was unloaded then. Other effects stay. */
    @GameTest(template = "empty", timeoutTicks = 40, batch = "neko_night")
    public static void testNekoNightBuffsEndAtSunrise(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Zombie strong = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(1, 2, 1)); // has its own Strength, from before the night
        strong.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000));
        Zombie buffed;
        NekoNightManager.startNekoNight(level);
        try {
            buffed = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(3, 2, 3));
            h.assertTrue(buffed.getActiveEffects().size() == 3, "a monster that spawns in a Neko Night gets 3 buffs, had " + buffed.getActiveEffects());
        } finally {
            NekoNightManager.stopNekoNight(level);
        }
        h.assertTrue(buffed.getActiveEffects().isEmpty(), "the buffs should end at sunrise, still had " + buffed.getActiveEffects());
        h.assertTrue(strong.hasEffect(MobEffects.DAMAGE_BOOST), "a monster's own Strength is not Neko Night's to remove");

        // Unloaded at sunrise: it comes back from disk with the saved effects and tag.
        Zombie saved = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        h.assertTrue(saved != null, "could not create a zombie");
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 3));
        saved.setPos(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        saved.addTag("kittytalents_neko_night_buff");
        saved.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000));
        level.addLegacyChunkEntities(java.util.stream.Stream.of(saved));
        h.assertTrue(saved.getActiveEffects().isEmpty(), "a monster loaded after sunrise should lose the buffs, still had " + saved.getActiveEffects());
        h.succeed();
    }

    /** A cat reloads its TaCZ gun with the ammo in its pouch. Does nothing without TaCZ (run with -PwithMods). */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void testGunCatReloadsFromItsPouch(GameTestHelper h) {
        if (!com.kittytalents.compat.tacz.TacZCompat.isLoaded()) {
            h.succeed();
            return;
        }
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        c.setTame(true, true);
        c.setCatMode(CatMode.STAY);
        net.minecraft.world.item.ItemStack gun = com.kittytalents.compat.tacz.TacZCompat.makeGun(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tacz", "m107"));
        com.kittytalents.compat.tacz.TacZCompat.setAmmoCount(gun, 0);
        c.setEquippedWeapon(gun);
        c.getAmmoPouch().setItem(0, WardenArenaTacz.ammo("50bmg", 30));
        h.onEachTick(() -> {
            // Like a cat with a target: ask again whenever no reload is running.
            if (c.tickCount > 20 && com.kittytalents.compat.tacz.TacZCompat.getAmmoCount(c.getEquippedWeapon()) == 0
                    && !com.kittytalents.compat.tacz.TacZCompat.isReloading(c)) {
                com.kittytalents.compat.tacz.TacZCompat.triggerReload(c, c.getEquippedWeapon());
            }
        });
        h.succeedWhen(() -> {
            int loaded = com.kittytalents.compat.tacz.TacZCompat.getAmmoCount(c.getEquippedWeapon());
            int left = c.getAmmoPouch().getItem(0).getCount();
            h.assertTrue(loaded > 1 && left < 30, "30 rounds in the pouch: now " + loaded + " in the gun, " + left + " in the pouch");
        });
    }
}
