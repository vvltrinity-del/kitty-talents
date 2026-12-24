package com.kittytalents.mixin.compat;

import cn.sh1rocu.tacz.api.mixin.ItemHandlerCapability;
import cn.sh1rocu.tacz.util.itemhandler.IItemHandler;
import cn.sh1rocu.tacz.util.forge.LazyOptional;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.work.CatAmmoAndPackItemHandler;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * TaCZ's Fabric build asks a mob for its ammo through this interface of its own. By default that is what the mob wears, so
 * a cat could not reload. Give it the ammo pouch and the pack, as the entity item handler does on MinecraftForge.
 */
@Mixin(value = TalentedCat.class, remap = false)
public abstract class TaczCatAmmoMixin implements ItemHandlerCapability {
    @Override
    public LazyOptional<IItemHandler> tacz$getItemHandler(Direction side) {
        TalentedCat cat = (TalentedCat) (Object) this;
        if (!cat.isAlive()) return LazyOptional.empty();
        CatAmmoAndPackItemHandler items = new CatAmmoAndPackItemHandler(cat);
        return LazyOptional.of(() -> new IItemHandler() {
            @Override public int getSlots() { return items.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return items.insertItem(slot, stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return items.extractItem(slot, amount, simulate); }
            @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return items.isItemValid(slot, stack); }
        });
    }
}
