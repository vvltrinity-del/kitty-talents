package com.kittytalents.api.event;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.item.ItemStack;
import com.kittytalents.loader.bus.api.Event;
import com.kittytalents.loader.bus.api.ICancellableEvent;

/**
 * Fired when a Talented Cat brings its owner an item (Mouser morning gifts). Change the reward, or cancel the event
 * when you delivered it yourself (e.g. straight into a backpack) so it is not dropped.
 */
public class CatRewardEvent extends Event implements ICancellableEvent {
    private final TalentedCat cat;
    private ItemStack reward;

    public CatRewardEvent(TalentedCat cat, ItemStack reward) {
        this.cat = cat;
        this.reward = reward;
    }

    public TalentedCat getCat() { return cat; }
    public ItemStack getReward() { return reward; }
    public void setReward(ItemStack stack) { this.reward = stack; }
}
