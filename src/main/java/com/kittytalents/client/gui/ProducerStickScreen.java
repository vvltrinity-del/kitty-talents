package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.network.PacketConductCat;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketSyncConductList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProducerStickScreen extends Screen {
    private final List<PacketSyncConductList.ConductCatDto> allCats;
    private final List<PacketSyncConductList.ConductCatDto> filtered = new ArrayList<>();
    private boolean toBedMode;
    private EditBox searchBox;
    private int selectedIndex = 0;
    private int scrollOffset = 0;
    private int px, py, pw, ph;
    /** 6.1: Rebuild asks twice; this is the cat the first click armed it for. */
    private java.util.UUID rebuildArmed;
    private KTButton rebuildButton;

    private static final int ROW_HEIGHT = 22;
    /** 6 in a full panel; fewer when the window is lower than that. */
    private int rows = 6;

    public ProducerStickScreen(List<PacketSyncConductList.ConductCatDto> cats, boolean defaultToBed) {
        super(KTText.t("producer_stick.title", "PRODUCER STICK"));
        this.allCats = new ArrayList<>(cats);
        this.toBedMode = defaultToBed;
    }

    @Override
    protected void init() {
        pw = Math.min(340, width - 20);
        ph = Math.min(262, height - 8);
        rows = Math.max(1, Math.min(6, (ph - 130) / ROW_HEIGHT));
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        String query = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(font, px + 16, py + 36, pw - 32, 14, Component.literal("Search"));
        searchBox.setHint(Component.literal("Search cats...").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setValue(query);
        searchBox.setResponder(q -> {
            selectedIndex = 0;
            scrollOffset = 0;
            rebuildArmed = null;
            updateFiltered();
        });

        rebuild();
    }

    private void updateFiltered() {
        filtered.clear();
        String q = searchBox != null ? searchBox.getValue().toLowerCase(Locale.ROOT).trim() : "";
        for (PacketSyncConductList.ConductCatDto c : allCats) {
            if (q.isEmpty() || c.name.toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(c);
            }
        }
        if (selectedIndex >= filtered.size()) selectedIndex = Math.max(0, filtered.size() - 1);
    }

    private void rebuild() {
        updateFiltered();
        clearWidgets();
        addRenderableWidget(searchBox);

        // Mode buttons: To Self / To Bed
        int modeBtnW = (pw - 36) / 2;
        addRenderableWidget(new KTButton(px + 16, py + 54, modeBtnW, 16, Component.literal("To Self"), b -> {
            toBedMode = false;
            rebuild();
        }).style(KTButton.Style.CHIP).selected(!toBedMode).color(!toBedMode ? 0xFF818CF8 : 0xFF9CA3AF));

        addRenderableWidget(new KTButton(px + 20 + modeBtnW, py + 54, modeBtnW, 16, Component.literal("To Bed"), b -> {
            toBedMode = true;
            rebuild();
        }).style(KTButton.Style.CHIP).selected(toBedMode).color(toBedMode ? 0xFFF472B6 : 0xFF9CA3AF));

        // Conduct and Rebuild buttons
        int rebuildW = 86;
        addRenderableWidget(new KTButton(px + 16, py + ph - 26, pw - 36 - rebuildW, 18, Component.literal("Conduct [Enter]"), b -> {
            conductSelected();
        }).style(KTButton.Style.PURPLE));
        rebuildButton = new KTButton(px + pw - 16 - rebuildW, py + ph - 26, rebuildW, 18,
                Component.literal("Rebuild"), b -> rebuildSelected()).style(KTButton.Style.CHIP);
        refreshRebuildButton();
        addRenderableWidget(rebuildButton);
    }

    private PacketSyncConductList.ConductCatDto selected() {
        if (filtered.isEmpty() || selectedIndex < 0 || selectedIndex >= filtered.size()) return null;
        return filtered.get(selectedIndex);
    }

    private void refreshRebuildButton() {
        if (rebuildButton == null) return;
        PacketSyncConductList.ConductCatDto sel = selected();
        boolean armed = sel != null && sel.catUUID.equals(rebuildArmed);
        rebuildButton.setMessage(Component.literal(armed ? "Confirm Rebuild" : "Rebuild"));
        rebuildButton.selected(armed).color(armed ? 0xFFF87171 : 0xFFFBBF24);
        rebuildButton.active = sel != null && sel.canRebuild;
    }

    /** First click arms (and shows what can't be recovered), the second sends the request. */
    private void rebuildSelected() {
        PacketSyncConductList.ConductCatDto sel = selected();
        if (sel == null || !sel.canRebuild) return;
        if (!sel.catUUID.equals(rebuildArmed)) {
            rebuildArmed = sel.catUUID;
            refreshRebuildButton();
            return;
        }
        PacketHandler.sendToServer(new PacketConductCat(sel.catUUID, PacketConductCat.Action.REBUILD));
        this.onClose();
    }

    private void select(int index) {
        if (index != selectedIndex) {
            selectedIndex = index;
            rebuildArmed = null;
            refreshRebuildButton();
        }
    }

    private static String dimName(String dim) {
        if (dim == null || dim.isEmpty()) return "?";
        int colon = dim.indexOf(':');
        return colon >= 0 && dim.startsWith("minecraft:") ? dim.substring(colon + 1) : dim;
    }

    private static String ago(long seconds) {
        if (seconds < 60) return seconds + "s ago";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + " min ago";
        return (minutes / 60) + " h " + (minutes % 60) + " min ago";
    }

    private void conductSelected() {
        if (filtered.isEmpty() || selectedIndex < 0 || selectedIndex >= filtered.size()) return;
        PacketSyncConductList.ConductCatDto selected = filtered.get(selectedIndex);
        PacketConductCat.Action action = toBedMode ? PacketConductCat.Action.TO_BED : PacketConductCat.Action.TO_SELF;
        PacketHandler.sendToServer(new PacketConductCat(selected.catUUID, action));
        this.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            conductSelected();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            if (selectedIndex > 0) {
                select(selectedIndex - 1);
                if (selectedIndex < scrollOffset) scrollOffset = selectedIndex;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            if (selectedIndex < filtered.size() - 1) {
                select(selectedIndex + 1);
                if (selectedIndex >= scrollOffset + rows) scrollOffset = selectedIndex - rows + 1;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private final com.kittytalents.client.gui.theme.DragScroll drag = new com.kittytalents.client.gui.theme.DragScroll();

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != 0 || !(mouseY >= py + 74 && mouseY <= py + 74 + rows * ROW_HEIGHT)) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        int rows = drag.rows(dragY, ROW_HEIGHT);
        for (int i = Math.abs(rows); i > 0; i--) mouseScrolled(mouseX, mouseY, 0, -Integer.signum(rows));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        if (delta > 0 && scrollOffset > 0) {
            scrollOffset--;
            return true;
        } else if (delta < 0 && scrollOffset + rows < filtered.size()) {
            scrollOffset++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int listY = py + 74;
        if (mouseX >= px + 16 && mouseX <= px + pw - 16 && mouseY >= listY && mouseY <= listY + (rows * ROW_HEIGHT)) {
            int clickedRow = (int) ((mouseY - listY) / ROW_HEIGHT);
            int targetIdx = scrollOffset + clickedRow;
            if (targetIdx >= 0 && targetIdx < filtered.size()) {
                select(targetIdx);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Drawn first in {@link #render}: 1.21's Screen.render would paint (and blur) it over our panel. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(g);
        KTTheme.frame(g, px, py, pw, ph);
        KTTheme.titleBar(g, font, px, py, pw, 24, Component.literal("PRODUCER STICK"));
        refreshRebuildButton();

        super.render(g, mouseX, mouseY, partialTicks);

        int listY = py + 74;
        int listW = pw - 32;

        if (filtered.isEmpty()) {
            g.drawCenteredString(font, Component.literal("No cats registered"), px + pw / 2, listY + 30, 0xFFA0A0A0);
        } else {
            for (int i = 0; i < rows; i++) {
                int catIdx = scrollOffset + i;
                if (catIdx >= filtered.size()) break;

                PacketSyncConductList.ConductCatDto cat = filtered.get(catIdx);
                int rowY = listY + (i * ROW_HEIGHT);
                boolean isSelected = (catIdx == selectedIndex);

                int bg = isSelected ? 0x55818CF8 : 0x22FFFFFF;
                int border = isSelected ? 0xFF818CF8 : 0x33FFFFFF;
                g.fill(px + 16, rowY, px + 16 + listW, rowY + ROW_HEIGHT - 2, bg);
                g.renderOutline(px + 16, rowY, listW, ROW_HEIGHT - 2, border);

                int textCol = isSelected ? 0xFFFFFFFF : 0xFFE0E0E0;
                g.drawString(font, cat.name, px + 22, rowY + 3, textCol);

                String subText;
                int subCol = 0xFFAAAAAA;
                if (!cat.heldIn.isEmpty()) {
                    subText = "In a " + cat.heldIn;
                    subCol = 0xFFFBBF24;
                } else if (cat.dimensionMissing) {
                    subText = "Dimension missing: " + cat.dimension;
                    subCol = 0xFFF87171;
                } else if (toBedMode) {
                    subText = cat.bedPos != null ? "Bed: " + cat.bedPos.getX() + ", " + cat.bedPos.getY() + ", " + cat.bedPos.getZ()
                            + " (" + dimName(cat.bedDimension.isEmpty() ? cat.dimension : cat.bedDimension) + ")" : "No bed set";
                } else {
                    subText = (cat.pos != null ? cat.pos.getX() + ", " + cat.pos.getY() + ", " + cat.pos.getZ() + " " : "")
                            + "(" + dimName(cat.dimension) + ")";
                }
                g.drawString(font, font.plainSubstrByWidth(subText, listW - 12), px + 22, rowY + 12, subCol);
            }
        }

        // 6.1: what Rebuild does, and what it can't bring back.
        PacketSyncConductList.ConductCatDto sel = selected();
        int infoY = listY + rows * ROW_HEIGHT + 2;
        if (sel != null && sel.catUUID.equals(rebuildArmed)) {
            String line1 = "Rebuild " + sel.name + " from their last save (" + ago(Math.max(0, sel.snapshotAgeSeconds)) + ").";
            String line2 = "Anything since that save can't be recovered. Click again to confirm.";
            g.drawString(font, font.plainSubstrByWidth(line1, pw - 32), px + 16, infoY, 0xFFFBBF24);
            g.drawString(font, font.plainSubstrByWidth(line2, pw - 32), px + 16, infoY + 10, 0xFFF87171);
        } else if (sel != null && sel.canRebuild && (sel.dimensionMissing || !sel.heldIn.isEmpty())) {
            g.drawString(font, font.plainSubstrByWidth(sel.dimensionMissing
                    ? "Their dimension is gone: Rebuild brings them back from their last save."
                    : "Rebuilding retires the copy in the " + sel.heldIn + ".", pw - 32), px + 16, infoY, 0xFFFBBF24);
        }
    }
}