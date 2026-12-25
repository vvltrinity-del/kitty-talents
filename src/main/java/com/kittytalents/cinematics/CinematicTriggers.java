package com.kittytalents.cinematics;

import com.kittytalents.ability.CatAbility;
import com.kittytalents.combat.FelineElement;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketCinematicEvent;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.talent.Talents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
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
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Watches Kitty Talents milestones, Ultimate casts, Captain Focus-Fire rallies, combat strikes, Boss Finishers,
 * and optional Apothecat Ascensions (via NBT), broadcasting cinematic packets to nearby clients.
 */
@Mod.EventBusSubscriber(modid = "kittytalents")
public final class CinematicTriggers {
    private static final TagKey<EntityType<?>> BOSSES_C =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));
    private static final TagKey<EntityType<?>> BOSSES_FORGE =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("forge", "bosses"));
    private static final Map<UUID, CatSnapshot> SNAPSHOTS = new ConcurrentHashMap<>();

    private record CatSnapshot(int level, boolean dire, boolean tame, boolean incapacitated, String apothecatRarity, int lastShotTick) {}

    private CinematicTriggers() {}

    public static void onUltimateCast(TalentedCat cat, CatAbility ability) {
        if (cat == null || ability == null || cat.level().isClientSide()) return;
        int color = elementAccentArgb(ability.getElement());
        String title = ability.getDisplayName().toUpperCase(Locale.ROOT);
        String sub = cat.getDisplayName().getString() + " - " + elementLabel(ability.getElement()) + " Ultimate";
        PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                CinematicEventType.ULTIMATE_CAST, cat.getId(), color, title, sub, 1.5F, true));
        PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                CinematicEventType.ANIM_ASCEND_LEVITATE, cat.getId(), color, "", "", 1.35F, false));
    }

    public static void onCaptainFocusFire(TalentedCat captain, LivingEntity target, int squadCount) {
        if (captain == null || target == null || captain.level().isClientSide()) return;
        String suffix = squadCount > 1 ? " (" + squadCount + " cats)" : "";
        String sub = "Captain " + captain.getDisplayName().getString()
                + " marked " + target.getDisplayName().getString() + suffix;
        PacketHandler.sendNear(captain, 32.0D, new PacketCinematicEvent(
                CinematicEventType.CAPTAIN_RALLY, captain.getId(), 0xFFF59E0B, "FOCUS FIRE", sub, 1.2F, true));
        PacketHandler.sendNear(captain, 32.0D, new PacketCinematicEvent(
                CinematicEventType.ANIM_EMOTE_SALUTE, captain.getId(), 0xFFF59E0B, "", "", 1.0F, false));
    }

    public static void onNineLivesRevive(TalentedCat cat) {
        if (cat == null || cat.level().isClientSide()) return;
        String sub = cat.getDisplayName().getString() + " defied death!";
        PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                CinematicEventType.NINE_LIVES_CLUTCH, cat.getId(), 0xFFFDE047, "NINE LIVES", sub, 1.3F, true));
    }

    public static void onOwnerSaved(TalentedCat cat, net.minecraft.server.level.ServerPlayer owner) {
        if (cat == null || owner == null || cat.level().isClientSide()) return;
        String sub = cat.getDisplayName().getString() + " saved " + owner.getDisplayName().getString() + "!";
        PacketHandler.sendNear(owner, 32.0D, new PacketCinematicEvent(
                CinematicEventType.NINE_LIVES_CLUTCH, cat.getId(), 0xFF34D399, "GUARDIAN REVIVE", sub, 1.4F, true));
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

    public static boolean isMajorBoss(LivingEntity e) {
        if (e == null) return false;
        return e instanceof EnderDragon || e instanceof WitherBoss || e instanceof Warden || e instanceof ElderGuardian
                || e.typeHolder().is(BOSSES_C) || e.typeHolder().is(BOSSES_FORGE);
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof TalentedCat cat) {
            SNAPSHOTS.remove(cat.getUUID());
        }
    }

    @SubscribeEvent
    public static void onCatTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof TalentedCat cat) || cat.level().isClientSide() || !cat.isAlive()) return;
        CatSnapshot prev = SNAPSHOTS.get(cat.getUUID());
        int level = cat.getCatLevel();
        boolean dire = cat.isDireAwakened();
        boolean tame = cat.isTame();
        boolean incap = cat.isIncapacitated();
        String rarity = apothecatRarity(cat);
        int shot = cat.getLastShotTick();

        if (prev != null) {
            if (!prev.tame && tame) {
                PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                        CinematicEventType.NEW_COMPANION, cat.getId(), 0xFFF472B6,
                        "NEW COMPANION", cat.getDisplayName().getString(), 1.0F, true));
            }
            if (!prev.dire && dire) {
                PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                        CinematicEventType.DIRE_AWAKENING, cat.getId(), 0xFFDC2626,
                        "DIRE AWAKENING", cat.getDisplayName().getString(), 1.5F, true));
                PacketHandler.sendNear(cat, 36.0D, new PacketCinematicEvent(
                        CinematicEventType.ANIM_ASCEND_LEVITATE, cat.getId(), 0xFFDC2626, "", "", 1.5F, false));
            }
            if (rarityRank(rarity) > rarityRank(prev.apothecatRarity)) {
                PacketHandler.sendNear(cat, 32.0D, new PacketCinematicEvent(
                        CinematicEventType.APOTHECAT_ASCENSION, cat.getId(), rarityColor(rarity),
                        rarity.toUpperCase(Locale.ROOT) + " ASCENSION", cat.getDisplayName().getString(), 1.4F, true));
            }
            if (prev.incapacitated && !incap && cat.getTalentLevel(Talents.NINE_LIVES) > 0) {
                PacketHandler.sendNear(cat, 28.0D, new PacketCinematicEvent(
                        CinematicEventType.NINE_LIVES_CLUTCH, cat.getId(), 0xFFFACC15,
                        "NINE LIVES", cat.getDisplayName().getString(), 1.25F, true));
            }
            int milestone = highestMilestone(prev.level, level);
            if (tame && milestone > 0) {
                PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                        CinematicEventType.LEVEL_MILESTONE, cat.getId(), 0xFF38BDF8,
                        "LEVEL " + milestone, cat.getDisplayName().getString(), 1.1F, true));
            }
            if (shot > prev.lastShotTick && cat.hasEquippedGun()) {
                PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                        CinematicEventType.ANIM_GUN_RECOIL, cat.getId(), 0xFFFACC15, "", "", 1.0F, false));
            }
        }
        SNAPSHOTS.put(cat.getUUID(), new CatSnapshot(level, dire, tame, incap, rarity, shot));
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        TalentedCat cat = resolveCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (cat == null) return;
        boolean critOrKill = event.getAmount() >= victim.getHealth() || event.getAmount() >= 12.0F;
        CinematicEventType impact = cat.hasEquippedGun() ? CinematicEventType.IMPACT_GUN : CinematicEventType.IMPACT_CLAW;
        PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                impact, cat.getId(), impact.defaultAccentArgb(), "", "", event.getAmount(), critOrKill));
        PacketHandler.sendNear(cat, 24.0D, new PacketCinematicEvent(
                cat.hasEquippedGun() ? CinematicEventType.ANIM_GUN_RECOIL : CinematicEventType.ANIM_CLAW_LUNGE,
                cat.getId(), impact.defaultAccentArgb(), "", "", event.getAmount(), false));
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !isMajorBoss(victim)) return;
        TalentedCat cat = resolveCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (cat == null) return;
        PacketHandler.sendNear(victim, 48.0D, new PacketCinematicEvent(
                CinematicEventType.BOSS_FINISHER, cat.getId(), 0xFFEF4444,
                "BOSS VANQUISHED", cat.getDisplayName().getString() + " felled " + victim.getDisplayName().getString(), 1.6F, true));
    }

    public static void clearAll() {
        SNAPSHOTS.clear();
    }

    /** The highest milestone passed on the way from one level to another (a boss can give several at once), or 0. */
    public static int highestMilestone(int from, int to) {
        int best = 0;
        for (int m : new int[]{10, 20, 30, 50, 100}) if (from < m && m <= to) best = m;
        return best;
    }

    private static TalentedCat resolveCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat c) return c;
        if (direct instanceof TalentedCat c) return c;
        if (direct instanceof Projectile p && p.getOwner() instanceof TalentedCat c) return c;
        return null;
    }

    private static String apothecatRarity(TalentedCat cat) {
        CompoundTag root = cat.getPersistentData().getCompoundOrEmpty("kittytalentscompat");
        CompoundTag ap = root.getCompoundOrEmpty("apothecat");
        return ap.getStringOr("rarity", "");
    }

    private static int rarityRank(String rarity) {
        if (rarity == null) return 0;
        return switch (rarity.toLowerCase(Locale.ROOT)) {
            case "common" -> 1;
            case "uncommon" -> 2;
            case "rare" -> 3;
            case "epic" -> 4;
            case "mythic" -> 5;
            case "ancient" -> 6;
            default -> 0;
        };
    }

    private static int rarityColor(String rarity) {
        if (rarity == null) return 0xFFFF8000;
        return switch (rarity.toLowerCase(Locale.ROOT)) {
            case "rare" -> 0xFF3B82F6;
            case "epic" -> 0xFFA855F7;
            case "mythic" -> 0xFFFF8000;
            case "ancient" -> 0xFFDC2626;
            default -> 0xFFFACC15;
        };
    }
}
