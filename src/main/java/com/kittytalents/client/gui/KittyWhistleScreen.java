package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.entity.WhistleCommand;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketWhistleCommand;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Kitty Whistle (Phase 6 theme): searchable, scrolling grid of commands sent to all your cats nearby. */
public class KittyWhistleScreen extends Screen {
    private static final int COLS = 3, ROW_H = 18, GAP = 3;

    private EditBox searchBox;
    private final List<WhistleCommand> filtered = new ArrayList<>();
    private int scroll;
    private int px, py, pw, ph;

    public KittyWhistleScreen() {
        super(KTText.t("whistle.title", "KITTY WHISTLE"));
    }

    /** Pinned commands sit in their own row above the grid when there are any. */
    private int favRow() { return com.kittytalents.client.ClientPrefs.whistleFavourites().isEmpty() ? 0 : ROW_H + 6; }
    private int gridY() { return py + 54 + favRow(); }
    private int gridH() { return ph - 54 - 30 - favRow(); }
    private final java.util.Map<net.minecraft.client.gui.components.AbstractWidget, WhistleCommand> commandButtons = new java.util.HashMap<>();

    private void send(WhistleCommand cmd) {
        PacketHandler.sendToServer(new PacketWhistleCommand(cmd, com.kittytalents.client.ClientPrefs.whistleMineOnly()));
        onClose();
    }
    private int visibleRows() { return Math.max(1, (gridH() - 8) / (ROW_H + GAP)); }
    private int rows() { return (filtered.size() + COLS - 1) / COLS; }
    private int maxScroll() { return Math.max(0, rows() - visibleRows()); }

