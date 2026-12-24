package com.kittytalents.test;

import com.kittytalents.KittyTalents;
import com.kittytalents.ability.CatAbilities;
import com.kittytalents.combat.CatRole;
import com.kittytalents.combat.FelineElement;
import com.kittytalents.combat.FelineEnergyEngine;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.core.living.CatBond;
import com.kittytalents.core.living.CatTrait;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.ProductionTier;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.talent.Talent;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDeathEvent;
import com.kittytalents.loader.neoforge.gametest.GameTestHolder;
import com.kittytalents.loader.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Stress experiment, not a pass/fail check: the strongest cat the mod can build against 100 Wardens.
 * Off by default (each fight takes minutes). Run with {@code gradlew runGameTestServer -PwardenArena -PwithCompat}.
 * Results go to the log (search "[WARDEN ARENA]") and to run-gametest/warden_arena_*.txt.
 */
@GameTestHolder(KittyTalents.MODID)
@PrefixGameTestTemplate(false)
public class KittyWardenArenaGameTests {

    private static final int WARDENS = 100;
    private static final int FIGHT_TICKS = 6000; // 5 minutes of game time

    /** -PwardenArena runs the fights; -PwardenArena=diag runs only the one-Warden diagnostic. */
    private static String mode() {
        return System.getProperty("kittytalents.wardenArena", "");
    }

    private static boolean enabled() {
        return mode().equals("true");
    }

    @GameTest(template = "arena", timeoutTicks = FIGHT_TICKS + 200, batch = "warden_arena_gun")
    public static void wardenArenaGunCat(GameTestHelper h) {
        if (!enabled()) { h.succeed(); return; }
        fight(h, true);
    }

    @GameTest(template = "arena", timeoutTicks = FIGHT_TICKS + 200, batch = "warden_arena_sword")
    public static void wardenArenaSwordCat(GameTestHelper h) {
        if (!enabled()) { h.succeed(); return; }
        fight(h, false);
    }

