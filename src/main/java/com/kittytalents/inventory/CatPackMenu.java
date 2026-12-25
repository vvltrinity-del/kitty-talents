package com.kittytalents.inventory;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CatPackMenu extends AbstractContainerMenu {
    private final TalentedCat cat;
    private final Container catContainer;
    private final int numRows;
    private final int packSlots;
    /** The ammo pouch instead of the Kitty Pack. */
    private final boolean pouch;

    public CatPackMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getCatFromBuf(playerInventory.player.level(), extraData), extraData.readByte(), extraData.readBoolean());
    }

    public CatPackMenu(int containerId, Inventory playerInventory, TalentedCat cat) {
        this(containerId, playerInventory, cat, cat.getPackSlotCount(), false);
    }

    public static CatPackMenu pouch(int containerId, Inventory playerInventory, TalentedCat cat) {
        return new CatPackMenu(containerId, playerInventory, cat, cat.getAmmoPouch().getContainerSize(), true);
    }

    /** The slot count comes from the server: the client may not have the cat (too far away) or its talents yet. */
    private CatPackMenu(int containerId, Inventory playerInventory, @org.jetbrains.annotations.Nullable TalentedCat cat, int slots, boolean pouch) {
        super(ModMenus.CAT_PACK_MENU.get(), containerId);
        this.cat = cat;
        this.pouch = pouch;
        this.packSlots = Math.max(1, Math.min(27, slots));
        this.catContainer = cat != null ? (pouch ? cat.getAmmoPouch() : cat.getCatPack()) : new net.minecraft.world.SimpleContainer(27);
        this.numRows = (packSlots + 8) / 9;

        // Cat inventory slots
        for (int i = 0; i < packSlots; i++) {
            this.addSlot(new Slot(this.catContainer, i, 12 + i % 9 * 18, 31 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !pouch || com.kittytalents.compat.tacz.TacZCompat.isAmmo(stack);
                }
            });
        }

        // Player Inventory
        int startY = 31 + this.numRows * 18 + 26;
        for (int l = 0; l < 3; ++l) {
            for (int k = 0; k < 9; ++k) {
                this.addSlot(new Slot(playerInventory, k + l * 9 + 9, 12 + k * 18, startY + l * 18));
            }
        }

        // Player Hotbar
        for (int i1 = 0; i1 < 9; ++i1) {
            this.addSlot(new Slot(playerInventory, i1, 12 + i1 * 18, startY + 58));
        }
    }

    private static int readRows(FriendlyByteBuf buf) {
        return (buf != null && buf.isReadable()) ? buf.readByte() : 0;
    }

    private static TalentedCat getCatFromBuf(Level level, FriendlyByteBuf buf) {
        if (buf != null && buf.isReadable(4)) {
            int entityId = buf.readInt();
            Entity entity = level.getEntity(entityId);
            if (entity instanceof TalentedCat talentedCat) {
                return talentedCat;
            }
        }
        return null;
    }

    public TalentedCat getCat() {
        return cat;
    }

    public int getNumRows() {
        return numRows;
    }

    @Override
    public boolean stillValid(Player player) {
        // The same rule that let it open: 32 blocks, and only while the player may use the pack.
        double r = com.kittytalents.core.perm.CatAction.OPEN_PACK.maxDistance();
        return cat != null && cat.isAlive() && !cat.isRemoved() && cat.distanceToSqr(player) <= r * r
                && com.kittytalents.core.perm.CatPermissions.can(player, cat, com.kittytalents.core.perm.CatAction.OPEN_PACK);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        int catSlotTotal = this.packSlots;

        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            itemstack = slotStack.copy();

            if (index < catSlotTotal) {
                if (!this.moveItemStackTo(slotStack, catSlotTotal, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (cat != null && !pouch && cat.tryAutoEquip(slotStack, player)) {
                    if (slotStack.isEmpty()) {
                        slot.setByPlayer(ItemStack.EMPTY);
                    } else {
                        slot.setChanged();
                    }
                    return itemstack;
                }

                if (!this.moveItemStackTo(slotStack, 0, catSlotTotal, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return itemstack;
    }
}
