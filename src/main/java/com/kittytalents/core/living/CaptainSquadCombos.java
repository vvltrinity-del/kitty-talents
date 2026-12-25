package com.kittytalents.core.living;

import com.kittytalents.ai.CatTargeting;
import com.kittytalents.cinematics.CinematicTriggers;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import com.kittytalents.loader.neoforge.common.NeoForge;
import com.kittytalents.loader.neoforge.event.entity.EntityLeaveLevelEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingDeathEvent;
import com.kittytalents.loader.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.kittytalents.loader.bus.api.EventPriority;
import com.kittytalents.loader.bus.api.SubscribeEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kitty Talents 6.0 Captain Squad Combos & Tactical Focus-Fire:
 * When a Captain cat engages a Boss, elite foe (max HP >= 40), or any hostile while rallying,
 * it marks the target for Focus-Fire (10s Glowing + golden-crimson target ring + 15s Captain cooldown),
 * calls nearby combat-ready squad cats within 24 blocks onto the target, and grants +20% synchronized
 * combo damage to all squad strikes against the marked enemy!
 */
public final class CaptainSquadCombos {
    public static final double RALLY_RADIUS = 24.0D;
    public static final float FOCUS_FIRE_BONUS = 0.20F;
    public static final long MARK_DURATION_TICKS = 200L;
    public static final long CAPTAIN_COOLDOWN_TICKS = 300L;
    public static final float ELITE_HEALTH_THRESHOLD = 40.0F;

    private static final Map<UUID, FocusMark> MARKED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CAPTAIN_COOLDOWN = new ConcurrentHashMap<>();

