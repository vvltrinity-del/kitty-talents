package com.kittytalents.item;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CatCarrierItem extends Item {
    public CatCarrierItem(Properties properties) {
        super(properties);
    }

    public boolean hasStoredCat(ItemStack stack) {
        return com.kittytalents.util.ItemNbt.has(stack) && com.kittytalents.util.ItemNbt.get(stack).contains("StoredCat");
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack clicked, Player player, LivingEntity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand); // in creative the game passes a copy, and changes to it are lost
        if (!hasStoredCat(stack) && target instanceof TalentedCat cat && com.kittytalents.core.perm.CatPermissions.can(player, cat, com.kittytalents.core.perm.CatAction.CARE)) {
            Level level = target.level();
            if (!level.isClientSide()) {
                CompoundTag catTag = new CompoundTag();
                catTag.merge(com.kittytalents.util.NbtCompat.saveEntity(cat));

                com.kittytalents.util.ItemNbt.edit(stack, t -> t.put("StoredCat", catTag));
                com.kittytalents.util.ItemNbt.edit(stack, t -> t.putString("CatName", cat.getName().getString()));
                com.kittytalents.util.ItemNbt.edit(stack, t -> t.putInt("CatLevel", cat.getCatLevel()));
                if (level instanceof net.minecraft.server.level.ServerLevel sl) {
                    com.kittytalents.core.CatDirectory.get(sl).markHeld(cat.getUUID(), "Cat Carrier");
                }

                cat.discard();

                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
                player.sendOverlayMessage(Component.literal("Safely secured " + cat.getName().getString() + " inside carrier!").withStyle(ChatFormatting.GREEN));
            }
            return InteractionResult.SUCCESS;
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();

        if (hasStoredCat(stack)) {
            if (!level.isClientSide()) {
                CompoundTag catTag = com.kittytalents.util.ItemNbt.get(stack).getCompoundOrEmpty("StoredCat");
                TalentedCat cat = ModEntities.TALENTED_CAT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                if (cat != null) {
                    com.kittytalents.util.NbtCompat.loadEntity(cat, catTag);
                    cat.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, player != null ? player.getYRot() : 0, 0);
                    boolean stale = level instanceof net.minecraft.server.level.ServerLevel sl && com.kittytalents.core.CatDirectory.get(sl).isStale(cat);
                    boolean added = !stale && level.addFreshEntity(cat);
                    if (added) cat.holdThisPlace();

                    com.kittytalents.util.ItemNbt.edit(stack, t -> t.remove("StoredCat"));
                    com.kittytalents.util.ItemNbt.edit(stack, t -> t.remove("CatName"));
                    com.kittytalents.util.ItemNbt.edit(stack, t -> t.remove("CatLevel"));

                    if (!added) {
                        if (player != null) {
                            player.sendOverlayMessage(Component.literal(cat.getName().getString()
                                    + " was rebuilt with the Producer Stick, so this older copy faded away.").withStyle(ChatFormatting.GRAY));
                        }
                        return InteractionResult.SUCCESS;
                    }

                    level.playSound(null, pos, com.kittytalents.util.CatSounds.purreow(), SoundSource.PLAYERS, 1.0F, 1.0F);
                    if (player != null) {
                        player.sendOverlayMessage(Component.literal("Released " + cat.getName().getString() + " from carrier.").withStyle(ChatFormatting.YELLOW));
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }

        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        if (hasStoredCat(stack)) {
            String name = com.kittytalents.util.ItemNbt.get(stack).getStringOr("CatName", "");
            int lvl = com.kittytalents.util.ItemNbt.get(stack).getIntOr("CatLevel", 0);
            tooltip.add(Component.literal("Contains: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(name).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" (Lvl " + lvl + ")").withStyle(ChatFormatting.YELLOW)));
            tooltip.add(Component.literal("Right-Click on ground to release").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Empty Carrier").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.literal("Right-Click your cat to safely secure it").withStyle(ChatFormatting.GRAY));
        }
    }
}
