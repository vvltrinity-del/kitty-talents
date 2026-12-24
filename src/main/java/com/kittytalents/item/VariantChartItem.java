package com.kittytalents.item;

import com.kittytalents.client.network.ClientPacketHandlers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.util.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VariantChartItem extends Item {
    public VariantChartItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.openVariantChartScreen());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Genealogical Codex of Feline Breeds.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-click to inspect all 34 Variants, Deterministic Breeding recipes, and Production yields.").withStyle(ChatFormatting.GRAY));
    }
}
