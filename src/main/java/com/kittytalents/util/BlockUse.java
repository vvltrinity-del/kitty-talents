package com.kittytalents.util;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;

/** 1.20.5 split Block#use in two. Our blocks handle every click, empty hand included, in useItemOn. */
public final class BlockUse {
    private BlockUse() {}

    public static ItemInteractionResult of(InteractionResult result) {
        return switch (result) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
        };
    }
}