    @Override
    protected void init() {
        pw = Math.min(400, width - 20);
        ph = Math.min(244, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        String query = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(font, px + 15, py + 33, pw - 30 - 112, 14, KTText.t("whistle.search", "Search"));
        searchBox.setHint(KTText.t("whistle.search.hint", "Search commands...").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setValue(query);
        searchBox.setResponder(q -> { scroll = 0; rebuild(); });
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        commandButtons.clear();
        addRenderableWidget(searchBox);
        // Scope: your own cats only, or also the ones you co-own
        boolean mineOnly = com.kittytalents.client.ClientPrefs.whistleMineOnly();
        addRenderableWidget(new KTButton(px + pw - 15 - 108, py + 32, 108, 16,
                mineOnly ? KTText.t("whistle.scope.mine", "Mine only") : KTText.t("whistle.scope.all", "Mine + co-owned"), b -> {
            com.kittytalents.client.ClientPrefs.setWhistleMineOnly(!mineOnly);
            rebuild();
        }).style(KTButton.Style.CHIP).selected(!mineOnly)
                .tip(KTText.t("whistle.scope.tip", "Who hears the whistle: only cats you own, or also cats you co-own")));
        // Pinned commands
        List<String> favs = com.kittytalents.client.ClientPrefs.whistleFavourites();
        if (!favs.isEmpty()) {
            int fx = px + 14, fw = (pw - 28 - (favs.size() - 1) * GAP) / Math.max(3, favs.size());
            for (int i = 0; i < favs.size(); i++) {
                WhistleCommand cmd;
                try {
                    cmd = WhistleCommand.valueOf(favs.get(i));
                } catch (IllegalArgumentException e) {
                    continue;
                }
                KTButton b = new KTButton(fx + i * (fw + GAP), py + 54, fw, ROW_H,
                        Component.literal("\u2605 ").append(KTText.t("whistle.cmd." + cmd.name().toLowerCase(Locale.ROOT), cmd.getDisplayName())),
                        x -> send(cmd)).style(KTButton.Style.GOLD).tip(Component.literal(cmd.getDescription()));
                commandButtons.put(b, cmd);
                addRenderableWidget(b);
            }
        }
        filtered.clear();
        String q = searchBox.getValue().toLowerCase(Locale.ROOT).trim();
        for (WhistleCommand c : WhistleCommand.values()) {
            if (q.isEmpty() || c.getDisplayName().toLowerCase(Locale.ROOT).contains(q)) filtered.add(c);
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int gx = px + 14, gw = pw - 28 - 8, bw = (gw - (COLS - 1) * GAP) / COLS;
        int first = scroll * COLS, last = Math.min(filtered.size(), first + visibleRows() * COLS);
        for (int i = first; i < last; i++) {
            WhistleCommand cmd = filtered.get(i);
            int col = (i - first) % COLS, row = (i - first) / COLS;
            KTButton button = new KTButton(gx + col * (bw + GAP), gridY() + 5 + row * (ROW_H + GAP), bw, ROW_H,
                    KTText.t("whistle.cmd." + cmd.name().toLowerCase(Locale.ROOT), cmd.getDisplayName()), b -> send(cmd))
                    .selected(favs.contains(cmd.name())).tip(Component.literal(cmd.getDescription()));
            commandButtons.put(button, cmd);
            addRenderableWidget(button);
        }
        addRenderableWidget(new KTButton(px + pw / 2 - 35, py + ph - 26, 70, 18, KTText.t("whistle.close", "Close"), b -> onClose())
                .style(KTButton.Style.RED));
        if (maxScroll() > 0) { // a touch on a command whistles, so dragging can't scroll here
            addRenderableWidget(new KTButton(px + pw - 14 - 2 * 24 - 2, py + ph - 26, 24, 18, Component.literal("▲"), b -> mouseScrolled(0, 0, 0, 1))
                    .enabled(scroll > 0));
            addRenderableWidget(new KTButton(px + pw - 14 - 24, py + ph - 26, 24, 18, Component.literal("▼"), b -> mouseScrolled(0, 0, 0, -1))
                    .enabled(scroll < maxScroll()));
        }
    }

    /** Right-click a command to pin it to (or unpin it from) the favourites row. */
    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
            for (var e : commandButtons.entrySet()) {
                if (e.getKey().isMouseOver(mouseX, mouseY)) {
                    com.kittytalents.client.ClientPrefs.toggleWhistleFavourite(e.getValue().name());
                    scroll = 0;
                    rebuild();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private final com.kittytalents.client.gui.theme.DragScroll drag = new com.kittytalents.client.gui.theme.DragScroll();

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !(mouseY >= gridY())) return super.mouseDragged(event, dragX, dragY);
        int rows = drag.rows(dragY, ROW_H + GAP);
        for (int i = Math.abs(rows); i > 0; i--) mouseScrolled(mouseX, mouseY, 0, -Integer.signum(rows));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        int next = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
        if (next != scroll) {
            scroll = next;
            rebuild();
        }
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        KTTheme.frame(g, px, py, pw, ph);
        KTTheme.banner(g, font, px + 6, py + 6, pw - 12, 16, title);
        g.centeredText(font, KTText.t("whistle.subtitle2", "Click to whistle. Right-click a command to pin it."), px + pw / 2, py + 23 + 1, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM));
        int gx = px + 8, gy = gridY(), gw = pw - 16, gh = gridH();
        KTTheme.inset(g, gx, gy, gw, gh);
        if (maxScroll() > 0) {
            int trackX = gx + gw - 8, trackY = gy + 5, trackH = gh - 10;
            g.fill(trackX, trackY, trackX + 3, trackY + trackH, com.kittytalents.client.gui.theme.KTColor.argb(0x66000000));
            int thumbH = Math.max(12, trackH * visibleRows() / Math.max(1, rows()));
            int thumbY = trackY + (trackH - thumbH) * scroll / maxScroll();
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.GOLD_EDGE));
        }
        if (filtered.isEmpty()) {
            g.centeredText(font, KTText.t("whistle.none", "No matching commands"), gx + gw / 2, gy + 14, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM));
        }
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int keyCode = event.key(), scanCode = event.keycode(), modifiers = event.modifiers();
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
                searchBox.setFocused(false);
                return true;
            }
            searchBox.keyPressed(event);
            return true; // typing never closes the screen
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
