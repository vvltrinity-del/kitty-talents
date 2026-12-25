package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.cinematics.CinematicTriggers;
import com.kittytalents.combat.FelineElement;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.core.living.CaptainSquadCombos;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketCatEmote;
import com.kittytalents.network.PacketCinematicEvent;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.talent.Talents;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Kitty Talents 6.0 GameTests: merged cinematics defaults, packet serialization,
 * Ultimate elemental colors, Captain Squad Focus-Fire combos, speed cap, and 6.0 accessories.
 */
public class KittySixZeroGameTests {

    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testCinematicsDefaultOffAndCooldown(GameTestHelper h) {
        h.assertTrue(!KittyTalentsClientConfig.CINEMATICS_MASTER.getDefault(), "Master cinematics must default OFF");
        h.assertTrue(!KittyTalentsClientConfig.CINEMATICS_CUTSCENES.getDefault(), "Cutscenes must default OFF");
        h.assertTrue(!KittyTalentsClientConfig.CINEMATICS_IMPACT_FRAMES.getDefault(), "Impact frames must default OFF");
        h.assertTrue(!KittyTalentsClientConfig.CINEMATICS_CAT_ANIMATIONS.getDefault(), "Cat animations must default OFF");
        h.assertTrue(KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.getDefault() == 26,
                "Default impact cooldown must be 26 ticks, got " + KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.getDefault());
        h.succeed();
    }

    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testCinematicAndEmotePacketRoundTrip(GameTestHelper h) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PacketCinematicEvent out = new PacketCinematicEvent(
                CinematicEventType.ULTIMATE_CAST, 42, 0xFFF97316, "SOUL FLAME BARRAGE", "Fire Ultimate", 1.5F, true);
        out.toBytes(buf);
        PacketCinematicEvent in = new PacketCinematicEvent(buf);
        h.assertTrue(in.type() == CinematicEventType.ULTIMATE_CAST, "Event type mismatch");
        h.assertTrue(in.catEntityId() == 42, "Entity ID mismatch");
        h.assertTrue(in.accentArgb() == 0xFFF97316, "Accent mismatch");
        h.assertTrue("SOUL FLAME BARRAGE".equals(in.title()), "Title mismatch");
        h.assertTrue("Fire Ultimate".equals(in.subtitle()), "Subtitle mismatch");
        h.assertTrue(in.critOrKill(), "Flag mismatch");

        FriendlyByteBuf emoteBuf = new FriendlyByteBuf(Unpooled.buffer());
        new PacketCatEmote(PacketCatEmote.Emote.VICTORY_FLIP).toBytes(emoteBuf);
        PacketCatEmote decodedEmote = new PacketCatEmote(emoteBuf);
        h.assertTrue(decodedEmote.emote() == PacketCatEmote.Emote.VICTORY_FLIP, "Emote decode mismatch");

        // Out-of-bounds ordinal safety
        FriendlyByteBuf badBuf = new FriendlyByteBuf(Unpooled.buffer());
        badBuf.writeVarInt(999);
        h.assertTrue(new PacketCatEmote(badBuf).emote() == PacketCatEmote.Emote.SALUTE, "Invalid emote ordinal must clamp");

