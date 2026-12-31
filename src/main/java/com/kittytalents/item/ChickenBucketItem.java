package com.kittytalents.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Six servings of Deep Fried Chicken in one slot, counted by its durability; the empty bucket comes back. Cats get theirs
 * by hand: bowls and packs use up a whole item per meal, so they don't take it (CatFoodHelper).
 */
public class ChickenBucketItem extends DeepFriedChickenItem {
    public static final int SERVINGS = 6;

    public ChickenBucketItem(Properties properties) {
        super(properties.durability(SERVINGS));
    }

    /** One serving less; the bucket itself after the last. */
    private static ItemStack serve(ItemStack stack) {
        if (stack.getDamageValue() + 1 >= SERVINGS) return new ItemStack(Items.BUCKET);
        stack.setDamageValue(stack.getDamageValue() + 1);
        return stack;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        super.finishUsingItem(stack.copy(), level, eater); // eating uses up the item it is given
        return eater instanceof Player p && p.getAbilities().instabuild ? stack : serve(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        InteractionResult result = super.interactLivingEntity(stack.copy(), player, target, hand);
        if (result.consumesAction() && !player.level().isClientSide() && !player.getAbilities().instabuild) {
            player.setItemInHand(hand, serve(stack));
        }
        return result;
    }

    @Override
    protected String uses(ItemStack stack) {
        return (SERVINGS - stack.getDamageValue()) + " of " + SERVINGS + " servings left. Feed cats by hand.";
    }
}