    /** One Warden next to: a plain tame cat, the maxed cat, and a zombie. Logs what the Warden does and every hit. */
    @GameTest(template = "arena", timeoutTicks = 520, batch = "warden_arena_diag")
    public static void wardenArenaDiagnostic(GameTestHelper h) {
        if (!mode().equals("diag")) { h.succeed(); return; }
        TestPlayer owner = KittyTalentGameTests.joinFakeOwner(h, new BlockPos(1, 2, 1));
        owner.setInvulnerable(true);
        List<String> notes = new ArrayList<>();
        TalentedCat plain = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(4, 2, 4));
        plain.tame(owner);
        plain.setCatMode(CatMode.STAY);
        TalentedCat maxed = buildMaxedCat(h, owner, false, notes);
        maxed.setCatMode(CatMode.STAY);
        net.minecraft.world.entity.monster.Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(26, 2, 4));
        zombie.setNoAi(true);
        zombie.setPersistenceRequired();
        net.minecraft.world.entity.LivingEntity[] targets = {plain, maxed, zombie};
        String[] names = {"plain cat", "maxed cat", "zombie"};
        Warden[] ws = new Warden[3];
        int[] attacks = new int[3], hurts = new int[3], damages = new int[3];
        for (int i = 0; i < 3; i++) {
            BlockPos at = new BlockPos(i == 0 ? 4 : i == 1 ? 16 : 26, 2, 12);
            ws[i] = h.spawn(EntityType.WARDEN, at);
            ws[i].setPersistenceRequired();
            noDigging(ws[i]);
            ws[i].increaseAngerAt(targets[i], 150, false);
        }
        Consumer<com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent> onAttack = e -> {
            for (int i = 0; i < 3; i++) if (e.getEntity() == targets[i]) {
                attacks[i]++;
                notes.add(String.format("ATTACK on %s: %.1f from %s (%s) canceled=%s", names[i], e.getAmount(),
                        e.getSource().getEntity() == null ? "-" : e.getSource().getEntity().getType().toShortString(),
                        e.getSource().getMsgId(), e.isCanceled()));
            }
        };
        Consumer<com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent> onHurt = e -> {
            for (int i = 0; i < 3; i++) if (e.getEntity() == targets[i]) hurts[i]++;
        };
        Consumer<LivingDamageEvent.Pre> onDamage = e -> {
            for (int i = 0; i < 3; i++) if (e.getEntity() == targets[i]) damages[i]++;
        };
        NeoForge.EVENT_BUS.addListener(com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent.class, onAttack);
        NeoForge.EVENT_BUS.addListener(com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent.class, onHurt);
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Pre.class, onDamage);
        int[] tick = {0};
        h.onEachTick(() -> {
            if (tick[0] < 0) return;
            tick[0]++;
            if (tick[0] % 40 == 0) {
                for (int i = 0; i < 3; i++) {
                    Warden w = ws[i];
                    var brain = w.getBrain();
                    notes.add(String.format("t=%d %s-warden: alive=%s anger=%d level=%s activity=%s pose=%s attackTarget=%s roarTarget=%s angryAt=%s dist=%.1f targetHP=%.1f",
                            tick[0], names[i], w.isAlive(), w.getClientAngerLevel(), w.getAngerLevel(),
                            brain.getActiveNonCoreActivity().map(Object::toString).orElse("-"), w.getPose(),
                            brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET).map(x -> x.getType().toShortString()).orElse("-"),
                            brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ROAR_TARGET).map(x -> x.getType().toShortString()).orElse("-"),
                            w.getEntityAngryAt().map(x -> x.getType().toShortString()).orElse("-"),
                            w.distanceTo(targets[i]), targets[i].getHealth()));
                }
            }
            if (tick[0] >= 480) {
                tick[0] = -1;
                NeoForge.EVENT_BUS.unregister(onAttack);
                NeoForge.EVENT_BUS.unregister(onHurt);
                NeoForge.EVENT_BUS.unregister(onDamage);
                for (int i = 0; i < 3; i++) notes.add(names[i] + ": attack events " + attacks[i] + ", hurt events " + hurts[i] + ", damage events " + damages[i]);
                report(h, "diag", notes, null);
                for (Warden w : ws) w.discard();
                KittyTalentGameTests.leave(h, owner);
                h.succeed();
            }
        });
    }

    // ------------------------------------------------------------------------------------------------ the cat

    @SuppressWarnings("unchecked")
    private static ItemStack enchanted(ItemStack stack, Object... enchantAndLevel) {
        for (int i = 0; i < enchantAndLevel.length; i += 2) {
            com.kittytalents.util.Enchants.enchant(com.kittytalents.loader.neoforge.server.ServerLifecycleHooks.getCurrentServer().registryAccess(), stack,
                    (net.minecraft.resources.ResourceKey<Enchantment>) enchantAndLevel[i], (Integer) enchantAndLevel[i + 1]);
        }
        stack.set(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(true));
        return stack;
    }

    private static TalentedCat buildMaxedCat(GameTestHelper h, TestPlayer owner, boolean gun, List<String> notes) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(16, 2, 4));
        c.tame(owner);
        c.setCatMode(CatMode.AGGRESSIVE);
        c.setOrderedToSit(false);
        c.setPersistenceRequired();

        int maxLevel = KittyTalentsConfig.COMMON.maxCatLevel.get();
        c.setCatLevel(maxLevel);
        c.setCatVariant(CatVariant.NETHERITE);
        c.setProductionTier(ProductionTier.NETHERITE);
        c.setNekomata(true);
        c.setDireAwakened(true);
        c.setTrait(CatTrait.BRAVE);
        c.setBondPoints(CatBond.pointsFor(CatBond.MAX_LEVEL));
        c.setCatRole(CatRole.BREAKER);
        boolean promoted = c.promoteRole();
        boolean captain = c.promoteToCaptain();
        c.setPrimaryElement(FelineElement.ARCANE); // Wardens are Shadow: Arcane hits them for 2x

        // Skill points, spent the real way (trainTalent), no cap on Dire Treats.
        c.setSkillPoints(250);
        int spent = 0, trained = 0;
        boolean progress = true;
        while (progress) {
            progress = false;
            for (Talent t : Talents.getAll()) {
                if (c.getTalentLevel(t) >= t.getMaxLevel()) continue;
                int before = c.getSkillPoints();
                if (c.trainTalent(t)) { spent += before - c.getSkillPoints(); trained++; progress = true; }
            }
        }
        int forced = 0;
        for (Talent t : Talents.getAll()) {
            if (c.getTalentLevel(t) < t.getMaxLevel()) { c.setTalentLevel(t, t.getMaxLevel()); forced++; }
        }
        notes.add("skill points: started 250, spent " + spent + " on " + trained + " ranks, " + c.getSkillPoints()
                + " left; " + forced + " talents still short and topped up directly (250 points was not enough to max everything)");

        c.setAbilitySlot1(CatAbilities.SHADOW_STRIKE.getId());
        c.setAbilitySlot2(CatAbilities.ARCANE_BLINK.getId());
        c.setAbilitySlot3(CatAbilities.FROST_NOVA.getId());
        c.setAbilityUltimate(CatAbilities.SOUL_FLAME_BARRAGE.getId());

        // Netherite armor with max survival enchants (note: the cat does not apply armor enchants).
        c.setArmorSlotItem(1, enchanted(new ItemStack(Items.NETHERITE_HELMET), Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1, Enchantments.THORNS, 3, Enchantments.RESPIRATION, 3, Enchantments.AQUA_AFFINITY, 1));
        c.setArmorSlotItem(2, enchanted(new ItemStack(Items.NETHERITE_CHESTPLATE), Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1, Enchantments.THORNS, 3));
        c.setArmorSlotItem(3, enchanted(new ItemStack(Items.NETHERITE_LEGGINGS), Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1, Enchantments.THORNS, 3, Enchantments.SWIFT_SNEAK, 3));
        c.setArmorSlotItem(4, enchanted(new ItemStack(Items.NETHERITE_BOOTS), Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1, Enchantments.THORNS, 3, Enchantments.FEATHER_FALLING, 4, Enchantments.DEPTH_STRIDER, 3, Enchantments.SOUL_SPEED, 3));

        if (gun) {
            ItemStack m107 = TacZCompat.makeGun(ResourceLocation.fromNamespaceAndPath("tacz", "m107"));
            c.setEquippedWeapon(m107);
            for (int i = 0; i < c.getAmmoPouch().getContainerSize(); i++) c.getAmmoPouch().setItem(i, WardenArenaTacz.ammo("50bmg", 64));
            for (int i = 0; i < c.getCatPack().getContainerSize(); i++) c.getCatPack().setItem(i, WardenArenaTacz.ammo("50bmg", 64));
            notes.add("weapon: TaCZ M107 (.50 BMG), pouch + pack filled with .50 BMG; gun equipped = " + TacZCompat.isGun(c.getMainHandItem()));
        } else {
            c.setEquippedWeapon(enchanted(new ItemStack(Items.NETHERITE_SWORD), Enchantments.SHARPNESS, 5, Enchantments.FIRE_ASPECT, 2, Enchantments.KNOCKBACK, 2, Enchantments.LOOTING, 3, Enchantments.SWEEPING_EDGE, 3, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1));
            notes.add("weapon: Netherite Sword, Sharpness V, Fire Aspect II, Knockback II, Looting III, Sweeping Edge III, Unbreaking III, Mending");
        }

        c.setHealth(c.getMaxHealth());
        c.setEnergy(FelineEnergyEngine.getMaxEnergy(c));
        notes.add("level " + c.getCatLevel() + " (config max " + maxLevel + "), role Breaker promoted=" + promoted
                + ", Captain=" + captain + ", Nekomata, Netherite tier + variant, Brave, bond 10, Arcane element");
        return c;
    }

    // ------------------------------------------------------------------------------------------------ the fight

    /** Gear attribute modifiers land on the cat's next tick, so read this after the first second, not at spawn. */
    private static String stats(TalentedCat c) {
        return String.format("stats (after gear settles): max HP %.1f, armor %.1f, toughness %.1f, attack damage %.1f, knockback resist %.2f, speed %.3f, max Energy %d",
                c.getMaxHealth(), c.getAttributeValue(Attributes.ARMOR), c.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                c.getAttributeValue(Attributes.ATTACK_DAMAGE), c.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),
                c.getAttributeValue(Attributes.MOVEMENT_SPEED), FelineEnergyEngine.getMaxEnergy(c));
    }

    /** What the cat is busy with, to tell a slow fight from a stuck cat. */
    private static String doing(TalentedCat c) {
        net.minecraft.world.entity.LivingEntity target = c.getTarget();
        ItemStack weapon = c.getEquippedWeapon();
        return "  target " + (target == null ? "none" : String.format("%.0f blocks%s%s", target.distanceTo(c), target.isAlive() ? "" : " dead", c.getSensing().hasLineOfSight(target) ? "" : " unseen"))
                + (c.level() instanceof net.minecraft.server.level.ServerLevel sl && !sl.isPositionEntityTicking(c.blockPosition()) ? " FROZEN: outside the loaded chunks" : "") + ", at " + c.blockPosition().toShortString() + " age " + c.tickCount
                + ", mode " + c.getCatMode() + (TacZCompat.isGun(weapon) ? ", " + TacZCompat.getAmmoCount(weapon) + " rounds" + (TacZCompat.isReloading(c) ? " reloading" : "") : ", " + weapon)
                + ", " + c.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList();
    }

    private static final class Tally {
        float dealt, taken, biggestHit;
        int catKills, otherDeaths, hitsTaken, revives, ticks, shots, rounds, downedAt = -1;
        float lowestHp = Float.MAX_VALUE;
        final List<String> timeline = new ArrayList<>();
    }

    private static void fight(GameTestHelper h, boolean gun) {
        String name = gun ? "gun" : "sword";
        if (gun && !TacZCompat.isLoaded()) {
            report(h, name, List.of("SKIPPED: TaCZ is not loaded. Run with -PwithCompat."), null);
            h.succeed();
            return;
        }
        TestPlayer owner = KittyTalentGameTests.joinFakeOwner(h, new BlockPos(16, 2, 1));
        owner.setInvulnerable(true); // Wardens skip invulnerable targets, so they all go for the cat
        List<String> notes = new ArrayList<>();
        TalentedCat cat = buildMaxedCat(h, owner, gun, notes);
        // A cat that leaps out of the test's own chunks would freeze there: keep the neighbours loaded too.
        var middle = new net.minecraft.world.level.ChunkPos(h.absolutePos(new BlockPos(16, 2, 16)));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) h.getLevel().setChunkForced(middle.x + x, middle.z + z, true);

        List<Warden> wardens = new ArrayList<>();
        for (int i = 0; i < WARDENS; i++) {
            Warden w = h.spawn(EntityType.WARDEN, new BlockPos(3 + (i % 10) * 3, 2, 12 + (i / 10) * 2));
            w.setPersistenceRequired();
            noDigging(w);
            w.increaseAngerAt(cat, 150, false);
            wardens.add(w);
        }

        Tally t = new Tally();
        Consumer<LivingDamageEvent.Pre> onDamage = e -> {
            if (e.getEntity() == cat) {
                t.taken += com.kittytalents.util.HurtTiming.healthLoss(e);
                t.hitsTaken++;
                t.biggestHit = Math.max(t.biggestHit, com.kittytalents.util.HurtTiming.healthLoss(e));
            } else if (e.getEntity() instanceof Warden w && wardens.contains(w) && isCat(e.getSource().getEntity(), cat)) {
                t.dealt += Math.min(com.kittytalents.util.HurtTiming.healthLoss(e), w.getHealth());
            }
        };
        Consumer<LivingDeathEvent> onDeath = e -> {
            if (e.getEntity() instanceof Warden w && wardens.contains(w)) {
                if (isCat(e.getSource().getEntity(), cat)) t.catKills++; else t.otherDeaths++;
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Pre.class, onDamage);
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, onDeath);

        float[] prevHp = {cat.getHealth()};
        h.onEachTick(() -> {
            if (t.ticks < 0) return; // finished
            t.ticks++;
            float hp = cat.getHealth();
            t.lowestHp = Math.min(t.lowestHp, hp);
            if (prevHp[0] < cat.getMaxHealth() * 0.25F && hp - prevHp[0] > cat.getMaxHealth() * 0.4F) t.revives++;
            prevHp[0] = hp;
            int rounds = TacZCompat.getAmmoCount(cat.getEquippedWeapon());
            if (rounds < t.rounds) t.shots += t.rounds - rounds;
            t.rounds = rounds;
            if (t.ticks == 20) notes.add(stats(cat));
            if (t.ticks % 20 == 0) {
                for (Warden w : wardens) if (w.isAlive()) { noDigging(w); w.increaseAngerAt(cat, 150, false); }
            }
            long alive = wardens.stream().filter(Warden::isAlive).count();
            if (t.ticks % 200 == 0) {
                t.timeline.add(String.format("t=%3ds  wardens left %3d  cat HP %.1f/%.1f  dealt %.0f  taken %.0f%s",
                        t.ticks / 20, alive, hp, cat.getMaxHealth(), t.dealt, t.taken, "  shots " + t.shots + doing(cat)));
            }
            boolean downed = !cat.isAlive() || cat.isIncapacitated();
            if (downed && t.downedAt < 0) t.downedAt = t.ticks;
            if (downed || alive == 0 || t.ticks >= FIGHT_TICKS) {
                String outcome = alive == 0 ? "CAT WINS: all " + WARDENS + " Wardens dead"
                        : downed ? (cat.isAlive() ? "CAT DOWNED (immortal cats: knocked out, not dead)" : "CAT DIED")
                        : "TIME UP (" + FIGHT_TICKS / 20 + "s)";
                int ticks = t.ticks;
                t.ticks = -1;
                NeoForge.EVENT_BUS.unregister(onDamage);
                NeoForge.EVENT_BUS.unregister(onDeath);
                List<String> out = new ArrayList<>(notes);
                out.add("");
                out.add("RESULT: " + outcome + " after " + String.format("%.1f", ticks / 20.0) + "s");
                out.add(String.format("Wardens killed by the cat: %d / %d (other deaths: %d), still alive: %d", t.catKills, WARDENS, t.otherDeaths, alive));
                out.add(String.format("damage dealt to Wardens: %.0f of %.0f total Warden HP (%.1f per second)", t.dealt, WARDENS * 500.0, t.dealt / Math.max(1, ticks / 20.0)));
                out.add(String.format("damage taken: %.0f over %d hits, biggest hit %.1f, lowest HP %.1f, big heal-ups (likely Nine Lives) %d",
                        t.taken, t.hitsTaken, t.biggestHit, t.lowestHp, t.revives));
                report(h, name, out, t.timeline);
                for (Warden w : wardens) if (w.isAlive()) w.discard();
                KittyTalentGameTests.leave(h, owner);
                h.succeed();
            }
        });
    }

    /**
     * h.spawn skips Warden.finalizeSpawn, which sets the DIG_COOLDOWN memory. Without it the Warden's dig activity
     * outranks fighting, so it roars, locks on, then just stands there trying to burrow. Keep the cooldown topped up.
     */
    private static void noDigging(Warden w) {
        w.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN,
                net.minecraft.util.Unit.INSTANCE, 12000L);
    }

    private static boolean isCat(Entity source, TalentedCat cat) {
        return source == cat;
    }

    private static void report(GameTestHelper h, String name, List<String> lines, List<String> timeline) {
        List<String> all = new ArrayList<>();
        all.add("===== WARDEN ARENA (" + name + " cat vs " + WARDENS + " Wardens) =====");
        all.addAll(lines);
        if (timeline != null && !timeline.isEmpty()) { all.add("timeline:"); all.addAll(timeline); }
        for (String l : all) KittyTalents.LOGGER.info("[WARDEN ARENA] {}", l);
        try {
            Path file = h.getLevel().getServer().getServerDirectory().resolve("warden_arena_" + name + ".txt");
            Files.write(file, all);
        } catch (IOException e) {
            KittyTalents.LOGGER.warn("[WARDEN ARENA] could not write the report file", e);
        }
    }
}
