package com.kittytalents;

import com.kittytalents.combat.FelineCombatEngine;
import com.kittytalents.combat.FelineStatusEffects;
import com.kittytalents.combat.RolePromotions;
import com.kittytalents.config.KittyTalentsConfig;
import com.kittytalents.core.VanillaRevert;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.event.ForgeEvents;
import com.kittytalents.event.NekoNightManager;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.platform.Attachments;
import com.kittytalents.platform.FabricHooks;
import com.kittytalents.platform.event.EventList;
import com.kittytalents.platform.event.KTEvents;
import com.kittytalents.platform.event.TickEvent;
import com.kittytalents.registry.*;
import com.kittytalents.talent.effect.TalentEngine;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

public final class KittyTalents implements ModInitializer {
    public static final String MODID = "kittytalents";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Override
    public void onInitialize() {
        // Same order Forge registers in: blocks before items, items before block entities and menus.
        ModSounds.SOUND_EVENTS.register();
        ModBlocks.BLOCKS.register();
        ModEntities.ENTITIES.register();
        ModItems.ITEMS.register();
        ModBlockEntities.BLOCK_ENTITIES.register();
        ModMenus.MENUS.register();
        ModRecipes.TYPES.register();
        ModRecipes.SERIALIZERS.register();
        ModCreativeTabs.CREATIVE_MODE_TABS.register();
        ModGameRules.GAME_RULES.register();
        Attachments.init();

        KittyTalentsConfig.COMMON_SPEC.load("kittytalents-common.toml");

        FabricDefaultAttributeRegistry.register(ModEntities.TALENTED_CAT.get(), TalentedCat.createAttributes());
        SpawnPlacements.register(ModEntities.TALENTED_CAT.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules);
        registerSpawns();

        PacketHandler.init();
        FabricHooks.init();
        registerEvents();

        com.kittytalents.compat.tacz.TacZCompat.isLoaded();
        com.kittytalents.compat.curios.CuriosCompat.init();
        // Game test servers only (-Dfabric-api.gametest): the stand-in addon, a deterministic world, and the tests.
        if (com.kittytalents.test.FabricGameTestRegistration.enabled()) {
            com.kittytalents.test.TestAddon.register();
            com.kittytalents.test.GameTestWorldSetup.init();
            com.kittytalents.test.FabricGameTestRegistration.registerFunctions();
        }
        LOGGER.info("Kitty Talents initialized successfully!");
    }

