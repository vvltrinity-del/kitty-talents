package com.kittytalents.block;

import com.kittytalents.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class CatBedBlockEntity extends BlockEntity {
    private DyeColor color = DyeColor.RED;
    @Nullable
    private UUID ownerUUID;
    @Nullable
    private UUID linkedCatUUID;

    public CatBedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAT_BED.get(), pos, state);
    }

    public DyeColor getColor() {
        return color;
    }

    public void setColor(DyeColor color) {
        this.color = color;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(@Nullable UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
        setChanged();
    }

    @Nullable
    public UUID getLinkedCatUUID() {
        return linkedCatUUID;
    }

    public void setLinkedCatUUID(@Nullable UUID linkedCatUUID) {
        this.linkedCatUUID = linkedCatUUID;
        setChanged();
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        writeKitty(tag);
        com.kittytalents.util.NbtCompat.write(output, tag);
    }

    /** The block's own data, with the same keys as 1.20.1. */
    protected void writeKitty(CompoundTag tag) {
        tag.putString("Color", color.getName());
        if (ownerUUID != null) {
            com.kittytalents.util.NbtCompat.putUUID(tag, "OwnerUUID", ownerUUID);
        }
        if (linkedCatUUID != null) {
            com.kittytalents.util.NbtCompat.putUUID(tag, "LinkedCatUUID", linkedCatUUID);
        }
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        readKitty(com.kittytalents.util.NbtCompat.read(input), input.lookup());
    }

    protected void readKitty(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (tag.contains("Color")) {
            this.color = DyeColor.byName(tag.getStringOr("Color", ""), DyeColor.RED);
        }
        if (com.kittytalents.util.NbtCompat.hasUUID(tag, "OwnerUUID")) {
            this.ownerUUID = com.kittytalents.util.NbtCompat.getUUID(tag, "OwnerUUID");
        }
        if (com.kittytalents.util.NbtCompat.hasUUID(tag, "LinkedCatUUID")) {
            this.linkedCatUUID = com.kittytalents.util.NbtCompat.getUUID(tag, "LinkedCatUUID");
        }
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeKitty(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