    private CaptainSquadCombos() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(CaptainSquadCombos.class);
    }

    /** Forgets all marks and cooldowns: when the server stops (they must not leak into the next world), and in GameTests. */
    public static void clearAll() {
        MARKED.clear();
        CAPTAIN_COOLDOWN.clear();
    }

    public static boolean isMarkedFor(TalentedCat cat, LivingEntity target) {
        if (cat == null || target == null || cat.getOwnerUUID() == null) return false;
        FocusMark mark = MARKED.get(target.getUUID());
        if (mark == null) return false;
        long now = target.level().getGameTime();
        if (now > mark.expiresAtTick) {
            MARKED.remove(target.getUUID(), mark);
            return false;
        }
        return mark.ownerUuid.equals(cat.getOwnerUUID()) || cat.isTrusted(mark.ownerUuid);
    }

    /**
     * Marks {@code target} for Focus-Fire from {@code captain}'s squad, rallying nearby standing combat cats.
     * Returns the number of cats locked onto the target (0 if cooldown active or ineligible).
     */
    public static int tryMarkTarget(TalentedCat captain, LivingEntity target) {
        if (captain == null || target == null || captain.level().isClientSide) return 0;
        if (!captain.isAlive() || !captain.isTame() || !captain.isCaptain() || captain.isIncapacitated()) return 0;
        if (!target.isAlive() || CatTargeting.isFriendly(captain, target)) return 0;
        // Never mark players: Glowing is a shared flag, so every player would see them through walls.
        if (target instanceof Player) return 0;
        UUID ownerUuid = captain.getOwnerUUID();
        if (ownerUuid == null) return 0;

        long now = captain.level().getGameTime();
        Long nextAllowed = CAPTAIN_COOLDOWN.get(captain.getUUID());
        if (nextAllowed != null && now < nextAllowed) {
            return 0;
        }

        CAPTAIN_COOLDOWN.put(captain.getUUID(), now + CAPTAIN_COOLDOWN_TICKS);
        MARKED.put(target.getUUID(), new FocusMark(ownerUuid, captain.getUUID(), now + MARK_DURATION_TICKS));

        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) MARK_DURATION_TICKS, 0, false, false, true));

        int rallied = 1;
        List<TalentedCat> squad = captain.level().getEntitiesOfClass(
                TalentedCat.class,
                captain.getBoundingBox().inflate(RALLY_RADIUS),
                ally -> ally != captain
                        && ally.isAlive()
                        && ally.isTame()
                        && !ally.isOrderedToSit()
                        && !ally.isIncapacitated()
                        && !ally.isTwined()
                        && !ally.isRetreating()
                        && (ownerUuid.equals(ally.getOwnerUUID()) || ally.isTrusted(ownerUuid))
                        && ally.getCatMode().targetPolicy() != CatMode.TargetPolicy.NONE
        );

        for (TalentedCat ally : squad) {
            if (!CatTargeting.canHarm(ally, target)) continue;
            // Respect wall-safety: only rally allies that can see the target or are within 12 blocks of it, so idle
            // cats are not sent at a mob sealed behind a wall.
            if (ally.getSensing().hasLineOfSight(target) || ally.distanceToSqr(target) <= 144.0D) {
                ally.setTarget(target);
                rallied++;
            }
        }

        if (captain.level() instanceof ServerLevel serverLevel) {
            spawnTargetRing(serverLevel, target);
        }
        captain.playSound(SoundEvents.BELL_BLOCK, 0.75F, 1.35F);
        CinematicTriggers.onCaptainFocusFire(captain, target, rallied);

        if (MARKED.size() > 256) {
            MARKED.entrySet().removeIf(e -> now > e.getValue().expiresAtTick);
        }
        if (CAPTAIN_COOLDOWN.size() > 512) {
            CAPTAIN_COOLDOWN.entrySet().removeIf(e -> now >= e.getValue());
        }
        return rallied;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        if (event.isCanceled()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !com.kittytalents.util.HurtTiming.lands(event)) return;

        TalentedCat attacker = resolveAttackerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (attacker == null || !attacker.isTame()) return;

        // Captain automatically calls Focus-Fire on high-value enemies (elites, bosses, or while rallying)
        if (attacker.isCaptain() && !isMarkedFor(attacker, victim)) {
            // While rallying, only hostile mobs count; passive prey (chickens, rabbits) is never marked.
            boolean highValue = victim.getMaxHealth() >= ELITE_HEALTH_THRESHOLD
                    || CinematicTriggers.isMajorBoss(victim)
                    || (CaptainRally.boostsCat(attacker) && victim instanceof Enemy);
            if (highValue) {
                tryMarkTarget(attacker, victim);
            }
        }

        // Any squad cat hitting a Focus-Fire marked target deals +20% synchronized combo damage!
        if (isMarkedFor(attacker, victim)) {
            event.setAmount(event.getAmount() * (1.0F + FOCUS_FIRE_BONUS));
            if (victim.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(),
                        4, 0.25D, 0.2D, 0.25D, 0.08D);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide) {
            MARKED.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide) {
            UUID id = event.getEntity().getUUID();
            MARKED.remove(id);
            CAPTAIN_COOLDOWN.remove(id);
        }
    }

    private static void spawnTargetRing(ServerLevel level, LivingEntity target) {
        double cx = target.getX();
        double cy = target.getY() + target.getBbHeight() + 0.35D;
        double cz = target.getZ();
        double rad = Math.max(0.65D, target.getBbWidth() * 0.75D);
        for (int i = 0; i < 12; i++) {
            double ang = (i / 12.0D) * Math.PI * 2.0D;
            double px = cx + Math.cos(ang) * rad;
            double pz = cz + Math.sin(ang) * rad;
            level.sendParticles((i % 2 == 0) ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    px, cy, pz, 1, 0.0D, 0.02D, 0.0D, 0.01D);
        }
    }

    private static TalentedCat resolveAttackerCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat cat) return cat;
        if (direct instanceof TalentedCat cat) return cat;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof TalentedCat cat) return cat;
        return null;
    }

    private record FocusMark(UUID ownerUuid, UUID captainUuid, long expiresAtTick) {}
}
