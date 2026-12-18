package com.kittytalents.api.event;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.MutableEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Fired when a Talented Cat brings its owner an item (Mouser morning gifts). Change the reward, or cancel the event
 * when you delivered it yourself (e.g. straight into a backpack) so it is not dropped.
 */
public final class CatRewardEvent extends MutableEvent implements Cancellable {
    /** Listen with {@code CatRewardEvent.BUS.addListener(e -> ...)}; return true from a Predicate listener to take the reward. */
    public static final CancellableEventBus<CatRewardEvent> BUS = CancellableEventBus.create(CatRewardEvent.class);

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