        // Verify elemental accent mapping covers all elements
        for (FelineElement el : FelineElement.values()) {
            h.assertTrue((CinematicTriggers.elementAccentArgb(el) & 0xFF000000) == 0xFF000000,
                    "Opaque ARGB required for " + el);
        }
        h.succeed();
    }

    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testCaptainFocusFireRalliesSquadAndBoostsDamage(GameTestHelper h) {
        CaptainSquadCombos.clearAll();
        UUID ownerId = UUID.randomUUID();

        TalentedCat captain = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        captain.setTame(true, true);
        captain.setOwnerUUID(ownerId);
        captain.setBondPoints(com.kittytalents.core.living.CatBond.pointsFor(TalentedCat.CAPTAIN_BOND));
        h.assertTrue(captain.promoteToCaptain(), "Captain promotion should succeed at bond 10");
        captain.setCatMode(CatMode.AGGRESSIVE);

        TalentedCat wingman = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 2));
        wingman.setTame(true, true);
        wingman.setOwnerUUID(ownerId);
        wingman.setCatMode(CatMode.AGGRESSIVE);

        // Ravager has 100 max HP (>= 40 elite threshold)
        Ravager boss = h.spawn(net.minecraft.world.entity.EntityTypes.RAVAGER, new BlockPos(3, 2, 4));
        boss.setNoAi(true);
        float hpBefore = boss.getHealth();

        // Captain strikes -> marks target, applies Glowing, rallies wingman, applies +20% combo damage!
        boss.hurt(captain.damageSources().mobAttack(captain), 10.0F);
        h.assertTrue(CaptainSquadCombos.isMarkedFor(wingman, boss), "Wingman should see Focus-Fire mark");
        h.assertTrue(boss.hasEffect(MobEffects.GLOWING), "Marked target should glow");
        h.assertTrue(wingman.getTarget() == boss, "Standing squad wingman should lock onto marked target");
        float captainDealt = hpBefore - boss.getHealth();
        h.assertTrue(captainDealt >= 11.5F, "Marked target should take +20% Focus-Fire damage, dealt=" + captainDealt);

        // Wingman strikes marked target -> also gets +20% bonus!
        boss.damageCooldownTime = 0; // 26.x hit cooldown (1.20.1: setInvulnerableTime(0))
        float hpBeforeWingman = boss.getHealth();
        boss.hurt(wingman.damageSources().mobAttack(wingman), 10.0F);
        float wingmanDealt = hpBeforeWingman - boss.getHealth();
        h.assertTrue(wingmanDealt >= 11.5F, "Wingman should also deal +20% Focus-Fire damage, dealt=" + wingmanDealt);

        CaptainSquadCombos.clearAll();
        h.succeed();
    }

    @KTGameTest(template = "empty", timeoutTicks = 20)
    public static void testSixZeroAccessoriesAndSpeedCap(GameTestHelper h) {
        TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 2));
        cat.setCatMode(CatMode.STAY);
        cat.setTalentLevel(Talents.FELINE_AGILITY, Talents.FELINE_AGILITY.getMaxLevel());

        // Base speed is not capped (riding and Twine read it); only AI navigation speed is eased.
        double baseSpeed = cat.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(baseSpeed > 0.45D || cat.getTrait() == com.kittytalents.core.living.CatTrait.LAZY,
                "Max Feline Agility base speed should stay uncapped (no 0.45 cap), got " + baseSpeed);
        float walk = TalentedCat.softCapAiSpeed(0.3F);
        float fast = TalentedCat.softCapAiSpeed((float) baseSpeed);
        float retreat = TalentedCat.softCapAiSpeed((float) baseSpeed * 1.5F);
        h.assertTrue(walk == 0.3F, "Normal cat walking speed should be unchanged, got " + walk);
        h.assertTrue(fast < TalentedCat.AI_SPEED_LIMIT && retreat < TalentedCat.AI_SPEED_LIMIT,
                "AI speed should stay under the limit, got " + fast + " / " + retreat);
        h.assertTrue(retreat > fast && fast > walk, "AI speed multipliers should still order speeds");

        ItemStack visor = new ItemStack(ModItems.TACTICAL_VISOR.get());
        ItemStack mask = new ItemStack(ModItems.KITSUNE_MASK.get());
        ItemStack bandana = new ItemStack(ModItems.COMBAT_BANDANA.get());
        cat.setCosmeticSlot(0, visor);
        cat.setCosmeticSlot(1, mask);
        cat.setCosmeticSlot(2, bandana);

        h.assertTrue(cat.getCosmeticSlot(0).is(ModItems.TACTICAL_VISOR.get()), "Tactical Visor should equip");
        h.assertTrue(cat.getCosmeticSlot(1).is(ModItems.KITSUNE_MASK.get()), "Kitsune Mask should equip");
        h.assertTrue(cat.getCosmeticSlot(2).is(ModItems.COMBAT_BANDANA.get()), "Combat Bandana should equip");
        h.succeed();
    }

    @KTGameTest(template = "empty", timeoutTicks = 40)
    public static void testMenusExtraDataRoundTripAndCreativeTab(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.join(h, new BlockPos(2, 2, 2), "MenuTester");
        TalentedCat cat = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 3));
        cat.tame(player);

        // CatTalentMenu open + extraData round-trip
        cat.openTalentScreen(player);
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.CatTalentMenu,
                "openTalentScreen should open CatTalentMenu, got " + player.containerMenu.getClass().getSimpleName());
        FriendlyByteBuf talentBuf = new FriendlyByteBuf(Unpooled.buffer());
        talentBuf.writeInt(cat.getId());
        var clientTalentMenu = new com.kittytalents.inventory.CatTalentMenu(10, player.getInventory(), talentBuf);
        h.assertTrue(clientTalentMenu.getCat() == cat, "CatTalentMenu buffer decode should resolve cat");

        // CatPackMenu open + synced row byte round-trip + null-cat safety
        cat.setTalentLevel(Talents.KITTY_PACK, 3);
        cat.openPackScreen(player);
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.CatPackMenu,
                "openPackScreen should open CatPackMenu, got " + player.containerMenu.getClass().getSimpleName());
        int expectedRows = Math.max(1, Math.min(3, cat.getPackSlotCount() / 9));
        FriendlyByteBuf packBuf = new FriendlyByteBuf(Unpooled.buffer());
        packBuf.writeInt(cat.getId());
        packBuf.writeByte(cat.getPackSlotCount());
        packBuf.writeBoolean(false);
        var clientPackMenu = new com.kittytalents.inventory.CatPackMenu(11, player.getInventory(), packBuf);
        h.assertTrue(clientPackMenu.getCat() == cat && clientPackMenu.getNumRows() == expectedRows,
                "CatPackMenu buffer decode should preserve cat and rows=" + expectedRows);
        FriendlyByteBuf badPackBuf = new FriendlyByteBuf(Unpooled.buffer());
        badPackBuf.writeInt(-99999);
        badPackBuf.writeByte(9);
        badPackBuf.writeBoolean(false);
        var safeNullPack = new com.kittytalents.inventory.CatPackMenu(12, player.getInventory(), badPackBuf);
        h.assertTrue(safeNullPack.getCat() == null && safeNullPack.getNumRows() == 1,
                "CatPackMenu should safely handle missing entity");

        // All 4 block menus via MC 26.3 useWithoutItem + null-BE safety
        BlockPos bowlPos = new BlockPos(1, 2, 1);
        BlockPos habPos = new BlockPos(2, 2, 1);
        BlockPos ovenPos = new BlockPos(3, 2, 1);
        BlockPos stationPos = new BlockPos(4, 2, 1);
        h.setBlock(bowlPos, com.kittytalents.registry.ModBlocks.CAT_FOOD_BOWL.get());
        h.setBlock(habPos, com.kittytalents.registry.ModBlocks.KITTY_HABITAT.get());
        h.setBlock(ovenPos, com.kittytalents.registry.ModBlocks.TREAT_OVEN.get());
        h.setBlock(stationPos, com.kittytalents.registry.ModBlocks.KITTY_WORK_STATION.get());

        h.getBlockState(bowlPos).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(bowlPos)), net.minecraft.core.Direction.UP, h.absolutePos(bowlPos), false));
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.CatFoodBowlMenu, "CatFoodBowl should open menu");

        h.getBlockState(habPos).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(habPos)), net.minecraft.core.Direction.UP, h.absolutePos(habPos), false));
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.KittyHabitatMenu, "KittyHabitat should open menu");

        // Clipboard useItemOn on KittyHabitat must still PASS so KittyWorkClipboardItem#useOn executes
        var clipResult = h.getBlockState(habPos).useItemOn(new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get()), level, player,
                net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                        net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(habPos)), net.minecraft.core.Direction.UP, h.absolutePos(habPos), false));
        h.assertTrue(clipResult == net.minecraft.world.InteractionResult.PASS,
                "KittyHabitat should return PASS for KittyWorkClipboardItem, got " + clipResult);

        h.getBlockState(ovenPos).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(ovenPos)), net.minecraft.core.Direction.UP, h.absolutePos(ovenPos), false));
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.TreatOvenMenu, "TreatOven should open menu");

        h.getBlockState(stationPos).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(stationPos)), net.minecraft.core.Direction.UP, h.absolutePos(stationPos), false));
        h.assertTrue(player.containerMenu instanceof com.kittytalents.inventory.KittyWorkStationMenu, "KittyWorkStation should open menu");

        // A block menu decoded at an air position gets an empty stand-in
        BlockPos airAbs = h.absolutePos(new BlockPos(6, 4, 6));
        FriendlyByteBuf airBuf1 = new FriendlyByteBuf(Unpooled.buffer());
        airBuf1.writeBlockPos(airAbs);
        h.assertTrue(new com.kittytalents.inventory.KittyHabitatMenu(20, player.getInventory(), airBuf1).getHabitat() != null,
                "KittyHabitatMenu should tolerate missing BE");
        FriendlyByteBuf airBuf2 = new FriendlyByteBuf(Unpooled.buffer());
        airBuf2.writeBlockPos(airAbs);
        h.assertTrue(new com.kittytalents.inventory.KittyWorkStationMenu(21, player.getInventory(), airBuf2).getStation() != null,
                "KittyWorkStationMenu should tolerate missing BE");
        FriendlyByteBuf airBuf3 = new FriendlyByteBuf(Unpooled.buffer());
        airBuf3.writeBlockPos(airAbs);
        h.assertTrue(new com.kittytalents.inventory.TreatOvenMenu(22, player.getInventory(), airBuf3).getOven() != null,
                "TreatOvenMenu should tolerate missing BE");

        // PRODUCER_STICK present in Creative Tab
        var tab = com.kittytalents.registry.ModCreativeTabs.KITTY_TALENTS_TAB.get();
        tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                level.enabledFeatures(), false, level.registryAccess()));
        boolean hasProducerStick = tab.getDisplayItems().stream().anyMatch(s -> s.is(ModItems.PRODUCER_STICK.get()));
        h.assertTrue(hasProducerStick, "PRODUCER_STICK must be listed in KITTY_TALENTS_TAB");

        h.succeed();
    }
}
