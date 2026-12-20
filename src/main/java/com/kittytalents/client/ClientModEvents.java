package com.kittytalents.client;

/** Shared client entry helpers. */
public class ClientModEvents {
    public static void openWhistleScreen() {
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new com.kittytalents.client.gui.KittyWhistleScreen());
    }
}
