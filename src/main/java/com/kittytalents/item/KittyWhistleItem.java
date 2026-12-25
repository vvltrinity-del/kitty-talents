package com.kittytalents.item;

import com.kittytalents.config.KittyTalentsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import com.kittytalents.entity.WhistleCommand;

import java.util.List;

public class KittyWhistleItem extends Item {
    public KittyWhistleItem(Properties properties) {
        super(properties);
    }

    public WhistleCommand getCommand(ItemStack stack) {
        if (com.kittytalents.util.ItemNbt.has(stack) && com.kittytalents.util.ItemNbt.get(stack).contains("WhistleCmd")) {
            int idx = com.kittytalents.util.ItemNbt.get(stack).getInt("WhistleCmd");
            if (idx >= 0 && idx < WhistleCommand.values().length) {
                return WhistleCommand.values()[idx];
            }
        }
        return WhistleCommand.HEEL;
    }

    public void setCommand(ItemStack stack, WhistleCommand cmd) {
        com.kittytalents.util.ItemNbt.edit(stack, t -> t.putInt("WhistleCmd", cmd.ordinal()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (level.isClientSide) {
                com.kittytalents.util.DistExecutor.unsafeRunWhenOn(
                        com.kittytalents.loader.api.distmarker.Dist.CLIENT,
                        () -> () -> com.kittytalents.client.ClientModEvents.openWhistleScreen()
                );
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }

        // Blow Whistle! The same orders as the wheel, so both always do the same thing.
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.kittytalents.network.PacketWhistleCommand.apply(sp, getCommand(held).ordinal(), false, KittyTalentsConfig.COMMON.whistleRadius.get());
            player.getCooldowns().addCooldown(this, 10);
        }

        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        WhistleCommand cmd = getCommand(stack);
        tooltip.add(Component.literal("Mode: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(cmd.getTitle()).withStyle(ChatFormatting.YELLOW)));
        tooltip.add(Component.literal(cmd.getDesc()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Right-Click: Blow Whistle").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Sneak + Right-Click: Change Command").withStyle(ChatFormatting.DARK_AQUA));
    }
}
