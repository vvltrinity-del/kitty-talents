package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.cinematics.CinematicTriggers;
import com.kittytalents.combat.FelineCombatEngine;
import com.kittytalents.combat.FelineStatusEffects;
import com.kittytalents.combat.RolePromotions;
import com.kittytalents.core.CatRecovery;
import com.kittytalents.core.VanillaRevert;
import com.kittytalents.core.living.CaptainSquadCombos;
import com.kittytalents.platform.event.EntityJoinLevelEvent;
import com.kittytalents.platform.event.EventList;
import com.kittytalents.platform.event.KTEvents;
import com.kittytalents.platform.event.LivingAttackEvent;
import com.kittytalents.platform.event.LivingDeathEvent;
import com.kittytalents.platform.event.LivingDropsEvent;
import com.kittytalents.platform.event.LivingEvent;
import com.kittytalents.platform.event.LivingFallEvent;
import com.kittytalents.platform.event.LivingKnockBackEvent;
import com.kittytalents.platform.event.TickEvent;
import com.kittytalents.talent.effect.TalentEngine;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Connects NeoForge's game events to the mod's handlers. The hurt and damage events come from the two damage mixins
 * ({@link com.kittytalents.platform.event.DamageHooks}); NeoForge has no event at those points.
 */
public final class NeoForgeHooks {
    private NeoForgeHooks() {}

    public static void init() {
        handlers();
        IEventBus bus = NeoForge.EVENT_BUS;
        living(bus);
        world(bus);
        players(bus);
    }

