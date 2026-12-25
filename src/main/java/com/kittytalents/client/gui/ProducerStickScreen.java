package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTColor;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.network.PacketConductCat;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketSyncConductList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ProducerStickScreen extends Screen {
    private final List<PacketSyncConductList.ConductCatDto> allCats;
    private final List<PacketSyncConductList.ConductCatDto> filtered = new ArrayList<>();
    private boolean toBedMode;
    private EditBox searchBox;
    private int selectedIndex = 0;
    private int scrollOffset = 0;
    private int px, py, pw, ph;
    /** 6.1: Rebuild asks twice; this is the cat the first click armed it for. */
    private UUID rebuildArmed;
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
        refreshRebuildButton();
    }

    private void rebuild() {
        updateFiltered();
        clearWidgets();
        addRenderableWidget(searchBox);

        int modeBtnW = (pw - 36) / 2;
        addRenderableWidget(new KTButton(px + 16, py + 54, modeBtnW, 16, Component.literal("To Self"), b -> {
            toBedMode = false;
            rebuild();
        }).style(KTButton.Style.CHIP).selected(!toBedMode).color(!toBedMode ? 0xFF818CF8 : 0xFF9CA3AF));

        addRenderableWidget(new KTButton(px + 20 + modeBtnW, py + 54, modeBtnW, 16, Component.literal("To Bed"), b -> {
            toBedMode = true;
            rebuild();
        }).style(KTButton.Style.CHIP).selected(toBedMode).color(toBedMode ? 0xFFF472B6 : 0xFF9CA3AF));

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

    private void conductSelected() {
        PacketSyncConductList.ConductCatDto selected = selected();
        if (selected == null) return;
        PacketConductCat.Action action = toBedMode ? PacketConductCat.Action.TO_BED : PacketConductCat.Action.TO_SELF;
        PacketHandler.sendToServer(new PacketConductCat(selected.catUUID, action));
        this.onClose();
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
            conductSelected();
            return true;
        }
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_UP) {
            if (selectedIndex > 0) {
                select(selectedIndex - 1);
                if (selectedIndex < scrollOffset) scrollOffset = selectedIndex;
            }
            return true;
        }
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN) {
            if (selectedIndex < filtered.size() - 1) {
                select(selectedIndex + 1);
                if (selectedIndex >= scrollOffset + rows) scrollOffset = selectedIndex - rows + 1;
            }
            return true;
        }
        return super.keyPressed(event);
    }

    private final com.kittytalents.client.gui.theme.DragScroll drag = new com.kittytalents.client.gui.theme.DragScroll();

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !(mouseY >= py + 74 && mouseY <= py + 74 + rows * ROW_HEIGHT)) return super.mouseDragged(event, dragX, dragY);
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
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        int listY = py + 74;
        if (mouseX >= px + 16 && mouseX <= px + pw - 16 && mouseY >= listY && mouseY <= listY + (rows * ROW_HEIGHT)) {
            int clickedRow = (int) ((mouseY - listY) / ROW_HEIGHT);
            int targetIdx = scrollOffset + clickedRow;
            if (targetIdx >= 0 && targetIdx < filtered.size()) {
                select(targetIdx);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static String shortDim(String dim) {
        if (dim == null || dim.isEmpty()) return "?";
        int idx = dim.indexOf(':');
        return idx >= 0 ? dim.substring(idx + 1) : dim;
    }

    private static String formatAge(long seconds) {
        if (seconds < 0) return "no save";
        if (seconds < 60) return seconds + "s ago";
        long min = seconds / 60;
        if (min < 60) return min + "m ago";
        return (min / 60) + "h " + (min % 60) + "m ago";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTicks) {
        KTTheme.frame(g, px, py, pw, ph);
        KTTheme.titleBar(g, font, px, py, pw, 24, Component.literal("PRODUCER STICK"));

        super.extractRenderState(g, mouseX, mouseY, partialTicks);

        int listY = py + 74;
        int listW = pw - 32;

        if (filtered.isEmpty()) {
            g.centeredText(font, Component.literal("No cats registered"), px + pw / 2, listY + 30, KTColor.argb(0xFFA0A0A0));
        } else {
            for (int i = 0; i < rows; i++) {
                int catIdx = scrollOffset + i;
                if (catIdx >= filtered.size()) break;

                PacketSyncConductList.ConductCatDto cat = filtered.get(catIdx);
                int rowY = listY + (i * ROW_HEIGHT);
                boolean isSelected = (catIdx == selectedIndex);

                int bg = isSelected ? 0x55818CF8 : 0x22FFFFFF;
                int border = cat.dimensionMissing ? 0xFFF87171 : (isSelected ? 0xFF818CF8 : 0x33FFFFFF);
                g.fill(px + 16, rowY, px + 16 + listW, rowY + ROW_HEIGHT - 2, KTColor.argb(bg));
                g.outline(px + 16, rowY, listW, ROW_HEIGHT - 2, border);

                int textCol = isSelected ? 0xFFFFFFFF : 0xFFE0E0E0;
                g.text(font, cat.name, px + 22, rowY + 3, KTColor.argb(textCol));

                String subText;
                if (cat.dimensionMissing) {
                    subText = "Dim missing (" + shortDim(cat.dimension) + ") — Rebuild";
                } else if (cat.heldIn != null && !cat.heldIn.isEmpty()) {
                    subText = "In " + cat.heldIn;
                } else if (toBedMode) {
                    subText = cat.bedPos != null ? "Bed: " + shortDim(cat.bedDimension) + " " + cat.bedPos.getX() + ", " + cat.bedPos.getY() + ", " + cat.bedPos.getZ() : "No bed set";
                } else {
                    subText = cat.pos != null ? shortDim(cat.dimension) + ": " + cat.pos.getX() + ", " + cat.pos.getY() + ", " + cat.pos.getZ() : "Dim: " + shortDim(cat.dimension);
                }
                g.text(font, subText, px + 22, rowY + 12, KTColor.argb(cat.dimensionMissing ? 0xFFFCA5A5 : 0xFFAAAAAA));
            }
        }

        PacketSyncConductList.ConductCatDto sel = selected();
        if (sel != null) {
            String status;
            int col = 0xFF9CA3AF;
            if (sel.catUUID.equals(rebuildArmed)) {
                status = "Click Confirm Rebuild to recreate from save (" + formatAge(sel.snapshotAgeSeconds) + ")";
                col = 0xFFF87171;
            } else if (sel.dimensionMissing) {
                status = "Saved dimension missing. Last save: " + formatAge(sel.snapshotAgeSeconds);
                col = 0xFFFBBF24;
            } else if (sel.canRebuild) {
                status = "Last save: " + formatAge(sel.snapshotAgeSeconds) + (sel.loaded ? " • Loaded" : " • Unloaded");
            } else {
                status = sel.loaded ? "Loaded (owner-only rebuild)" : "No saved snapshot yet";
            }
            g.text(font, status, px + 16, py + ph - 40, KTColor.argb(col));
        }
    }
}
