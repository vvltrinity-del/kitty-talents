package com.kittytalents.loader.neoforge.network.handling;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;

/** Who a packet came from ({@link #player()}) and which way it was going. */
public record IPayloadContext(PacketFlow flow, Player player) {
}
