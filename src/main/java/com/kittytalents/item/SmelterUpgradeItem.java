package com.kittytalents.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Kitty Habitat upgrade (5.1): raw ores the worker produces come out smelted, the way a furnace would smelt them
 * (raw iron -> iron ingot), modded ores included. Takes one upgrade slot; no fuel. See
 * {@link com.kittytalents.block.KittyHabitatBlockEntity#smelted}.
 */
public class SmelterUpgradeItem extends Item {
    public SmelterUpgradeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.kittytalents.upgrade_smelter.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.kittytalents.upgrade_smelter.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.translatable("item.kittytalents.upgrade_smelter.tooltip3").withStyle(ChatFormatting.BLUE));
    }
}
