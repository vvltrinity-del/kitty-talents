package com.kittytalents.network;

import com.kittytalents.core.base.BaseAreas;
import com.kittytalents.core.base.BasePatrol;
import com.kittytalents.core.perm.CatAction;
import com.kittytalents.core.perm.CatPermissions;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.WhistleCommand;
import com.kittytalents.talent.Talents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Client -> server: a whistle command for every cat of the sender's within 64 blocks (owner or co-owner). */
public class PacketWhistleCommand extends PacketBase {
    private final int commandId;
    /** 4.0: only the sender's own cats, not the ones they co-own. */
    private final boolean mineOnly;

    public PacketWhistleCommand(WhistleCommand cmd) {
        this(cmd.ordinal());
    }

    public PacketWhistleCommand(WhistleCommand cmd, boolean mineOnly) {
        this.commandId = cmd.ordinal();
        this.mineOnly = mineOnly;
    }

    public PacketWhistleCommand(int commandId) {
        this.commandId = commandId;
        this.mineOnly = false;
    }

    public PacketWhistleCommand(FriendlyByteBuf buf) {
        this.commandId = buf.readInt();
        this.mineOnly = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(commandId);
        buf.writeBoolean(mineOnly);
    }

    @Override
    protected void handleServer(ServerPlayer player) {
        if (commandId < 0 || commandId >= WhistleCommand.values().length) return;
        // The wheel sets the command of the whistle in hand, so a plain right-click repeats it.
        for (net.minecraft.world.InteractionHand hand : net.minecraft.world.InteractionHand.values()) {
            net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof com.kittytalents.item.KittyWhistleItem whistle) {
                whistle.setCommand(held, WhistleCommand.values()[commandId]);
                break;
            }
        }
        if (RateLimit.allow(player, "whistle", 5)) apply(player, commandId, mineOnly);
    }

    /** Ticks before one cat answers Purr Buff or Hiss again. */
    public static final int PURR_COOLDOWN = 600, HISS_COOLDOWN = 200;
    private static final double RANGE = 64.0D;

    /** @return how many cats responded, or -1 if the command id was invalid. */
    public static int apply(ServerPlayer player, int commandId) {
        return apply(player, commandId, false);
    }

    /** @param mineOnly leave out cats the player only co-owns. */
    public static int apply(ServerPlayer player, int commandId, boolean mineOnly) {
        return apply(player, commandId, mineOnly, RANGE);
    }

    public static int apply(ServerPlayer player, int commandId, boolean mineOnly, double range) {
        WhistleCommand[] commands = WhistleCommand.values();
        if (commandId < 0 || commandId >= commands.length) return -1;
        WhistleCommand cmd = commands[commandId];

        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(Math.min(RANGE, range));
        List<TalentedCat> cats = new java.util.ArrayList<>(level.getEntitiesOfClass(TalentedCat.class, area,
                c -> (!mineOnly || c.isPrimaryOwner(player)) && CatPermissions.check(player, c, CatAction.COMMAND).allowed()
                        // A downed cat can only be located, and a cat someone else is twined with keeps to them.
                        && (cmd == WhistleCommand.LOCATE || !c.isIncapacitated())
                        && (!c.isTwined() || c.isTwinedWith(player))));

        if (cats.isEmpty()) {
            player.sendSystemMessage(Component.literal("No nearby cats heard your whistle.").withStyle(net.minecraft.ChatFormatting.GRAY));
            return 0;
        }

        if (cmd == WhistleCommand.GUARD_BASE) {
            return applyGuardBase(player, level, cats);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2F, 1.8F);
        cats.sort(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(player)));

        // These two are for one cat: the nearest that can do it.
        if (cmd == WhistleCommand.INVENTORY) {
            for (TalentedCat cat : cats) {
                if (cat.getPackSlotCount() > 0 && CatPermissions.check(player, cat, CatAction.OPEN_PACK).allowed()) {
                    cat.openPackScreen(player);
                    return 1;
                }
            }
            player.sendSystemMessage(Component.translatable("message.kittytalents.no_pack"));
            return 0;
        }
        if (cmd == WhistleCommand.FLY) {
            for (TalentedCat cat : cats) {
                if (cat.getTalentLevel(Talents.SKY_FELINE) <= 0 || cat.getTalentLevel(Talents.CAT_MOUNT) <= 0) continue;
                if (cat.isCarried() || cat.isVehicle() || cat.isBaby() || !CatPermissions.check(player, cat, CatAction.RIDE).allowed()) continue;
                cat.stopRiding();
                cat.standUpForRider();
                if (player.startRiding(cat)) return 1;
            }
            player.displayClientMessage(Component.literal("No cat with Sky Feline and Cat Mount is close enough to ride.").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
            return 0;
        }

        int count = 0;
        for (TalentedCat cat : cats) {
            if (cat.getVehicle() == player) cat.stopRiding();
            if (cat.isCarried()) cat.putDown(null);
            if (order(cmd, player, level, cat)) count++;
        }
        player.displayClientMessage(Component.literal("Whistled command: " + cmd.getDisplayName() + " (" + count + " cats responded)"), true);
        return count;
    }

    /** True (and the wait starts again) if the cat has not done {@code key} within the last {@code ticks}. */
    private static boolean ready(TalentedCat cat, String key, int ticks) {
        long now = cat.level().getGameTime();
        long last = cat.getAbilityCooldown(key);
        if (last > 0 && now >= last && now < last + ticks) return false;
        cat.setAbilityCooldown(key, now);
        return true;
    }

    private static boolean job(TalentedCat cat, com.kittytalents.work.CatJob job) {
        if (!job.canCatPerform(cat)) return false;
        cat.setOrderedToSit(false);
        cat.setCatJob(job);
        cat.setCatMode(CatMode.WORK);
        cat.setClockedIn(true);
        return true;
    }

    private static boolean mode(TalentedCat cat, CatMode mode) {
        cat.setOrderedToSit(false);
        cat.setCatMode(mode);
        return true;
    }

    /** @return true if the cat does something about it */
    private static boolean order(WhistleCommand cmd, ServerPlayer player, ServerLevel level, TalentedCat cat) {
        switch (cmd) {
            case COME, FOLLOW -> {
                mode(cat, CatMode.FOLLOW);
                cat.getNavigation().moveTo(player, 1.4D);
                level.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.5D, cat.getZ(), 3, 0.2, 0.2, 0.2, 0.05);
            }
            case STAY, SIT -> {
                cat.setOrderedToSit(true);
                cat.getNavigation().stop();
                cat.setTarget(null);
                cat.setCatMode(CatMode.DOCILE);
            }
            case STAND -> cat.setOrderedToSit(false);
            case HEEL -> {
                cat.setTarget(null);
                mode(cat, CatMode.FOLLOW);
                if (cat.distanceToSqr(player) <= 64.0D) {
                    cat.getNavigation().moveTo(player, 1.4D);
                } else {
                    BlockPos spot = PacketConductCat.findSafeSpotAround(level, player.blockPosition());
                    if (spot != null) cat.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
                    else cat.teleportTo(player.getX(), player.getY(), player.getZ());
                    cat.resetFallDistance();
                }
            }
            case DISENGAGE, STOP_ATTACK -> {
                cat.setTarget(null);
                cat.getNavigation().stop();
                cat.setCatMode(CatMode.DOCILE);
            }
            case ATTACK_TARGET -> {
                return !cat.isOrderedToSit() && PacketTeamCommand.orderAttack(player, cat);
            }
            case DEFEND, GUARD, PATROL -> mode(cat, CatMode.GUARD); // PATROL merged into GUARD (patrols its post)
            case HUNT -> mode(cat, CatMode.HUNTING);
            case AGGRESSIVE -> mode(cat, CatMode.AGGRESSIVE);
            case SCATTER, PLAY -> mode(cat, CatMode.WANDER);
            case FETCH -> {
                return cat.getTalentLevel(Talents.PAW_RETRIEVER) > 0 && mode(cat, CatMode.FETCH);
            }
            case REST -> {
                if (!com.kittytalents.util.CatTeleport.isHomeBedHere(cat)) return false; // 5.1.1: only walk to a bed in this dimension
                cat.setOrderedToSit(false);
                cat.getNavigation().moveTo(cat.getHomeBedPos().getX(), cat.getHomeBedPos().getY(), cat.getHomeBedPos().getZ(), 1.2D);
            }
            case EAT -> {
                BlockPos at = cat.blockPosition();
                BlockPos bowl = com.kittytalents.util.BlockSearch.closest(level, at, at.offset(-16, -3, -16), at.offset(16, 3, 16),
                        s -> s.getBlock() instanceof com.kittytalents.block.CatFoodBowlBlock,
                        p -> level.getBlockEntity(p) instanceof com.kittytalents.block.CatFoodBowlBlockEntity b && !b.getFirstEdibleFood(cat).isEmpty());
                if (bowl == null) return false;
                cat.setOrderedToSit(false);
                cat.getNavigation().moveTo(bowl.getX() + 0.5D, bowl.getY(), bowl.getZ() + 0.5D, 1.2D); // it eats there if it is hungry or hurt
            }
            case PURR_BUFF -> {
                if (cat.getTalentLevel(Talents.PURR_MEDIC) <= 0 || !ready(cat, "whistle_purr", PURR_COOLDOWN)) return false;
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 160, 1));
                cat.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.0F);
            }
            case ROAR_HISS -> {
                if (!ready(cat, "whistle_hiss", HISS_COOLDOWN)) return false;
                cat.playSound(SoundEvents.CAT_HISS, 1.2F, 0.8F);
                List<net.minecraft.world.entity.monster.Monster> monsters = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, cat.getBoundingBox().inflate(10.0D));
                for (net.minecraft.world.entity.monster.Monster m : monsters) {
                    m.setTarget(null);
                    Vec3 diff = m.position().subtract(cat.position());
                    Vec3 push = diff.lengthSqr() > 1.0E-4D ? diff.normalize().scale(1.2D) : new Vec3(0, 0.5D, 0);
                    m.push(push.x, 0.3D, push.z);
                }
            }
            case FRENZY -> {
                if (!cat.canConsumeFrenzyMilk()) return false; // the same wait as Catnip Milk
                cat.triggerFrenzy(1200);
            }
            case RETURN_HOME -> {
                if (cat.getHomeBedPos() == null) return false;
                cat.setTarget(null);
                mode(cat, CatMode.WANDER); // a follower would come straight back
                // 5.1.1: to the bed's own dimension (it used to land on the bed's coordinates wherever the cat was)
                return com.kittytalents.util.CatTeleport.sendHome(cat, 1.0D) != null;
            }
            case LOCATE -> cat.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 300, 0));
            case FISH -> {
                return job(cat, com.kittytalents.work.CatJob.FISHER);
            }
            case MINE -> {
                return job(cat, com.kittytalents.work.CatJob.MINER);
            }
            case CLOCK_IN -> {
                if (cat.getCatJob() == com.kittytalents.work.CatJob.NONE) return false;
                mode(cat, CatMode.WORK);
                cat.setClockedIn(true);
            }
            case CLOCK_OUT -> {
                if (cat.getCatMode() != CatMode.WORK && !cat.isClockedIn()) return false;
                cat.setClockedIn(false);
                cat.getNavigation().stop();
                cat.setCatMode(CatMode.DOCILE);
                cat.setOrderedToSit(true);
            }
            case QUIET -> cat.setQuietUntil(cat.tickCount + 6000);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Assigns nearby cats to guard their owner's (or sender's) Base Pin area, Captains first for Cat Tree priority. */
    private static int applyGuardBase(ServerPlayer player, ServerLevel level, List<TalentedCat> cats) {
        BaseAreas bases = BaseAreas.get(level.getServer());
        String dim = level.dimension().location().toString();
        BlockPos origin = player.blockPosition();
        List<TalentedCat> assigned = new java.util.ArrayList<>();
        BaseAreas.Area firstArea = null;

        for (TalentedCat cat : cats) {
            BaseAreas.Area area = bases.nearestOrContaining(cat.getOwnerUUID(), dim, origin, 128.0D);
            if (area == null) area = bases.nearestOrContaining(player.getUUID(), dim, origin, 128.0D);
            if (area == null) continue;
            BasePatrol.assignGuardBase(level, cat, area);
            assigned.add(cat);
            if (firstArea == null) firstArea = area;
        }

        if (assigned.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.kittytalents.whistle.no_base")
                    .withStyle(net.minecraft.ChatFormatting.YELLOW), true);
            return 0;
        }

        // Run Captains first so they claim Cat Trees before normal cats form pairs of 2.
        assigned.sort((a, b) -> Boolean.compare(b.isCaptain(), a.isCaptain()));
        for (TalentedCat cat : assigned) {
            BasePatrol.tick(cat);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2F, 1.8F);
        player.displayClientMessage(Component.translatable("message.kittytalents.whistle.guard_base",
                firstArea.name(), assigned.size()).withStyle(net.minecraft.ChatFormatting.GREEN), true);
        return assigned.size();
    }
}
