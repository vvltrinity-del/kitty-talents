package com.kittytalents.item;

import com.kittytalents.client.network.ClientPacketHandlers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VariantChartItem extends Item {
    public VariantChartItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.kittytalents.util.Sided.client(() -> ClientPacketHandlers.openVariantChartScreen());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        tooltip.add(Component.literal("Genealogical Codex of Feline Breeds.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-click to inspect all 34 Variants, Deterministic Breeding recipes, and Production yields.").withStyle(ChatFormatting.GRAY));
    }
}
