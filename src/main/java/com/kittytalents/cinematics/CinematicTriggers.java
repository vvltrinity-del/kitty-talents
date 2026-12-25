package com.kittytalents.cinematics;

import com.kittytalents.ability.CatAbility;
import com.kittytalents.combat.FelineElement;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketCinematicEvent;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.talent.Talents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.Projectile;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDeathEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingEvent;
import com.kittytalents.loader.bus.api.EventPriority;
import com.kittytalents.loader.bus.api.SubscribeEvent;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Watches Kitty Talents milestones, Ultimate casts, Captain Focus-Fire rallies, combat strikes, gunshots,
 * TaCZ 3-phase reloads, pounces, petting, Nine Lives revives, Boss Finishers, and optional Apothecat Ascensions
 * (via NBT, zero hard dependency), broadcasting lightweight cinematic/animation/impact packets to nearby clients.
 */
public final class CinematicTriggers {
    private static final TagKey<EntityType<?>> FORGE_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));

    private static final String COMPAT_ROOT_TAG = "kittytalentscompat";
    private static final String APOTHECAT_KEY = "apothecat";
    private static final Map<UUID, CatSnapshot> SNAPSHOTS = new ConcurrentHashMap<>();

    private CinematicTriggers() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(CinematicTriggers.class);
    }

    /** Forgets every cat's last seen state, so it doesn't leak into the next world (singleplayer world switch). */
    public static void clearAll() {
        SNAPSHOTS.clear();
    }

    /** Direct 6.0 Pillar 1 hook called from {@link CatAbility#tryCast} whenever an Ultimate fires. */
    public static void onUltimateCast(TalentedCat cat, CatAbility ability) {
        if (cat == null || ability == null || cat.level().isClientSide) return;
        int color = elementAccentArgb(ability.getElement());
        String title = ability.getDisplayName().toUpperCase(Locale.ROOT);
        String sub = cat.getDisplayName().getString() + " · " + elementLabel(ability.getElement()) + " Ultimate";
        PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                CinematicEventType.ULTIMATE_CAST,
                cat.getId(),
                color,
                title,
                sub,
                1.5F,
                true
        ));
        PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                CinematicEventType.ANIM_ASCEND_LEVITATE,
                cat.getId(),
                color,
                "",
                "",
                1.35F,
                false
        ));
    }

    /** Direct 6.0 Pillar 2 hook called from {@code CaptainSquadCombos} when a Captain marks a Focus-Fire target. */
    public static void onCaptainFocusFire(TalentedCat captain, LivingEntity target, int squadCount) {
        if (captain == null || target == null || captain.level().isClientSide) return;
        String suffix = squadCount > 1 ? " (" + squadCount + " cats)" : "";
        String sub = "Captain " + captain.getDisplayName().getString()
                + " marked " + target.getDisplayName().getString() + suffix;
        PacketHandler.sendNear(captain, 32.0D, new PacketCinematicEvent(
                CinematicEventType.CAPTAIN_RALLY,
                captain.getId(),
                0xFFF59E0B,
                "FOCUS FIRE",
                sub,
                1.2F,
                true
        ));
        PacketHandler.sendNear(captain, 32.0D, new PacketCinematicEvent(
                CinematicEventType.ANIM_EMOTE_SALUTE,
                captain.getId(),
                0xFFF59E0B,
                "",
                "",
                1.0F,
                false
        ));
    }

    public static int elementAccentArgb(FelineElement element) {
        if (element == null) return 0xFFA855F7;
        return switch (element) {
            case FIRE -> 0xFFF97316;
            case FROST -> 0xFF38BDF8;
            case WATER -> 0xFF0EA5E9;
            case ELECTRIC -> 0xFFFACC15;
            case SHADOW -> 0xFF9333EA;
            case POISON -> 0xFF84CC16;
            case NATURE -> 0xFF22C55E;
            case ARCANE -> 0xFFC084FC;
            case PHYSICAL -> 0xFFEF4444;
        };
    }

    private static String elementLabel(FelineElement element) {
        if (element == null) return "Arcane";
        String n = element.name();
        return Character.toUpperCase(n.charAt(0)) + n.substring(1).toLowerCase(Locale.ROOT);
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof TalentedCat cat) {
            SNAPSHOTS.remove(cat.getUUID());
        }
    }

    @SubscribeEvent
    public static void onCatTick(com.kittytalents.loader.neoforge.event.tick.EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof TalentedCat cat) || cat.level().isClientSide) return;
        if (!cat.isAlive()) return;

        CatSnapshot prev = SNAPSHOTS.get(cat.getUUID());
        boolean tame = cat.isTame();
        boolean dire = cat.isDireAwakened();
        int level = cat.getCatLevel();
        int lastShot = cat.getLastShotTick();
        int pounces = cat.getPouncesPerformed();
        int timesPet = cat.getTimesPet();
        String apothecatRarity = readApothecatRarity(cat);
        boolean hasGun = cat.hasEquippedGun();
        boolean reloading = hasGun && TacZCompat.isReloading(cat);
        int gunAmmo = hasGun ? TacZCompat.getAmmoCount(cat.getEquippedWeapon()) : -1;

        if (prev == null) {
            SNAPSHOTS.put(cat.getUUID(), new CatSnapshot(tame, dire, level, lastShot, pounces, timesPet, apothecatRarity, reloading, gunAmmo));
            return;
        }

        // 1) New Companion Tamed
        if (!prev.tamed && tame) {
            PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                    CinematicEventType.NEW_COMPANION,
                    cat.getId(),
                    CinematicEventType.NEW_COMPANION.defaultAccentArgb(),
                    "NEW COMPANION",
                    cat.getDisplayName().getString(),
                    1.0F,
                    true
            ));
            PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_PET_BOUNCE, cat.getId(),
                    CinematicEventType.ANIM_PET_BOUNCE.defaultAccentArgb(), "", "", 1.0F, false
            ));
        }

        // 2) Dire Awakening Cutscene
        if (!prev.dire && dire) {
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.DIRE_AWAKENING,
                    cat.getId(),
                    0xFFDC2626,
                    "DIRE AWAKENING",
                    cat.getDisplayName().getString() + " — Unleashed",
                    1.5F,
                    true
            ));
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_ASCEND_LEVITATE, cat.getId(),
                    0xFFDC2626, "", "", 1.5F, false
            ));
        }

        // 3) Apothecat Ascension Cutscene (fires ONLY on strict rarity tier upgrade so renaming never retriggers!)
        if (!apothecatRarity.isEmpty()
                && rarityRank(apothecatRarity) >= rarityRank("RARE")
                && rarityRank(apothecatRarity) > rarityRank(prev.apothecatRarity)) {
            String archetype = readApothecatArchetype(cat);
            int color = rarityColor(apothecatRarity);
            String title = apothecatRarity + " ASCENSION";
            String sub = archetype.isEmpty()
                    ? cat.getDisplayName().getString()
                    : apothecatRarity + " " + archetype + " · " + cat.getDisplayName().getString();
            float power = ("MYTHIC".equals(apothecatRarity) || "ANCIENT".equals(apothecatRarity)) ? 1.5F : 1.15F;
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.APOTHECAT_ASCENSION,
                    cat.getId(),
                    color,
                    title,
                    sub,
                    power,
                    true
            ));
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_ASCEND_LEVITATE, cat.getId(),
                    color, "", "", 1.3F, false
            ));
        }

        // 4) Level-Up Milestones (10, 20, 30, 50, 100)
        int milestone = highestMilestone(prev.level, level);
        if (tame && milestone > 0) {
            PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                    CinematicEventType.LEVEL_MILESTONE,
                    cat.getId(),
                    0xFF38BDF8,
                    "LEVEL " + milestone,
                    cat.getDisplayName().getString(),
                    1.0F,
                    true
            ));
            PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_PET_BOUNCE, cat.getId(),
                    0xFF38BDF8, "", "", 1.2F, false
            ));
        }

        // 5) TaCZ Gun Recoil & 3-Phase Reloading Animations
        if (lastShot != prev.lastShot && lastShot > 0) {
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_GUN_RECOIL, cat.getId(),
                    CinematicEventType.ANIM_GUN_RECOIL.defaultAccentArgb(), "", "", 1.0F, false
            ));
        }

        boolean startedReload = reloading && !prev.reloading;
        boolean refilledMag = hasGun && prev.gunAmmo >= 0 && gunAmmo > prev.gunAmmo;
        boolean ongoingLongReload = reloading && (cat.tickCount % 22 == 0);
        if (startedReload || refilledMag || ongoingLongReload) {
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_GUN_RELOAD, cat.getId(),
                    CinematicEventType.ANIM_GUN_RELOAD.defaultAccentArgb(), "", "", 1.0F, false
            ));
        }

        // 6) Pounce Leap Animation
        if (pounces > prev.pounces) {
            PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_POUNCE_LEAP, cat.getId(),
                    CinematicEventType.ANIM_POUNCE_LEAP.defaultAccentArgb(), "", "", 1.0F, false
            ));
        }

        // 7) Happy Pet Bounce Animation
        if (timesPet > prev.timesPet) {
            PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                    CinematicEventType.ANIM_PET_BOUNCE, cat.getId(),
                    CinematicEventType.ANIM_PET_BOUNCE.defaultAccentArgb(), "", "", 1.0F, false
            ));
        }

        prev.tamed = tame;
        prev.dire = dire;
        prev.level = level;
        prev.lastShot = lastShot;
        prev.pounces = pounces;
        prev.timesPet = timesPet;
        prev.apothecatRarity = apothecatRarity;
        prev.reloading = reloading;
        prev.gunAmmo = gunAmmo;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        TalentedCat attacker = resolveAttackerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (attacker == null || !attacker.isTame()) return;

        float dmg = com.kittytalents.util.HurtTiming.healthLoss(event);
        if (dmg <= 0.5F) return;

        boolean gunAttack = attacker.hasEquippedGun() && (attacker.tickCount - attacker.getLastShotTick()) <= 5;
        boolean pounceAttack = !attacker.onGround() || (attacker.getDeltaMovement().y < -0.15D && attacker.getTalentLevel(Talents.POUNCE_STRIKE) > 0);
        boolean arcaneAttack = attacker.isDireAwakened() || !readApothecatRarity(attacker).isEmpty();
        boolean lethal = dmg >= victim.getHealth();
        boolean critLike = lethal
                || dmg >= 14.0F
                || (attacker.getTalentLevel(Talents.CRITICAL_CLAWS) > 0 && dmg >= 10.0F)
                || (attacker.getTalentLevel(Talents.CATNIP_CATASTROPHE) > 0 && dmg >= 10.0F)
                || pounceAttack;

        // Procedural strike animation pulse (clients with animations OFF ignore it)
        CinematicEventType animType = gunAttack
                ? CinematicEventType.ANIM_GUN_RECOIL
                : (pounceAttack ? CinematicEventType.ANIM_POUNCE_LEAP : CinematicEventType.ANIM_CLAW_LUNGE);
        PacketHandler.sendNear(attacker, 32.0D, new PacketCinematicEvent(
                animType, attacker.getId(), animType.defaultAccentArgb(), "", "", Math.min(2.0F, dmg / 10.0F), false
        ));

        // Attack Impact Frame packet (client checks its live ImpactTriggerMode + spacing cooldown!)
        CinematicEventType impactType;
        int accent;
        if (gunAttack) {
            impactType = CinematicEventType.IMPACT_GUN;
            accent = 0xFFFACC15;
        } else if (pounceAttack) {
            impactType = CinematicEventType.IMPACT_POUNCE;
            accent = 0xFF38BDF8;
        } else if (arcaneAttack) {
            impactType = CinematicEventType.IMPACT_ARCANE;
            String rar = readApothecatRarity(attacker);
            accent = rar.isEmpty() ? 0xFFA855F7 : rarityColor(rar);
        } else {
            impactType = CinematicEventType.IMPACT_CLAW;
            accent = 0xFFEF4444;
        }

        PacketHandler.sendNear(victim, 32.0D, new PacketCinematicEvent(
                impactType, attacker.getId(), accent, "", "", dmg, critLike
        ));
    }

    /**
     * Nine Lives revive. Called from {@link TalentedCat#hurt} at the moment the talent saves the cat: that revive
     * happens before vanilla death handling, so no LivingDeathEvent is ever posted for it.
     */
    public static void onNineLivesRevive(TalentedCat cat) {
        if (cat.level().isClientSide) return;
        PacketHandler.sendNear(cat, 28.0D, new PacketCinematicEvent(
                CinematicEventType.NINE_LIVES_CLUTCH,
                cat.getId(),
                0xFFFACC15,
                "NINE LIVES",
                cat.getDisplayName().getString() + " defied death!",
                1.4F,
                true
        ));
    }

    /** A promoted Healer's Guardian revive saved its owner. Credits the cat that actually did it. */
    public static void onOwnerSaved(TalentedCat savior, ServerPlayer owner) {
        PacketHandler.sendNear(owner, 28.0D, new PacketCinematicEvent(
                CinematicEventType.NINE_LIVES_CLUTCH,
                savior.getId(),
                0xFFFACC15,
                "GUARDIAN",
                savior.getDisplayName().getString() + " saved your life!",
                1.5F,
                true
        ));
    }

    /**
     * Catches Boss Finishers (uncanceled death), and cats whose death another mod cancels. Nine Lives and the
     * Guardian revive call {@link #onNineLivesRevive} / {@link #onOwnerSaved} directly.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        // Canceled death (by another mod) -> treat as a revive clutch for the cat.
        if (event.isCanceled()) {
            if (victim instanceof TalentedCat cat && cat.isTame()
                    && (cat.getTalentLevel(Talents.NINE_LIVES) > 0 || !readApothecatRarity(cat).isEmpty())) {
                PacketHandler.sendNear(cat, 28.0D, new PacketCinematicEvent(
                        CinematicEventType.NINE_LIVES_CLUTCH,
                        cat.getId(),
                        0xFFFACC15,
                        "NINE LIVES",
                        cat.getDisplayName().getString() + " defied death!",
                        1.4F,
                        true
                ));
            }
            return;
        }

        // Uncanceled death -> Boss Finisher cutscene if killed by an owned TalentedCat!
        TalentedCat killer = resolveAttackerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (killer == null || !killer.isTame()) return;

        if (isMajorBoss(victim)) {
            PacketHandler.sendNear(victim, 48.0D, new PacketCinematicEvent(
                    CinematicEventType.BOSS_FINISHER,
                    killer.getId(),
                    0xFFEF4444,
                    "BOSS VANQUISHED",
                    killer.getDisplayName().getString() + " felled " + victim.getDisplayName().getString(),
                    1.6F,
                    true
            ));
        }
    }

    public static boolean isMajorBoss(LivingEntity entity) {
        if (entity instanceof EnderDragon || entity instanceof WitherBoss
                || entity instanceof ElderGuardian || entity instanceof Warden) {
            return true;
        }
        if (entity.getType().is(FORGE_BOSSES)) return true;
        return entity.getMaxHealth() >= 100.0F;
    }

    /** The highest milestone passed on the way from one level to another (a boss can give several at once), or 0. */
    public static int highestMilestone(int from, int to) {
        int best = 0;
        for (int m : new int[]{10, 20, 30, 50, 100}) if (from < m && m <= to) best = m;
        return best;
    }

    private static TalentedCat resolveAttackerCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat cat) return cat;
        if (direct instanceof TalentedCat cat) return cat;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof TalentedCat cat) return cat;
        return null;
    }

    private static CompoundTag peekApothecatTag(TalentedCat cat) {
        CompoundTag root = com.kittytalents.loader.Attachments.persistentData(cat);
        if (!root.contains(COMPAT_ROOT_TAG)) return null;
        CompoundTag compat = root.getCompound(COMPAT_ROOT_TAG);
        if (!compat.contains(APOTHECAT_KEY)) return null;
        return compat.getCompound(APOTHECAT_KEY);
    }

    private static String readApothecatRarity(TalentedCat cat) {
        CompoundTag tag = peekApothecatTag(cat);
        if (tag == null) return "";
        String tier = tag.getString("tier");
        if (tier.isEmpty()) tier = tag.getString("rarityName");
        if (tier.isEmpty()) return "";
        String up = tier.toUpperCase(Locale.ROOT);
        if (up.contains("ANCIENT")) return "ANCIENT";
        if (up.contains("MYTHIC")) return "MYTHIC";
        if (up.contains("EPIC")) return "EPIC";
        if (up.contains("RARE")) return "RARE";
        if (up.contains("UNCOMMON")) return "UNCOMMON";
        if (up.contains("COMMON")) return "COMMON";
        return "";
    }

    private static String readApothecatArchetype(TalentedCat cat) {
        CompoundTag tag = peekApothecatTag(cat);
        if (tag == null) return "";
        String arch = tag.getString("archetype");
        if (arch.isEmpty()) return "";
        return Character.toUpperCase(arch.charAt(0)) + arch.substring(1).toLowerCase(Locale.ROOT);
    }

    private static int rarityRank(String rarity) {
        return switch (rarity) {
            case "COMMON" -> 1;
            case "UNCOMMON" -> 2;
            case "RARE" -> 3;
            case "EPIC" -> 4;
            case "MYTHIC" -> 5;
            case "ANCIENT" -> 6;
            default -> 0;
        };
    }

    private static int rarityColor(String rarity) {
        return switch (rarity) {
            case "UNCOMMON" -> 0xFF4ADE80;
            case "RARE" -> 0xFF38BDF8;
            case "EPIC" -> 0xFFC084FC;
            case "MYTHIC" -> 0xFFFF8000;
            case "ANCIENT" -> 0xFFFDE047;
            default -> 0xFFE5E7EB;
        };
    }

    private static final class CatSnapshot {
        boolean tamed;
        boolean dire;
        int level;
        int lastShot;
        int pounces;
        int timesPet;
        String apothecatRarity;
        boolean reloading;
        int gunAmmo;

        CatSnapshot(boolean tamed, boolean dire, int level, int lastShot, int pounces, int timesPet,
                    String apothecatRarity, boolean reloading, int gunAmmo) {
            this.tamed = tamed;
            this.dire = dire;
            this.level = level;
            this.lastShot = lastShot;
            this.pounces = pounces;
            this.timesPet = timesPet;
            this.apothecatRarity = apothecatRarity;
            this.reloading = reloading;
            this.gunAmmo = gunAmmo;
        }
    }
}
