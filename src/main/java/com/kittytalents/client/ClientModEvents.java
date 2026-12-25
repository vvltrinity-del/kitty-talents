package com.kittytalents.client;

/** Shared client entry helpers. */
public class ClientModEvents {

    /** Closes an open menu properly first. With setScreen alone the next inventory screen ignored every click. */
    public static void leaveMenu() {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && player.containerMenu != player.inventoryMenu) player.closeContainer();
    }

    public static void openWhistleScreen() {
        leaveMenu();
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new com.kittytalents.client.gui.KittyWhistleScreen());
    }
}
