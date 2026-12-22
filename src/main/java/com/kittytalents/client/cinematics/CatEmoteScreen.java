package com.kittytalents.client.cinematics;

import com.kittytalents.network.PacketCatEmote;
import com.kittytalents.network.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Quick 4-button synced Cat Emote Picker opened via the Emote keybind (default H) or `/ktemote`.
 * Triggers nearby owned or trusted cats within 16 blocks to perform the selected emote together!
 */
public final class CatEmoteScreen extends Screen {
    private static final int PANEL_W = 248;
    private static final int PANEL_H = 148;

    private final Screen parent;

    public CatEmoteScreen(Screen parent) {
        super(Component.literal("Kitty Talents — Cat Emotes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        int halfW = (PANEL_W - 32) / 2;
        int x1 = left + 12;
        int x2 = x1 + halfW + 8;

        addEmoteButton(x1, top + 34, halfW, PacketCatEmote.Emote.SALUTE, ChatFormatting.GOLD);
        addEmoteButton(x2, top + 34, halfW, PacketCatEmote.Emote.VICTORY_FLIP, ChatFormatting.AQUA);
        addEmoteButton(x1, top + 68, halfW, PacketCatEmote.Emote.HAPPY_ROLL, ChatFormatting.LIGHT_PURPLE);
        addEmoteButton(x2, top + 68, halfW, PacketCatEmote.Emote.TACTICAL_CROUCH, ChatFormatting.GREEN);

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(x1, top + 112, PANEL_W - 24, 20).build());
    }

    private void addEmoteButton(int x, int y, int width, PacketCatEmote.Emote emote, ChatFormatting color) {
        addRenderableWidget(Button.builder(
                Component.literal(emote.displayName()).withStyle(color, ChatFormatting.BOLD),
                b -> {
                    PacketHandler.sendToServer(new PacketCatEmote(emote));
                    Minecraft.getInstance().setScreen(null);
                }).bounds(x, y, width, 24).build());
    }

    /** Drawn first in {@link #render}: 1.21's Screen.render would paint (and blur) it over our panel. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE10121B);
        g.fill(left, top, left + PANEL_W, top + 2, 0xFF38BDF8);
        g.fill(left, top + PANEL_H - 2, left + PANEL_W, top + PANEL_H, 0xFF38BDF8);
        g.fill(left, top, left + 2, top + PANEL_H, 0xFF38BDF8);
        g.fill(left + PANEL_W - 2, top, left + PANEL_W, top + PANEL_H, 0xFF38BDF8);

        g.drawCenteredString(this.font,
                Component.literal("Squad Cat Emotes").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                this.width / 2, top + 10, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.literal("Nearby cats (16 blocks) emote together").withStyle(ChatFormatting.GRAY),
                this.width / 2, top + 97, 0xCCCCCC);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
