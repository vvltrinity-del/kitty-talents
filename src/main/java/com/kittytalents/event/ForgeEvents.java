package com.kittytalents.event;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.registry.ModItems;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerInteractEvent;
import com.kittytalents.loader.neoforge.event.entity.player.PlayerWakeUpEvent;
import com.kittytalents.loader.neoforge.event.level.BlockEvent;
import com.kittytalents.loader.bus.api.SubscribeEvent;

import java.util.List;

@com.kittytalents.loader.fml.common.EventBusSubscriber(modid = KittyTalents.MODID, bus = com.kittytalents.loader.fml.common.EventBusSubscriber.Bus.GAME)
public class ForgeEvents {

    @SubscribeEvent
    public static void onAddReloadListeners(com.kittytalents.loader.neoforge.event.AddReloadListenerEvent event) {
        event.addListener(new com.kittytalents.skin.CatSkins.Loader());
        event.addListener(new com.kittytalents.core.tuning.Tuning.Loader());
    }

    /** Sends the datapack skin list on join (player set) and to everyone after /reload (player null). */
    @SubscribeEvent
    public static void onDatapackSync(com.kittytalents.loader.neoforge.event.OnDatapackSyncEvent event) {
        var skins = new com.kittytalents.network.PacketSyncSkins();
        var tuning = new com.kittytalents.network.PacketSyncTuning();
        var players = event.getPlayer() != null ? java.util.List.of(event.getPlayer()) : event.getPlayerList().getPlayers();
        for (var p : players) {
            com.kittytalents.network.PacketHandler.sendToPlayer(skins, p);
            com.kittytalents.network.PacketHandler.sendToPlayer(tuning, p);
        }
        // Talent max ranks may have changed: refresh every loaded cat's synced talents and attributes.
        if (event.getPlayer() == null) {
            for (var level : event.getPlayerList().getServer().getAllLevels()) {
                for (var e : level.getAllEntities()) {
                    if (e instanceof com.kittytalents.entity.TalentedCat cat) cat.refreshAfterTuning();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onCommandsRegister(com.kittytalents.loader.neoforge.event.RegisterCommandsEvent event) {
        com.kittytalents.command.KittyTalentsCommand.register(event.getDispatcher());
    }

    private static boolean asleepInTwine(PlayerInteractEvent event) {
        return !event.getLevel().isClientSide() && com.kittytalents.entity.TwineManager.isPlayerTwined(event.getEntity().getUUID());
    }

    /** The sleeping body of a Twined player uses nothing, whatever its client sends. */
    @SubscribeEvent
    public static void onTwinedUseItem(PlayerInteractEvent.RightClickItem event) {
        if (asleepInTwine(event)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTwinedUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (asleepInTwine(event)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTwinedHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (asleepInTwine(event)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        // Cow milking with Catnip Bucket
        if ((event.getTarget() instanceof net.minecraft.world.entity.animal.Cow || event.getTarget() instanceof net.minecraft.world.entity.animal.MushroomCow) &&
                !((net.minecraft.world.entity.animal.Animal) event.getTarget()).isBaby()) {
            Player player = event.getEntity();
            ItemStack held = player.getItemInHand(event.getHand());
            if (held.is(ModItems.CATNIP_BUCKET.get())) {
                player.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
                ItemStack milk = net.minecraft.world.item.ItemUtils.createFilledResult(held, player, new ItemStack(ModItems.CATNIP_MILK_BUCKET.get()));
                player.setItemInHand(event.getHand(), milk);
                event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
                event.setCanceled(true);
                return;
            }
        }

        if (event.getTarget() instanceof Cat cat && !(cat instanceof TalentedCat)) {
            Player player = event.getEntity();
            ItemStack held = player.getItemInHand(event.getHand());

            if (held.is(ModItems.CATNIP_TREAT.get())) {
                if (cat.isTame() && cat.isOwnedBy(player)) {
                    Level level = cat.level();
                    // A cat that /kittytalents uninstall turned vanilla carries its old self: give that back, for free.
                    if (!level.isClientSide && com.kittytalents.loader.Attachments.persistentData(cat).contains(com.kittytalents.core.VanillaRevert.TAG)) {
                        com.kittytalents.core.VanillaRevert.fromVanilla(cat);
                    } else if (!level.isClientSide) {
                        TalentedCat talentedCat = ModEntities.TALENTED_CAT.get().create(level);
                        if (talentedCat != null) {
                            talentedCat.moveTo(cat.getX(), cat.getY(), cat.getZ(), cat.getYRot(), cat.getXRot());
                            talentedCat.tame(player);
                            talentedCat.setVariant(cat.getVariant());
                            talentedCat.setCatVariant(com.kittytalents.entity.CatVariant.fromVanillaCatVariant(cat.getVariant()));
                            talentedCat.setFemale(cat.getRandom().nextBoolean());
                            talentedCat.setCollarColor(cat.getCollarColor());
                            talentedCat.setHealth(cat.getHealth());
                            if (cat.hasCustomName()) {
                                talentedCat.setCustomName(cat.getCustomName());
                            }
                            talentedCat.setCatLevel(1);
                            talentedCat.setSkillPoints(talentedCat.getSkillPoints() + 1); // bonus point on top of the starting points tame() gave
                            talentedCat.rollTraitIfNone();
                            talentedCat.setAge(cat.getAge());
                            if (cat.isOrderedToSit()) {
                                talentedCat.setCatMode(com.kittytalents.entity.CatMode.DOCILE);
                                talentedCat.setOrderedToSit(true);
                            }

                            level.addFreshEntity(talentedCat);
                            cat.discard();

                            if (!player.getAbilities().instabuild) {
                                held.shrink(1);
                            }

                            level.playSound(null, talentedCat.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                            player.sendSystemMessage(Component.translatable("message.kittytalents.cat_trained", talentedCat.getName()));

                            if (level instanceof ServerLevel serverLevel) {
                                for (int i = 0; i < 12; i++) {
                                    serverLevel.sendParticles(
                                            ParticleTypes.HAPPY_VILLAGER,
                                            talentedCat.getX() + (serverLevel.random.nextDouble() - 0.5D),
                                            talentedCat.getY() + 0.5D + (serverLevel.random.nextDouble() - 0.5D),
                                            talentedCat.getZ() + (serverLevel.random.nextDouble() - 0.5D),
                                            1, 0, 0.1D, 0, 0.05D
                                    );
                                }
                            }
                        }
                    }
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                } else if (!cat.isTame()) {
                    if (!cat.level().isClientSide) {
                        player.sendSystemMessage(Component.translatable("message.kittytalents.must_tame_first"));
                    }
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                }
            }
        }
    }

    /** Persistent-data key: the day number of the owner's last morning gifts (5.1.1). */
    public static final String GIFT_DAY_KEY = "kittytalents_gift_day";

    @SubscribeEvent
    public static void onPlayerWakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (!level.isClientSide) {
            // 5.1.1 (player report): gifts only come when the night actually passed. Leaving the bed by hand
            // (updateLevel) or being woken early (wakeImmediately) used to gift too, so sleep-and-leave farmed gifts
            // without limit. The day guard keeps it to one round of gifts per morning whatever wakes the player.
            if (event.wakeImmediately() || event.updateLevel()) return;
            long day = level.getDayTime() / 24000L;
            var data = com.kittytalents.loader.Attachments.persistentData(player);
            if (data.contains(GIFT_DAY_KEY) && data.getLong(GIFT_DAY_KEY) == day) return;
            data.putLong(GIFT_DAY_KEY, day);
            List<TalentedCat> cats = level.getEntitiesOfClass(
                    TalentedCat.class,
                    player.getBoundingBox().inflate(12.0D),
                    cat -> cat.isOwnedBy(player) && !cat.isIncapacitated() && cat.getTalentLevel(Talents.MOUSER) > 0
            );

            for (TalentedCat cat : cats) {
                int mouserLevel = cat.getTalentLevel(Talents.MOUSER);
                ItemStack gift;
                int roll = level.random.nextInt(100);
                if (roll < 35) {
                    gift = new ItemStack(Items.STRING, 1 + level.random.nextInt(2));
                } else if (roll < 65) {
                    gift = new ItemStack(Items.FEATHER, 1 + level.random.nextInt(3));
                } else if (roll < 85) {
                    gift = new ItemStack(Items.RAW_COPPER, 1);
                } else if (roll < 95 && mouserLevel >= 3) {
                    gift = new ItemStack(Items.RABBIT_FOOT, 1);
                } else if (mouserLevel >= 5) {
                    gift = new ItemStack(Items.EMERALD, 1);
                } else {
                    gift = new ItemStack(Items.COOKED_COD, 1);
                }

                // Addons may redirect the gift (e.g. into a backpack); cancelled means it was delivered elsewhere.
                var reward = new com.kittytalents.api.event.CatRewardEvent(cat, gift);
                boolean taken = com.kittytalents.loader.neoforge.common.NeoForge.EVENT_BUS.post(reward).isCanceled();
                gift = reward.getReward();
                if (!taken && !gift.isEmpty()) {
                    ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY() + 0.5D, player.getZ(), gift);
                    level.addFreshEntity(itemEntity);
                }
                if (gift.isEmpty()) continue;
                player.sendSystemMessage(Component.translatable("message.kittytalents.morning_gift", cat.getName(), gift.getHoverName()));
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!event.getLevel().isClientSide() && event.getLevel() instanceof Level grassLevel) {
            if (event.getPlayer().isCreative() || !grassLevel.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) return;
            if (event.getState().is(Blocks.SHORT_GRASS) || event.getState().is(Blocks.TALL_GRASS) || event.getState().is(Blocks.FERN)) {
                if (event.getLevel().getRandom().nextFloat() < 0.15F) {
                    BlockPos pos = event.getPos();
                    ItemEntity itemEntity = new ItemEntity(
                            (Level) event.getLevel(),
                            pos.getX() + 0.5D,
                            pos.getY() + 0.5D,
                            pos.getZ() + 0.5D,
                            new ItemStack(ModItems.CATNIP.get())
                    );
                    event.getLevel().addFreshEntity(itemEntity);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Twine failsafes & dormant-body protection
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onPlayerLogin(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.kittytalents.core.StarterKit.give(sp);
            com.kittytalents.entity.TwineManager.restoreOnLogin(sp); // body flags left by a crash mid-Twine
            com.kittytalents.entity.TwineManager.broadcastBodies(sp.getServer()); // who is Twined right now
            com.kittytalents.network.PacketSyncBaseAreas.send(sp, false); // for the Base Pin's borders
        }
    }

    @SubscribeEvent
    public static void onServerStopped(com.kittytalents.loader.neoforge.event.server.ServerStoppedEvent event) {
        com.kittytalents.talent.effect.TalentEngine.clearAll();
        com.kittytalents.core.base.BaseDefense.clearAll();
        com.kittytalents.entity.TwineManager.clearAll(); // static maps must not leak into the next world
        NekoNightManager.clearAll();
        com.kittytalents.cinematics.CinematicTriggers.clearAll();
        com.kittytalents.core.living.CaptainSquadCombos.clearAll();
    }

    @SubscribeEvent
    public static void onPlayerLogout(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.kittytalents.entity.TwineManager.endForPlayer(sp, null);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangeDim(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.kittytalents.entity.TwineManager.endForPlayer(sp, "Dimension changed - untwined.");
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(com.kittytalents.loader.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.kittytalents.entity.TwineManager.endForPlayer(sp, null);
        }
        if (!event.getEntity().level().isClientSide()) {
            net.minecraft.world.damagesource.DamageSource src = event.getSource();
            TalentedCat cat = null;
            if (src.getEntity() instanceof TalentedCat c) {
                cat = c;
            } else if (src.getDirectEntity() instanceof TalentedCat c) {
                cat = c;
            }
            if (cat != null) {
                boolean hostile = event.getEntity() instanceof net.minecraft.world.entity.monster.Monster;
                cat.stats().recordKill(hostile);
                cat.syncStats();
                // 4.0 Phase 6: fighting side by side builds bond.
                if (hostile && cat.getOwner() != null && cat.getOwner().level() == cat.level()
                        && cat.distanceToSqr(cat.getOwner()) <= 16.0D * 16.0D) {
                    cat.gainBond("kill", com.kittytalents.core.living.CatBond.KILL_POINTS.i());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(com.kittytalents.loader.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp)) return;
        java.util.UUID catId = com.kittytalents.entity.TwineManager.getCatOf(sp.getUUID());
        if (catId == null) return;

        net.minecraft.world.entity.Entity e = ((ServerLevel) sp.level()).getEntity(catId);
        if (!(e instanceof TalentedCat cat) || !cat.isAlive()) {
            com.kittytalents.entity.TwineManager.endForPlayer(sp, "Your cat is out of range - untwined.");
            return;
        }

        // Failsafe 1: Player HP critically low (< 25%)
        if (sp.getHealth() <= sp.getMaxHealth() * 0.25F) {
            sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            com.kittytalents.entity.TwineManager.endForPlayer(sp, "Emergency Untwine! Player health critically low (< 25%)!");
            return;
        }

        // Failsafe 2: Cat incapacitated
        if (cat.isIncapacitated()) {
            com.kittytalents.entity.TwineManager.endForPlayer(sp, "Your cat was incapacitated - untwined!");
            return;
        }

        // Dormant body: it stays still and NEVER turns. The Twine camera reads the local player's rotation as mouse
        // input, so any server-side rotation of the player (lookAt, or a teleport with absolute angles) reaches the
        // client as a fake mouse delta and turns the camera on its own. (The old "bodyguard AI" called lookAt every
        // tick, which is exactly what made the camera drift.) The body is invulnerable while twined, so it needs no AI.
        sp.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (sp.isPassenger()) sp.stopRiding();

        if (sp.tickCount % com.kittytalents.network.PacketTwinePosition.INTERVAL == 0) {
            com.kittytalents.network.PacketHandler.sendTo(sp, new com.kittytalents.network.PacketTwinePosition(cat.getId(), cat.position()));
        }

        // The client only draws the chunks around the body, so it stays close enough for the cat to be inside them.
        if (com.kittytalents.entity.TwineManager.bodyLeftBehind(sp, cat)) {
            com.kittytalents.entity.TwineManager.bringBody(sp, cat);
        }
    }

    /** Priority LOW: after Neko Night has changed the amount. */
    @SubscribeEvent(priority = com.kittytalents.loader.bus.api.EventPriority.LOW)
    public static void onLivingDamage(com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp && com.kittytalents.entity.TwineManager.isPlayerTwined(sp.getUUID())) {
            float remainingHealth = sp.getHealth() - com.kittytalents.util.HurtTiming.healthLoss(event);
            if (remainingHealth <= sp.getMaxHealth() * 0.25F) {
                sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                com.kittytalents.entity.TwineManager.endForPlayer(sp, "Emergency Untwine! Player health critically low (< 25%)!");
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamaged(com.kittytalents.loader.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            if (event.getSource().getEntity() instanceof TalentedCat cat) {
                cat.stats().addDamageDealt(event.getNewDamage());
                cat.syncStats();
            }
            // Damage taken is counted in TalentedCat#hurt, after armor and talent reductions.
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(com.kittytalents.loader.neoforge.event.entity.living.LivingDropsEvent event) {
        if (event.getSource().getEntity() instanceof TalentedCat cat) {
            if (cat.getMutation() == com.kittytalents.entity.CatBreedingManager.MutationType.NEKOMATA) {
                com.kittytalents.talent.effect.BonusDrops.add(event.getEntity(), event.getDrops());
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof TalentedCat cat && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            cat.syncTalents(player);
            cat.syncEquipment(player);
            cat.syncStats(player);
            com.kittytalents.network.PacketHandler.sendToPlayer(
                    new com.kittytalents.network.PacketSyncTrustedPlayers(cat.getId(), cat.getTrustedPlayers(), cat.getTrustRoles()),
                    player
            );
            if (cat.isTwinedWith(player)) {
                com.kittytalents.network.PacketHandler.sendToPlayer(
                        new com.kittytalents.network.PacketSyncTwine(cat.getId(), true),
                        player
                );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) return;
        net.minecraft.server.MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel fromLevel = server.getLevel(event.getFrom());
        ServerLevel toLevel = server.getLevel(event.getTo());
        if (fromLevel == null || toLevel == null) return;
        bringFollowers(player, fromLevel, toLevel);
    }

    /** Leaving the End through the exit portal is a respawn, not a dimension change. */
    @SubscribeEvent
    public static void onPlayerRespawn(com.kittytalents.loader.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) {
        if (!event.isEndConquered() || !(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) || player.getServer() == null) return;
        ServerLevel end = player.getServer().getLevel(Level.END);
        if (end != null && end != player.serverLevel()) bringFollowers(player, end, player.serverLevel());
    }

    /**
     * Brings the player's following cats along through a dimension change, placing them where the player arrived.
     * Uses an explicit teleporter: the default one runs the portal search, which crashes (NullPointerException on the
     * portal position) for an entity that isn't standing in the portal. Returns the cats as they now exist in the new level.
     */
    public static List<net.minecraft.world.entity.Entity> bringFollowers(net.minecraft.server.level.ServerPlayer player, ServerLevel fromLevel, ServerLevel toLevel) {
        // Collect first: changing dimension removes the cat from the level being iterated.
        List<TalentedCat> followers = new java.util.ArrayList<>();
        java.util.UUID onHead = null;
        for (net.minecraft.world.entity.Entity entity : fromLevel.getAllEntities()) {
            if (entity instanceof TalentedCat carried && carried.isAlive() && carried.isCarriedBy(player)) { // whatever its mode, downed too
                onHead = carried.getUUID();
                followers.add(carried);
                continue;
            }
            if (entity instanceof TalentedCat cat && cat.isAlive() && !cat.isIncapacitated() && !cat.isOrderedToSit()
                    && !cat.isTwined() && !cat.isPassenger() && !cat.isChangingDimension() && cat.isPrimaryOwner(player)
                    // 5.1.1: the mode says whether it follows. The old list (Follow, Guard, Tactical, Aggressive) left
                    // Support cats and add-on follow modes behind, and pulled Guard and Aggressive cats off their posts.
                    && cat.getCatMode().followsOwner()) {
                followers.add(cat);
            }
        }
        net.minecraft.world.phys.Vec3 arrival = player.position();
        List<net.minecraft.world.entity.Entity> moved = new java.util.ArrayList<>();
        for (TalentedCat cat : followers) {
            net.minecraft.world.entity.Entity copy = com.kittytalents.util.CatTeleport.moveTo(cat, toLevel, arrival);
            if (copy != null) moved.add(copy);
            if (copy instanceof TalentedCat c && c.getUUID().equals(onHead)) c.carry(player);
        }
        return moved;
    }
}
