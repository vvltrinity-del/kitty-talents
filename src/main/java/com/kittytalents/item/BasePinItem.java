package com.kittytalents.item;

import com.kittytalents.core.base.BaseAreas;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketSyncBaseAreas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Base Pin (5.0): marks out bases and gives cats guard posts.
 * <ul>
 * <li>Right-click two blocks: the corners of a new base area (or of the area picked for resizing in the menu).</li>
 * <li>Sneak + right-click your cat: select it. Then sneak + right-click a block: that block is its guard post (a Cat
 * Tree post keeps it perched on top). Sneak + right-click the selected cat again to clear its post.</li>
 * <li>Right-click the air: the Base Pin menu (rename, resize, merge, delete areas).</li>
 * </ul>
 * Holding the pin shows the borders of your areas.
 */
public class BasePinItem extends Item {
    public BasePinItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) PacketSyncBaseAreas.send(sp, true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof TalentedCat cat) || !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!com.kittytalents.core.perm.CatPermissions.can(player, cat, com.kittytalents.core.perm.CatAction.COMMAND)) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        CompoundTag tag = com.kittytalents.util.ItemNbt.get(held);
        if (com.kittytalents.util.NbtCompat.hasUUID(tag, "Cat") && com.kittytalents.util.NbtCompat.getUUID(tag, "Cat").equals(cat.getUUID())) {
            tag.remove("Cat");
            if (cat.getGuardPost() != null) {
                cat.setGuardPost(null);
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.post_cleared", cat.getName()).withStyle(ChatFormatting.YELLOW));
            } else {
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.unselected", cat.getName()).withStyle(ChatFormatting.GRAY));
            }
            { com.kittytalents.util.ItemNbt.set(held, tag); return InteractionResult.CONSUME; }
        }
        com.kittytalents.util.NbtCompat.putUUID(tag, "Cat", cat.getUUID());
        tag.putString("CatName", cat.getName().getString());
        player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.selected", cat.getName()).withStyle(ChatFormatting.AQUA));
        { com.kittytalents.util.ItemNbt.set(held, tag); return InteractionResult.CONSUME; }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) player;
        ItemStack stack = context.getItemInHand();
        CompoundTag tag = com.kittytalents.util.ItemNbt.get(stack);
        BlockPos pos = context.getClickedPos();

        // Sneak + block with a selected cat: guard post.
        if (player.isShiftKeyDown() && com.kittytalents.util.NbtCompat.hasUUID(tag, "Cat")) {
            UUID id = com.kittytalents.util.NbtCompat.getUUID(tag, "Cat");
            Entity e = ((ServerLevel) level).getEntity(id);
            if (e instanceof TalentedCat cat && com.kittytalents.core.perm.CatPermissions.can(player, cat, com.kittytalents.core.perm.CatAction.COMMAND)) {
                cat.setGuardPost(pos);
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.post_set", cat.getName(), pos.toShortString()).withStyle(ChatFormatting.GREEN));
            } else {
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.cat_gone", tag.getStringOr("CatName", "")).withStyle(ChatFormatting.RED));
            }
            tag.remove("Cat");
            { com.kittytalents.util.ItemNbt.set(stack, tag); return InteractionResult.CONSUME; }
        }

        // Corners: first click stores A, second makes (or resizes) the area.
        String dim = level.dimension().identifier().toString();
        if (!tag.contains("CornerA") || !dim.equals(tag.getStringOr("CornerDim", ""))) { // a corner from another dimension doesn't count
            tag.putString("CornerDim", dim);
            tag.put("CornerA", com.kittytalents.util.NbtCompat.writeBlockPos(pos));
            player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.corner_a", pos.toShortString()).withStyle(ChatFormatting.AQUA));
            { com.kittytalents.util.ItemNbt.set(stack, tag); return InteractionResult.CONSUME; }
        }
        BlockPos a = com.kittytalents.util.NbtCompat.readBlockPos(tag.getCompoundOrEmpty("CornerA"));
        tag.remove("CornerA");
        BaseAreas bases = BaseAreas.get(sp.level().getServer());
        if (tag.contains("ResizeId")) {
            int id = tag.getIntOr("ResizeId", 0);
            tag.remove("ResizeId");
            boolean ok = bases.resize(player.getUUID(), id, dim, a, pos);
            player.sendOverlayMessage(Component.translatable(ok ? "message.kittytalents.base_pin.resized" : "message.kittytalents.base_pin.too_big").withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED));
        } else {
            BaseAreas.Area area = bases.add(player.getUUID(), dim, a, pos);
            if (area == null) {
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.too_big").withStyle(ChatFormatting.RED));
            } else {
                player.sendOverlayMessage(Component.translatable("message.kittytalents.base_pin.added", area.name(), area.sizeX(), area.sizeZ()).withStyle(ChatFormatting.GREEN));
            }
        }
        PacketSyncBaseAreas.send(sp, false);
        { com.kittytalents.util.ItemNbt.set(stack, tag); return InteractionResult.CONSUME; }
    }

    /** Client: while a Base Pin is held, outline the player's bases (26.x only ticks inventories on the server). */
    public static void clientHeldTick(Level level, Player p) {
        if (p.tickCount % 8 == 0 && p.getMainHandItem().getItem() instanceof BasePinItem) {
            com.kittytalents.util.Sided.client(() -> com.kittytalents.client.ClientBaseAreas.drawBorders(level, p));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        tooltip.add(Component.translatable("item.kittytalents.base_pin.tip1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.kittytalents.base_pin.tip2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.kittytalents.base_pin.tip3").withStyle(ChatFormatting.GRAY));
        CompoundTag tag = com.kittytalents.util.ItemNbt.get(stack);
        if (tag != null && tag.contains("CatName")) {
            tooltip.add(Component.translatable("item.kittytalents.base_pin.selected", tag.getStringOr("CatName", "")).withStyle(ChatFormatting.AQUA));
        }
    }
}
