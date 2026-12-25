package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.CatBreedingManager;
import com.kittytalents.entity.ProductionTier;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the "Neko Night" gameplay world event.
 * During Neko Night:
 * 1. Night transition has a chance to trigger Neko Night (higher on full moon).
 * 2. Hostile monsters are buffed with Strength, Speed, and Resistance.
 * 3. Wild cats have a 25% chance to spawn as Nekomata and a 35% chance to spawn with elevated Production Tiers.
 * 4. Chat alerts and mystical sound cues are broadcast.
 * 5. Full manual controls available via /kittytalents nekonight start/stop/status.
 */
@Mod.EventBusSubscriber(modid = KittyTalents.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class NekoNightManager {

    private static final Set<ResourceKey<Level>> ACTIVE_DIMENSIONS = Collections.synchronizedSet(new HashSet<>());
    private static final Map<ResourceKey<Level>, Long> LAST_CHECKED_DAY = new ConcurrentHashMap<>();
    /** Day time each active Neko Night started at; it ends at the first morning (23500) after that. */
    private static final Map<ResourceKey<Level>, Long> STARTED_AT = new ConcurrentHashMap<>();
    /** Marks a monster that got the Neko Night buffs, so they can be taken off again at sunrise. */
    static final String BUFF_TAG = "kittytalents_neko_night_buff";

    /** The first morning (time of day 23500) after {@code start}. */
    static long morningAfter(long start) {
        long morning = Math.floorDiv(start, 24000L) * 24000L + 23500L;
        return start < morning ? morning : morning + 24000L;
    }

    /**
     * Whether a Neko Night that started at {@code start} is over at {@code now}. It runs until the next morning, so one
     * started by command during the day (/kittytalents nekonight start) lasts through the coming night instead of ending
     * within a second. Time set backwards past the start also ends it.
     */
    public static boolean isOver(long start, long now) {
        return now < start || now >= morningAfter(start);
    }

    /**
     * Checks whether Neko Night is currently active in the given level.
     */
    public static boolean isNekoNight(@Nullable Level level) {
        if (level == null) return false;
        return ACTIVE_DIMENSIONS.contains(level.dimension());
    }

    /** Forgets every Neko Night: the static maps must not leak into the next world (singleplayer world switch). */
    public static void clearAll() {
        ACTIVE_DIMENSIONS.clear();
        LAST_CHECKED_DAY.clear();
        STARTED_AT.clear();
    }

    /**
     * Starts Neko Night for the specified ServerLevel.
     */
    public static void startNekoNight(ServerLevel level) {
        ACTIVE_DIMENSIONS.add(level.dimension());
        STARTED_AT.put(level.dimension(), level.getOverworldClockTime());

        // Broadcast announcement to all players in the level
        Component alert = Component.literal("[Neko Night] ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal("A mystical Neko Night has begun... The moon glows with feline spirit!").withStyle(ChatFormatting.YELLOW));
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(alert);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 1.0F, 1.2F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    com.kittytalents.util.CatSounds.purreow(), SoundSource.PLAYERS, 1.2F, 1.2F);
        }

        KittyTalents.LOGGER.info("Neko Night started in dimension: {}", level.dimension().identifier());
    }

    /**
     * Stops Neko Night for the specified ServerLevel.
     */
    public static void stopNekoNight(ServerLevel level) {
        STARTED_AT.remove(level.dimension());
        if (ACTIVE_DIMENSIONS.remove(level.dimension())) {
            // The buffs are 10-minute potion effects; take them off loaded monsters now (unloaded ones lose them on load).
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Monster monster) clearBuffs(monster);
            }
            Component alert = Component.literal("[Neko Night] ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                    .append(Component.literal("The morning sun rises, and the spirits of Neko Night fade away...").withStyle(ChatFormatting.AQUA));
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(alert);
            }
            KittyTalents.LOGGER.info("Neko Night stopped in dimension: {}", level.dimension().identifier());
        }
    }

    /**
     * Applies wild cat Neko Night bonus rolls:
     * - 25% chance to spawn as Nekomata (split twin tails)
     * - 35% chance to spawn with elevated Production Tier
     */
    public static void applyNekoNightBonuses(TalentedCat cat) {
        if (cat == null || cat.isTame() || !isNekoNight(cat.level())) return;

        // 25% chance for Nekomata mutation
        if (cat.getRandom().nextFloat() < 0.25F) {
            cat.setNekomata(true);
        }

        // 35% chance for elevated Production Tier
        if (cat.getRandom().nextFloat() < 0.35F) {
            ProductionTier[] elevated = new ProductionTier[] {
                    ProductionTier.IRON,
                    ProductionTier.GOLD,
                    ProductionTier.DIAMOND,
                    ProductionTier.EMERALD,
                    ProductionTier.COPPER,
                    ProductionTier.REDSTONE,
                    ProductionTier.LAPIS
            };
            ProductionTier chosen = elevated[cat.getRandom().nextInt(elevated.length)];
            cat.setProductionTier(chosen);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level().isClientSide()) return;
        if (!(event.level() instanceof ServerLevel level)) return;

        // Check once per second (every 20 ticks)
        if (level.getGameTime() % 20L != 0L) return;

        long dayTime = level.getOverworldClockTime();
        long currentDay = dayTime / 24000L;
        long timeOfDay = dayTime % 24000L;

        // Night starts around 12500 - 13000 ticks
        Long lastDay = LAST_CHECKED_DAY.get(level.dimension());
        if (lastDay == null || lastDay != currentDay) {
            if (timeOfDay >= 12500L && timeOfDay <= 13500L) {
                LAST_CHECKED_DAY.put(level.dimension(), currentDay);

                // Moon phase 0 is full moon: 35% chance on full moon, 15% on normal nights
                int moonPhase = level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, net.minecraft.world.phys.Vec3.ZERO).index();
                float triggerChance = (moonPhase == 0) ? 0.35F : 0.15F;

                if (level.getRandom().nextFloat() < triggerChance) {
                    startNekoNight(level);
                }
            }
        }

        // The morning after it started (~23500): Neko Night ends.
        if (isNekoNight(level)) {
            long start = STARTED_AT.computeIfAbsent(level.dimension(), k -> dayTime);
            if (isOver(start, dayTime)) stopNekoNight(level);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.loadedFromDisk()) {
            // A monster buffed last Neko Night that was unloaded at sunrise.
            if (event.getEntity() instanceof Monster monster && !isNekoNight(event.getLevel())) clearBuffs(monster);
            return;
        }
        Level level = event.getLevel();

        // Wild cats get their bonus rolls in TalentedCat#finalizeSpawn, not here: cats join a level again after a portal,
        // a Carrier or a Habitat.
        if (isNekoNight(level) && event.getEntity() instanceof Monster monster) {
            // Buff hostile monsters during Neko Night
            monster.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 12000, 0, false, true));
            monster.addEffect(new MobEffectInstance(MobEffects.SPEED, 12000, 0, false, true));
            monster.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 12000, 0, false, true));
            monster.addTag(BUFF_TAG);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        Level level = event.getEntity().level();

        if (!isNekoNight(level)) return;

        Entity attacker = event.getSource().getEntity();

        // (The only place for these: they used to be applied a second time in FelineCombatEngine.)
        // Hostiles deal 30% more damage during Neko Night
        if (attacker instanceof Enemy) {
            event.setAmount(event.getAmount() * 1.30F);
        }

        // Hostiles receive 20% less damage during Neko Night
        if (event.getEntity() instanceof Enemy) {
            event.setAmount(event.getAmount() * 0.80F);
        }
    }

    /** Takes the Neko Night buffs off a monster that got them; other monsters are left alone. */
    static void clearBuffs(Monster monster) {
        if (!monster.removeTag(BUFF_TAG)) return;
        monster.removeEffect(MobEffects.STRENGTH);
        monster.removeEffect(MobEffects.SPEED);
        monster.removeEffect(MobEffects.RESISTANCE);
    }
}
