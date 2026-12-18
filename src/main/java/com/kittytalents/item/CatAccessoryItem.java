package com.kittytalents.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CatAccessoryItem extends Item {
    public enum AccessoryType {
        HAT("Hat"),
        BOW("Bow / Collar Charm"),
        CAPE("Cape / Cloak"),
        GLASSES("Goggles / Glasses");

        private final String displayName;

        AccessoryType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final AccessoryType accessoryType;

    public CatAccessoryItem(Properties properties, AccessoryType type) {
        super(properties);
        this.accessoryType = type;
    }

    public AccessoryType getAccessoryType() {
        return accessoryType;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        Level level = context.level();
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        tooltip.add(Component.literal("Slot: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(accessoryType.getDisplayName()).withStyle(ChatFormatting.GOLD)));
        tooltip.add(Component.literal("Can be equipped on Talented Cats via the companion menu.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
