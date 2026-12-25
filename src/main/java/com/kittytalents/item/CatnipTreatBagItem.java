package com.kittytalents.item;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CatnipTreatBagItem extends Item {
    public static final int MAX_TREATS = 64 * 9;

    public CatnipTreatBagItem(Properties properties) {
        super(properties);
    }

    public int getStoredTreats(ItemStack stack) {
        if (com.kittytalents.util.ItemNbt.has(stack) && com.kittytalents.util.ItemNbt.get(stack).contains("StoredTreats")) {
            return com.kittytalents.util.ItemNbt.get(stack).getIntOr("StoredTreats", 0);
        }
        return 0;
    }

    public void setStoredTreats(ItemStack stack, int count) {
        com.kittytalents.util.ItemNbt.edit(stack, t -> t.putInt("StoredTreats", Math.max(0, Math.min(MAX_TREATS, count))));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack clicked, Player player, LivingEntity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand); // in creative the game passes a copy, and changes to it are lost
        if (target instanceof TalentedCat cat && cat.isOwnedBy(player) && !cat.isIncapacitated()) {
            int treats = getStoredTreats(stack);
            if (treats > 0 && cat.getHunger() < 120) {
                setStoredTreats(stack, treats - 1);
                cat.increaseHunger(25);
                cat.heal(4.0F);
                cat.playSound(com.kittytalents.util.CatSounds.eat(), 1.0F, 1.0F);
                player.sendOverlayMessage(Component.literal("Fed " + cat.getName().getString() + " from treat bag! (" + (treats - 1) + " left)").withStyle(ChatFormatting.GREEN));
                return InteractionResult.SUCCESS;
            }
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        // Deposit treats from inventory into bag
        int count = 0, room = MAX_TREATS - getStoredTreats(held);
        for (int i = 0; i < player.getInventory().getContainerSize() && room > 0; i++) {
            ItemStack invStack = player.getInventory().getItem(i);
            // Plain treats only: the bag is just a number, so Super, Master and Dire Treats would become plain ones.
            if (invStack.is(com.kittytalents.registry.ModItems.CATNIP_TREAT.get())) {
                int moved = Math.min(room, invStack.getCount());
                invStack.shrink(moved);
                count += moved;
                room -= moved;
            }
        }
        if (count > 0) {
            setStoredTreats(held, getStoredTreats(held) + count);
            player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.0F);
            player.sendOverlayMessage(Component.literal("Stored " + count + " treats in bag! Total: " + getStoredTreats(held)).withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        int treats = getStoredTreats(stack);
        tooltip.add(Component.literal("Stored Treats: " + treats + " / " + MAX_TREATS).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Right-Click air: Deposit treats from inventory").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-Click cat: Feed treat from bag").withStyle(ChatFormatting.AQUA));
    }
}
