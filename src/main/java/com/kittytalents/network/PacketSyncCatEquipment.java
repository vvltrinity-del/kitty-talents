package com.kittytalents.network;

import com.kittytalents.client.network.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;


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

    public PacketSyncCatEquipment(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.weapon = com.kittytalents.network.PacketBase.readItem(buf);
        this.tool = com.kittytalents.network.PacketBase.readItem(buf);
        this.helmet = com.kittytalents.network.PacketBase.readItem(buf);
        this.chest = com.kittytalents.network.PacketBase.readItem(buf);
        this.legs = com.kittytalents.network.PacketBase.readItem(buf);
        this.boots = com.kittytalents.network.PacketBase.readItem(buf);
        this.accessory = com.kittytalents.network.PacketBase.readItem(buf);
        this.cosmetic1 = com.kittytalents.network.PacketBase.readItem(buf);
        this.cosmetic2 = com.kittytalents.network.PacketBase.readItem(buf);
        this.cosmetic3 = com.kittytalents.network.PacketBase.readItem(buf);
        this.cosmeticsVisible = buf.readBoolean();
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
        com.kittytalents.network.PacketBase.writeItem(buf, weapon);
        com.kittytalents.network.PacketBase.writeItem(buf, tool);
        com.kittytalents.network.PacketBase.writeItem(buf, helmet);
        com.kittytalents.network.PacketBase.writeItem(buf, chest);
        com.kittytalents.network.PacketBase.writeItem(buf, legs);
        com.kittytalents.network.PacketBase.writeItem(buf, boots);
        com.kittytalents.network.PacketBase.writeItem(buf, accessory);
        com.kittytalents.network.PacketBase.writeItem(buf, cosmetic1);
        com.kittytalents.network.PacketBase.writeItem(buf, cosmetic2);
        com.kittytalents.network.PacketBase.writeItem(buf, cosmetic3);
        buf.writeBoolean(cosmeticsVisible);
    }

    @Override
    protected void handleClient() {
        com.kittytalents.util.Sided.client(() -> ClientPacketHandlers.handleSyncCatEquipment(entityId, weapon, tool, helmet, chest, legs, boots, accessory, cosmetic1, cosmetic2, cosmetic3, cosmeticsVisible));
    }
}