    /** Which handler listens to which of the mod's own events, and in what order. */
    private static void handlers() {
        KTEvents.LIVING_ATTACK.addCancellable(EventList.HIGHEST, FelineCombatEngine::onLivingAttack);
        KTEvents.LIVING_FALL.addCancellable(FelineCombatEngine::onLivingFall);
        KTEvents.LIVING_FALL.addListener(TalentEngine::onOwnerFall);
        KTEvents.LIVING_HURT.addListener(FelineCombatEngine::onLivingHurt);
        KTEvents.LIVING_HURT.addListener(EventList.LOW, RolePromotions::onHurt);
        KTEvents.LIVING_HURT.addListener(EventList.LOW, TalentEngine::onOwnerHurt);
        KTEvents.LIVING_DAMAGE.addListener(NekoNightManager::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(ForgeEvents::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(CinematicTriggers::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(EventList.LOWEST, FelineCombatEngine::onLivingDamage);
        KTEvents.LIVING_HURT.addListener(CaptainSquadCombos::onLivingHurt);
        KTEvents.LIVING_KNOCKBACK.addCancellable(RolePromotions::onKnockback);
        KTEvents.LIVING_DEATH.addCancellable(EventList.HIGH, RolePromotions::onDeath);
        KTEvents.LIVING_DEATH.addListener(FelineStatusEffects::onLivingDeath);
        KTEvents.LIVING_DEATH.addListener(TalentEngine::onDeath);
        KTEvents.LIVING_DEATH.addListener(ForgeEvents::onPlayerDeath);
        KTEvents.LIVING_DEATH.addListener(CinematicTriggers::onLivingDeath);
        KTEvents.LIVING_DEATH.addListener(CaptainSquadCombos::onEntityDeath);
        KTEvents.LIVING_DROPS.addListener(TalentEngine::onDrops);
        KTEvents.LIVING_DROPS.addListener(ForgeEvents::onLivingDrops);
        KTEvents.LIVING_TICK.addListener(FelineCombatEngine::onLivingTick);
        KTEvents.LIVING_TICK.addListener(FelineStatusEffects::onLivingTick);
        KTEvents.LIVING_TICK.addListener(CinematicTriggers::onCatTick);
        KTEvents.ENTITY_JOIN.addCancellable(EventList.HIGHEST, CatRecovery::onJoin);
        KTEvents.ENTITY_JOIN.addListener(FelineStatusEffects::onEntityJoinLevel);
        KTEvents.ENTITY_JOIN.addListener(VanillaRevert::onJoin);
        KTEvents.ENTITY_JOIN.addListener(NekoNightManager::onEntityJoinLevel);
    }

    private static void living(IEventBus bus) {
        bus.addListener(LivingIncomingDamageEvent.class, e -> {
            if (KTEvents.LIVING_ATTACK.post(new LivingAttackEvent(e.getEntity(), e.getSource(), e.getAmount()))) e.setCanceled(true);
        });
        bus.addListener(net.neoforged.neoforge.event.entity.living.LivingFallEvent.class, e -> {
            LivingFallEvent fall = new LivingFallEvent(e.getEntity(), e.getDistance(), e.getDamageMultiplier());
            if (KTEvents.LIVING_FALL.post(fall)) {
                e.setCanceled(true);
                return;
            }
            e.setDistance(fall.getDistance());
            e.setDamageMultiplier(fall.getDamageMultiplier());
        });
        bus.addListener(net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent.class, e -> {
            LivingKnockBackEvent push = new LivingKnockBackEvent(e.getEntity(), e.getStrength(), e.getRatioX(), e.getRatioZ());
            if (KTEvents.LIVING_KNOCKBACK.post(push)) e.setCanceled(true);
            else e.setStrength((float) push.getStrength());
        });
        bus.addListener(net.neoforged.neoforge.event.entity.living.LivingDeathEvent.class, e -> {
            if (KTEvents.LIVING_DEATH.post(new LivingDeathEvent(e.getEntity(), e.getSource()))) e.setCanceled(true);
        });
        bus.addListener(net.neoforged.neoforge.event.entity.living.LivingDropsEvent.class, e -> {
            if (KTEvents.LIVING_DROPS.post(new LivingDropsEvent(e.getEntity(), e.getSource(), e.getDrops()))) e.setCanceled(true);
        });
        bus.addListener(EntityTickEvent.Pre.class, e -> {
            if (e.getEntity() instanceof LivingEntity living) KTEvents.LIVING_TICK.post(new LivingEvent.LivingTickEvent(living));
        });
        bus.addListener(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class, e -> {
            if (e.getLevel() instanceof ServerLevel
                    && KTEvents.ENTITY_JOIN.post(new EntityJoinLevelEvent(e.getEntity(), e.getLevel(), e.loadedFromDisk()))) e.setCanceled(true);
        });
        bus.addListener(EntityLeaveLevelEvent.class, e -> {
            if (!(e.getLevel() instanceof ServerLevel level)) return;
            CinematicTriggers.onEntityLeave(e.getEntity(), level);
            CaptainSquadCombos.onEntityLeave(e.getEntity(), level);
        });
    }

    private static void world(IEventBus bus) {
        bus.addListener(ServerTickEvent.Post.class, e -> {
            var post = new TickEvent.ServerTickEvent.Post(e.getServer());
            VanillaRevert.onServerTick(post);
            TalentEngine.onServerTick(post);
            com.kittytalents.network.PacketConductCat.Pending.onServerTick(post);
        });
        bus.addListener(LevelTickEvent.Post.class, e -> {
            if (e.getLevel() instanceof ServerLevel level) NekoNightManager.onLevelTick(new TickEvent.LevelTickEvent.Post(level));
        });
        bus.addListener(AddServerReloadListenersEvent.class, e -> {
            e.addListener(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "skins"), new com.kittytalents.skin.CatSkins.Loader());
            e.addListener(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "tuning"), new com.kittytalents.core.tuning.Tuning.Loader());
        });
        bus.addListener(OnDatapackSyncEvent.class, e -> { // one player joins, or (no player) everyone after /reload
            e.getRelevantPlayers().forEach(ForgeEvents::onDatapackSync);
            if (e.getPlayer() == null) ForgeEvents.onDatapackReloaded(e.getPlayerList().getServer());
        });
        bus.addListener(RegisterCommandsEvent.class, e -> ForgeEvents.onCommandsRegister(e.getDispatcher()));
        bus.addListener(LevelEvent.Save.class, e -> {
            if (e.getLevel() instanceof ServerLevel level) CatRecovery.onLevelSave(level);
        });
        bus.addListener(ServerStoppingEvent.class, e -> VanillaRevert.onServerStopping());
        bus.addListener(ServerStoppedEvent.class, e -> ForgeEvents.onServerStopped());
    }

    private static void players(IEventBus bus) {
        bus.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onPlayerTick(new TickEvent.PlayerTickEvent.Post(p));
        });
        bus.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onPlayerLogin(p);
        });
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onPlayerLogout(p);
        });
        bus.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onPlayerRespawn(p, e.isEndConquered());
        });
        bus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            ForgeEvents.onPlayerChangeDim(p);
            var server = p.level().getServer();
            ServerLevel from = server.getLevel(e.getFrom()), to = server.getLevel(e.getTo());
            if (from != null && to != null) ForgeEvents.onPlayerChangedDimension(p, from, to);
        });
        bus.addListener(PlayerEvent.StartTracking.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onStartTracking(e.getTarget(), p);
        });
        bus.addListener(PlayerWakeUpEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) ForgeEvents.onPlayerWakeUp(p, e.wakeImmediately(), e.updateLevel());
        });
        // Last, and only if no other mod (a claim, say) refused the break: refused grass dropped catnip again and again.
        bus.addListener(EventPriority.LOWEST, false, BreakBlockEvent.class, e -> {
            if (e.getLevel() instanceof ServerLevel level) ForgeEvents.onBlockBreak(level, e.getPlayer(), e.getPos(), e.getState());
        });
        bus.addListener(PlayerInteractEvent.RightClickItem.class, e -> {
            if (!ForgeEvents.asleepInTwine(e.getEntity())) return;
            e.setCancellationResult(InteractionResult.FAIL);
            e.setCanceled(true);
        });
        bus.addListener(PlayerInteractEvent.RightClickBlock.class, e -> {
            if (!ForgeEvents.asleepInTwine(e.getEntity())) return;
            e.setCancellationResult(InteractionResult.FAIL);
            e.setCanceled(true);
        });
        bus.addListener(PlayerInteractEvent.LeftClickBlock.class, e -> {
            if (ForgeEvents.asleepInTwine(e.getEntity())) e.setCanceled(true);
        });
        bus.addListener(PlayerInteractEvent.EntityInteract.class, e -> {
            if (e.getEntity().isSpectator()) return;
            InteractionResult result = ForgeEvents.onEntityInteract(e.getEntity(), e.getTarget(), e.getHand());
            if (result == InteractionResult.PASS) return;
            e.setCancellationResult(result);
            e.setCanceled(true);
        });
    }
}
