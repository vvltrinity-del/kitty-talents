package com.kittytalents.core;

import com.kittytalents.block.CatBedBlock;
import com.kittytalents.compat.curios.CuriosCompat;
import com.kittytalents.core.perm.CatAction;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.entity.TwineManager;
import com.kittytalents.item.CatnipTreatBagItem;
import com.kittytalents.network.PacketBase;
import com.kittytalents.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** What a key does without an item in hand: carry a cat, or use the tools that are worn in a slot or lie in the pack. */
public final class HandsFree {
    private static final double REACH_SQR = 64.0D;

    private HandsFree() {}

    public enum Kind {
        CARRY, TRACKER, ORB, TREATS, CLIPBOARD;

        @Nullable
        public Item item() {
            return switch (this) {
                case CARRY -> null;
                case TRACKER -> ModItems.KITTY_TRACKER.get();
                case ORB -> ModItems.FELINE_LOCATOR_ORB.get();
                case TREATS -> ModItems.TREAT_BAG.get();
                case CLIPBOARD -> ModItems.KITTY_WORK_CLIPBOARD.get();
            };
        }
    }

    /** The worn one first, then any in the inventory. Works on both sides. */
    public static ItemStack find(Player player, Kind kind) {
        Item item = kind.item();
        if (item == null) return ItemStack.EMPTY;
        ItemStack worn = CuriosCompat.findEquippedCurio(player, item);
        if (!worn.isEmpty()) return worn;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** The cat this player carries, or null. Works on both sides. */
    @Nullable
    public static TalentedCat carriedBy(Player player) {
        for (TalentedCat cat : player.level().getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(4.0D), c -> c.isCarriedBy(player))) return cat;
        return null;
    }

    /**
     * @param entityId what the player looks at, or -1
     * @param pos      the block they look at, or null
     * @return true if something happened
     */
    public static boolean apply(ServerPlayer player, Kind kind, int entityId, @Nullable BlockPos pos, Direction face) {
        if (!player.isAlive() || player.isSpectator() || TwineManager.getCatOf(player.getUUID()) != null) return false;
        ServerLevel level = player.serverLevel();
        if (pos != null && (player.distanceToSqr(Vec3.atCenterOf(pos)) > REACH_SQR || !level.isLoaded(pos))) pos = null;
        Entity seen = entityId < 0 ? null : level.getEntity(entityId);
        TalentedCat cat = seen instanceof TalentedCat c && player.distanceToSqr(c) <= REACH_SQR ? c : null;
        if (kind == Kind.CARRY) return carry(player, level, cat, pos, face);

        ItemStack stack = find(player, kind);
        if (stack.isEmpty()) {
            say(player, Component.translatable("message.kittytalents.not_carried", new ItemStack(kind.item()).getHoverName()));
            return false;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return false;
        // Shameless hack: we shove the tool into the player's hand, use it and put the old thing back before anyone looks.
        // The alternative was writing every damn tool twice.
        // The items act on what the player holds. Nothing is sent to the client before the end of the tick, so it never sees this.
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        try {
            return switch (kind) {
                case TREATS -> treats(player, level, stack, cat);
                case CLIPBOARD -> clipboard(player, level, stack, cat, pos, face);
                default -> {
                    stack.getItem().use(level, player, InteractionHand.MAIN_HAND);
                    yield true;
                }
            };
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }
    }

    private static boolean carry(ServerPlayer player, ServerLevel level, @Nullable TalentedCat cat, @Nullable BlockPos pos, Direction face) {
        TalentedCat onHead = carriedBy(player);
        if (onHead != null) {
            onHead.putDown(pos == null ? null : spot(onHead, level, pos, face));
            // Its first bed: there a downed cat gets better.
            if (pos != null && onHead.getHomeBedPos() == null && level.getBlockState(pos).getBlock() instanceof CatBedBlock) {
                onHead.setHomeBedPos(pos.immutable());
                onHead.setHomeBedDimension(level.dimension().location().toString());
            }
            onHead.holdThisPlace();
            return true;
        }
        if (cat == null) {
            say(player, Component.translatable("message.kittytalents.carry_look"));
            return false;
        }
        if (PacketBase.authorize(player, cat.getId(), CatAction.CARE) != cat) return false;
        if (!cat.isAlive() || cat.isTwined() || cat.isVehicle() || cat.isCarried()) {
            say(player, Component.translatable("message.kittytalents.carry_busy", cat.getName()));
            return false;
        }
        cat.carry(player);
        cat.playSound(net.minecraft.sounds.SoundEvents.CAT_PURREOW, 0.8F, 1.2F);
        say(player, Component.translatable("message.kittytalents.carry_up", cat.getName()));
        return true;
    }

    /** On the block, or beside it when its side was clicked; null if the cat does not fit there. */
    @Nullable
    private static Vec3 spot(TalentedCat cat, ServerLevel level, BlockPos pos, Direction face) {
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        boolean bed = level.getBlockState(pos).getBlock() instanceof CatBedBlock;
        Vec3 at = face == Direction.UP || bed || shape.isEmpty()
                ? new Vec3(pos.getX() + 0.5D, pos.getY() + (shape.isEmpty() ? 0.0D : shape.max(Direction.Axis.Y)), pos.getZ() + 0.5D)
                : Vec3.atBottomCenterOf(pos.relative(face));
        return level.noCollision(cat, cat.getDimensions(cat.getPose()).makeBoundingBox(at)) ? at : null;
    }

    /** Feeds the cat you look at. Without one it puts loose treats away, or feeds the hungriest of your cats nearby. */
    private static boolean treats(ServerPlayer player, ServerLevel level, ItemStack stack, @Nullable TalentedCat cat) {
        CatnipTreatBagItem bag = (CatnipTreatBagItem) stack.getItem();
        int before = bag.getStoredTreats(stack);
        if (cat == null) {
            bag.use(level, player, InteractionHand.MAIN_HAND);
            if (bag.getStoredTreats(stack) != before) return true;
            for (TalentedCat c : level.getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(8.0D), c -> c.isOwnedBy(player) && !c.isIncapacitated())) {
                if (cat == null || c.getHunger() < cat.getHunger()) cat = c;
            }
        }
        if (cat != null) bag.interactLivingEntity(stack, player, cat, InteractionHand.MAIN_HAND);
        if (bag.getStoredTreats(stack) != before) return true;
        say(player, before == 0 ? Component.translatable("message.kittytalents.treats_empty") : Component.translatable("message.kittytalents.treats_nobody"));
        return false;
    }

    private static boolean clipboard(ServerPlayer player, ServerLevel level, ItemStack stack, @Nullable TalentedCat cat, @Nullable BlockPos pos, Direction face) {
        if (cat != null) stack.getItem().interactLivingEntity(stack, player, cat, InteractionHand.MAIN_HAND);
        else if (pos != null) stack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)));
        else if (player.isShiftKeyDown()) stack.getItem().use(level, player, InteractionHand.MAIN_HAND);
        else {
            say(player, Component.translatable("message.kittytalents.clipboard_look"));
            return false;
        }
        return true;
    }

    private static void say(ServerPlayer player, Component text) {
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.YELLOW), true);
    }
}
