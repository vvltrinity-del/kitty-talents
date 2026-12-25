package com.kittytalents.item;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CatTreatItem extends Item {
    private final int minLevel;
    private final int maxLevel;

    public CatTreatItem(Properties properties, int minLevel, int maxLevel) {
        super(properties);
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
    }

    public boolean canLevelUp(TalentedCat cat) {
        int level = cat.getCatLevel();
        return level >= minLevel && level <= maxLevel && !isMaxLevel(cat);
    }

    /** At the level cap a treat has nothing left to give: no level, so no skill point either. */
    public static boolean isMaxLevel(TalentedCat cat) {
        return cat.getCatLevel() >= com.kittytalents.config.KittyTalentsConfig.COMMON.maxCatLevel.get();
    }

    public int getMinLevel() {
        return minLevel;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipOut, TooltipFlag flag) {
        List<Component> tooltip = new com.kittytalents.util.TooltipList(tooltipOut);
        tooltip.add(Component.translatable("tooltip.kittytalents.treat_levels", minLevel, maxLevel).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltipOut, flag);
    }
}
