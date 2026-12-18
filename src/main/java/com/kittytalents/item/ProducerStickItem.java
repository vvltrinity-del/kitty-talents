package com.kittytalents.item;

import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketRequestConductList;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ProducerStickItem extends Item {
    public ProducerStickItem(Properties properties) {
        super(properties.fireResistant().stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            boolean defaultToBed = player.isShiftKeyDown();
            PacketHandler.sendToServer(new PacketRequestConductList(defaultToBed));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        super.appendHoverText(stack, context, display, tooltipOut, flag);
        tooltip.add(Component.translatable("item.kittytalents.producer_stick.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.kittytalents.producer_stick.desc2").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