    /** Wild Talented Cats: jungles, and the village biomes (the Forge build's biome modifiers). */
    private static void registerSpawns() {
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), MobCategory.CREATURE,
                ModEntities.TALENTED_CAT.get(), 16, 1, 3);
        List<ResourceKey<Biome>> village = List.of("plains", "sunflower_plains", "meadow", "savanna", "taiga", "forest",
                        "flower_forest", "birch_forest", "old_growth_birch_forest", "dark_forest").stream()
                .map(n -> ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(n))).toList();
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(village), MobCategory.CREATURE,
                ModEntities.TALENTED_CAT.get(), 12, 1, 2);
    }

    private static void registerEvents() {
        // ---- combat, talents, statuses (mixins fire these)
        KTEvents.LIVING_ATTACK.addCancellable(EventList.HIGHEST, FelineCombatEngine::onLivingAttack);
        KTEvents.LIVING_FALL.addCancellable(FelineCombatEngine::onLivingFall);
        KTEvents.LIVING_FALL.addListener(TalentEngine::onOwnerFall);
        KTEvents.LIVING_HURT.addListener(FelineCombatEngine::onLivingHurt);
        KTEvents.LIVING_HURT.addListener(EventList.LOW, RolePromotions::onHurt);
        KTEvents.LIVING_HURT.addListener(EventList.LOW, TalentEngine::onOwnerHurt);
        KTEvents.LIVING_DAMAGE.addListener(NekoNightManager::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(ForgeEvents::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(com.kittytalents.cinematics.CinematicTriggers::onLivingDamage);
        KTEvents.LIVING_DAMAGE.addListener(EventList.LOWEST, FelineCombatEngine::onLivingDamage);
        KTEvents.LIVING_HURT.addListener(com.kittytalents.core.living.CaptainSquadCombos::onLivingHurt);
        KTEvents.LIVING_KNOCKBACK.addCancellable(RolePromotions::onKnockback);
        KTEvents.LIVING_DEATH.addCancellable(EventList.HIGH, RolePromotions::onDeath);
        KTEvents.LIVING_DEATH.addListener(FelineStatusEffects::onLivingDeath);
        KTEvents.LIVING_DEATH.addListener(TalentEngine::onDeath);
        KTEvents.LIVING_DEATH.addListener(ForgeEvents::onPlayerDeath);
        KTEvents.LIVING_DEATH.addListener(com.kittytalents.cinematics.CinematicTriggers::onLivingDeath);
        KTEvents.LIVING_DEATH.addListener(com.kittytalents.core.living.CaptainSquadCombos::onEntityDeath);
        KTEvents.LIVING_DROPS.addListener(TalentEngine::onDrops);
        KTEvents.LIVING_DROPS.addListener(ForgeEvents::onLivingDrops);
        KTEvents.LIVING_TICK.addListener(FelineCombatEngine::onLivingTick);
        KTEvents.LIVING_TICK.addListener(FelineStatusEffects::onLivingTick);
        KTEvents.LIVING_TICK.addListener(com.kittytalents.cinematics.CinematicTriggers::onCatTick);
        KTEvents.ENTITY_JOIN.addListener(EventList.HIGHEST, com.kittytalents.core.CatRecovery::onJoin);
        KTEvents.ENTITY_JOIN.addListener(FelineStatusEffects::onEntityJoinLevel);
        KTEvents.ENTITY_JOIN.addListener(VanillaRevert::onJoin);
        KTEvents.ENTITY_JOIN.addListener(NekoNightManager::onEntityJoinLevel);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            com.kittytalents.cinematics.CinematicTriggers.onEntityLeave(entity, level);
            com.kittytalents.core.living.CaptainSquadCombos.onEntityLeave(entity, level);
        });

        // ---- ticks
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var post = new TickEvent.ServerTickEvent.Post(server);
            VanillaRevert.onServerTick(post);
            TalentEngine.onServerTick(post);
            com.kittytalents.network.PacketConductCat.Pending.onServerTick(post);
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
                ForgeEvents.onPlayerTick(new TickEvent.PlayerTickEvent.Post(p));
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> NekoNightManager.onLevelTick(new TickEvent.LevelTickEvent.Post(level)));

        // ---- server lifecycle, data packs, commands
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
                Identifier.fromNamespaceAndPath(MODID, "skins"), new com.kittytalents.skin.CatSkins.Loader());
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
                Identifier.fromNamespaceAndPath(MODID, "tuning"), new com.kittytalents.core.tuning.Tuning.Loader());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> ForgeEvents.onDatapackSync(player));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) ForgeEvents.onDatapackReloaded(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> VanillaRevert.onServerStopping());
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> com.kittytalents.core.CatRecovery.onServerSave(server));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ForgeEvents.onServerStopped());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, level) -> {
            if (be instanceof com.kittytalents.block.KittyHabitatBlockEntity) {
                com.kittytalents.core.living.HabitatModifiers.loaded(level, be.getBlockPos());
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, level) -> {
            if (be instanceof com.kittytalents.block.KittyHabitatBlockEntity) {
                com.kittytalents.core.living.HabitatModifiers.unloaded(level, be.getBlockPos());
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> ForgeEvents.onCommandsRegister(dispatcher));

        // ---- players
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ForgeEvents.onPlayerLogin(handler.getPlayer()));
        // LEAVE: on the server thread and before the player is saved. DISCONNECT can come from the network thread.
        ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> ForgeEvents.onPlayerRespawn(player, alive));
        ServerPlayerEvents.LEAVE.register(ForgeEvents::onPlayerLogout);
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> {
            ForgeEvents.onPlayerChangeDim(player);
            ForgeEvents.onPlayerChangedDimension(player, from, to);
        });
        EntityTrackingEvents.START_TRACKING.register(ForgeEvents::onStartTracking);
        // Waking up: ServerPlayerMixin#kt$wakeUp (it needs stopSleepInBed's arguments, which STOP_SLEEPING lacks).
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> ForgeEvents.onBlockBreak(level, player, pos, state));
        UseItemCallback.EVENT.register((player, level, hand) -> ForgeEvents.asleepInTwine(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> ForgeEvents.asleepInTwine(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> ForgeEvents.asleepInTwine(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                hit == null || player.isSpectator() ? InteractionResult.PASS : ForgeEvents.onEntityInteract(player, entity, hand));
    }
}
