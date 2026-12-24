package com.kittytalents.network;

import com.kittytalents.client.network.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import com.kittytalents.loader.api.distmarker.Dist;
import com.kittytalents.util.DistExecutor;


public class PacketSyncCatEquipment extends PacketBase {
    private final int entityId;
    private final ItemStack weapon;
    private final ItemStack tool;
    private final ItemStack helmet;
    private final ItemStack chest;
    private final ItemStack legs;
    private final ItemStack boots;
    private final ItemStack accessory;
    private final ItemStack cosmetic1;
    private final ItemStack cosmetic2;
    private final ItemStack cosmetic3;
    private final boolean cosmeticsVisible;

    public PacketSyncCatEquipment(int entityId, ItemStack weapon, ItemStack tool,
                                 ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots,
                                 ItemStack accessory, ItemStack cosmetic1, ItemStack cosmetic2, ItemStack cosmetic3,
                                 boolean cosmeticsVisible) {
        this.entityId = entityId;
        this.weapon = weapon.copy();
        this.tool = tool.copy();
        this.helmet = helmet.copy();
        this.chest = chest.copy();
        this.legs = legs.copy();
        this.boots = boots.copy();
        this.accessory = accessory.copy();
        this.cosmetic1 = cosmetic1.copy();
        this.cosmetic2 = cosmetic2.copy();
        this.cosmetic3 = cosmetic3.copy();
        this.cosmeticsVisible = cosmeticsVisible;
    }

    public PacketSyncCatEquipment(RegistryFriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.weapon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.tool = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.helmet = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.chest = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.legs = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.boots = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.accessory = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.cosmetic1 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.cosmetic2 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.cosmetic3 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.cosmeticsVisible = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        RegistryFriendlyByteBuf items = (RegistryFriendlyByteBuf) buf;
        buf.writeInt(entityId);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, weapon);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, tool);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, helmet);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, chest);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, legs);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, boots);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, accessory);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, cosmetic1);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, cosmetic2);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(items, cosmetic3);
        buf.writeBoolean(cosmeticsVisible);
    }

    @Override
    protected void handleClient() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncCatEquipment(entityId, weapon, tool, helmet, chest, legs, boots, accessory, cosmetic1, cosmetic2, cosmetic3, cosmeticsVisible));
    }
}
