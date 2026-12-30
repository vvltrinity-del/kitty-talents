package com.kittytalents.client.gui;

import com.kittytalents.block.KittyHabitatBlockEntity;
import com.kittytalents.block.KittyHabitatBlockEntity.Status;
import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTContainerScreen;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.inventory.KittyHabitatMenu;
import com.kittytalents.registry.ModEntities;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Kitty Production Habitat (Phase 6 theme): worker card with a portrait of the housed cat, upgrade and supply slots on
 * the left; live status, cycles, progress, Dismiss / Pause and outputs on the right. Live values come from the menu's
 * synced data, and the buttons go to the server through clickMenuButton.
 */
public class KittyHabitatScreen extends KTContainerScreen<KittyHabitatMenu> {
    private static final int LW = 112, RW = 100, PH = 102;

    private final KittyHabitatBlockEntity habitat;
    private KTButton pauseButton, dismissButton;
    private TalentedCat portraitCat;
    private CompoundTag portraitSource;

    public KittyHabitatScreen(KittyHabitatMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, KittyHabitatMenu.WIDTH, KittyHabitatMenu.HEIGHT);
        this.habitat = menu.getHabitat();
    }

    @Override
    protected Component bannerTitle() {
        return KTText.t("habitat.title", "KITTY PRODUCTION HABITAT");
    }

    private int rx() { return leftPos + 8 + LW + 4; }
    private int ry() { return topPos + 26; }

    @Override
    protected void init() {
        super.init();
        int bx = rx() + 5, bw = (RW - 12) / 2;
        dismissButton = addRenderableWidget(new KTButton(bx, ry() + 46, bw, 16, KTText.t("habitat.dismiss", "Dismiss"),
                b -> click(KittyHabitatMenu.BUTTON_DISMISS)).style(KTButton.Style.RED)
                .tip(KTText.t("habitat.dismiss.tip", "Release the housed cat beside the habitat")));
        pauseButton = addRenderableWidget(new KTButton(bx + bw + 2, ry() + 46, bw, 16, Component.empty(),
                b -> click(KittyHabitatMenu.BUTTON_PAUSE)).style(KTButton.Style.PURPLE).color(0xFFF3E8FF));
        updateButtons();
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private boolean hasWorker() {
        return habitat != null && (habitat.getAssignedCatUUID() != null || habitat.hasStoredCat());
    }

    private void updateButtons() {
        if (pauseButton == null) return;
        pauseButton.setMessage(menu.isPaused() ? KTText.t("habitat.resume", "Resume") : KTText.t("habitat.pause", "Pause"));
        dismissButton.enabled(hasWorker());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    /** For the client check. */
    public boolean showsCat() { return portraitCat != null; }

    /** The housed cat rebuilt from the synced NBT (or the live linked worker, if loaded nearby). */
    private TalentedCat portrait() {
        if (minecraft == null || minecraft.level == null) return null;
        CompoundTag stored = habitat.getStoredCatTag();
        if (stored != null && !stored.isEmpty()) {
            if (portraitCat == null || portraitSource != stored) {
                portraitSource = stored;
                portraitCat = ModEntities.TALENTED_CAT.get().create(minecraft.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
                if (portraitCat != null) {
                    // Minecraft 26.3 hands out entity IDs on the server only, and reading a missing one crashes the game.
                    // -1 is what its own spawner preview uses.
                    portraitCat.setId(-1);
                    CompoundTag copy = stored.copy();
                    copy.remove("UUID");
                    com.kittytalents.util.NbtCompat.loadEntity(portraitCat, copy);
                    portraitCat.setOrderedToSit(false);
                }
            }
            return portraitCat;
        }
        if (habitat.getAssignedCatUUID() != null) {
            for (Entity e : minecraft.level.entitiesForRendering()) {
                if (e instanceof TalentedCat cat && habitat.getAssignedCatUUID().equals(cat.getUUID())) return cat;
            }
        }
        return null;
    }

    @Override
    protected void drawPanels(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (habitat == null) return;
        Font font = this.font;
        int lx = leftPos + 8, ly = topPos + 26;

        // ---- Worker card
        KTTheme.inset(g, lx, ly, LW, PH);
        int textW = 64;
        if (hasWorker()) {
            int tierColor = habitat.getAssignedCatResourceTier().getColorValue() | 0xFF000000;
            g.text(font, fit(font, habitat.getAssignedCatName(), textW), lx + 6, ly + 6, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_GOLD), true);
            g.text(font, fit(font, habitat.getAssignedCatVariant().getDisplayName(), textW), lx + 6, ly + 16, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT), false);
            g.text(font, "Lv. " + habitat.getAssignedCatLevel() + (habitat.isAssignedCatFemale() ? " ♀" : " ♂"), lx + 6, ly + 26, com.kittytalents.client.gui.theme.KTColor.argb(habitat.isAssignedCatFemale() ? 0xFFF9A8D4 : 0xFF93C5FD), false);
            g.text(font, fit(font, habitat.getAssignedCatResourceTier().getDisplayName() + " tier", textW), lx + 6, ly + 36, com.kittytalents.client.gui.theme.KTColor.argb(tierColor), false);
        } else {
            g.text(font, KTText.s("habitat.no_worker", "No worker"), lx + 6, ly + 6, com.kittytalents.client.gui.theme.KTColor.argb(0xFFF87171), true);
            List<FormattedCharSequence> hint = font.split(KTText.t("habitat.no_worker.hint", "Use a Work Clipboard on the cat, then on the habitat."), textW);
            for (int i = 0; i < Math.min(3, hint.size()); i++) g.text(font, hint.get(i), lx + 6, ly + 18 + i * 10, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM), false);
        }
        int px = lx + 72, py = ly + 5, pw = 34, ph = 39;
        KTTheme.portrait(g, px, py, pw, ph);
        TalentedCat cat = portrait();
        if (cat != null) {
            CatPortrait.inBox(g, px + 4, py + 4, pw - 8, ph - 8, mouseX, mouseY, cat);
        } else {
            g.centeredText(font, "?", px + pw / 2, py + ph / 2 - 4, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM));
        }
        KTTheme.header(g, font, lx + 6, ly + 47, LW - 12, KTText.t("habitat.upgrades", "Upgrades"));
        g.text(font, KTText.s("habitat.supplies", "Supplies"), lx + 48, ly + 84, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM), false);

        // ---- Status card
        int rx = rx(), ry = ry();
        KTTheme.inset(g, rx, ry, RW, PH);
        Status st = menu.getStatus();
        int stColor = switch (st) {
            case WORKING -> 0xFF6EE7A0;
            case PAUSED, PAUSED_REDSTONE -> 0xFFFCD34D;
            default -> 0xFFF87171;
        };
        String label = KTText.s("habitat.status", "Status:") + " ";
        g.text(font, label, rx + 6, ry + 6, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM), false);
        List<FormattedCharSequence> stLines = font.split(Component.literal(
                KTText.s("habitat.status." + st.name().toLowerCase(java.util.Locale.ROOT), KittyHabitatBlockEntity.statusText(st, habitat.getAssignedCatResourceTier()))),
                RW - 12 - font.width(label));
        for (int i = 0; i < Math.min(2, stLines.size()); i++) {
            g.text(font, stLines.get(i), rx + 6 + font.width(label), ry + 6 + i * 10, com.kittytalents.client.gui.theme.KTColor.argb(stColor), false);
        }
        g.text(font, KTText.s("habitat.cycles", "Cycles: %s", menu.getTotalCycles()), rx + 6, ry + 27, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.TEXT_DIM), false);
        float frac = menu.getProgress() / (float) menu.getMaxProgress();
        KTTheme.bar(g, rx + 6, ry + 39, RW - 28, 5, frac, st == Status.WORKING ? 0xFF22C55E : 0xFF6B6760);
        ItemStack product = hasWorker() ? habitat.getAssignedCatResourceTier().getProductionResult() : ItemStack.EMPTY;
        if (habitat.hasSmelter()) product = KittyHabitatBlockEntity.smelted(habitat.getLevel(), product);
        if (!product.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate(rx + RW - 19, ry + 35);
            g.pose().scale(0.75F, 0.75F);
            g.item(product, 0, 0);
            g.pose().popMatrix();
        }
        // 5.0: trait, bond and neighbour modifiers. The combined speed sits after the cycle count; hover it (or the
        // worker card) for the list ("Shy: alone, +20%").
        List<String> mods = habitat.getModifierLines();
        if (!mods.isEmpty()) {
            int pct = Math.round((habitat.getSyncedSpeed() - 1.0F) * 100);
            String tag = (pct >= 0 ? "+" : "") + pct + "%";
            String cycles = KTText.s("habitat.cycles", "Cycles: %s", menu.getTotalCycles());
            g.text(font, tag, rx + 6 + font.width(cycles) + 6, ry + 27, com.kittytalents.client.gui.theme.KTColor.argb(pct >= 0 ? 0xFF86EFAC : 0xFFF87171), false);
            boolean overCycles = mouseX >= rx + 6 && mouseX < rx + RW - 6 && mouseY >= ry + 25 && mouseY < ry + 36;
            boolean overWorker = mouseX >= lx && mouseX < lx + LW && mouseY >= ly && mouseY < ly + 45;
            if (overCycles || overWorker) {
                java.util.List<Component> tip = new java.util.ArrayList<>();
                tip.add(KTText.t("habitat.mods", "Personality and bond").copy().withStyle(net.minecraft.ChatFormatting.GOLD));
                for (String m : mods) tip.add(Component.literal(m));
                g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
            }
        }
        KTTheme.header(g, font, rx + 6, ry + 66, RW - 12, KTText.t("habitat.outputs", "Outputs"));

        // 5.1.1: energy bar under the outputs. Hover it for the numbers.
        int fe = menu.getEnergy();
        boolean powered = fe >= KittyHabitatBlockEntity.energyPerTick();
        int ex = rx + 6, ey = topPos + 122, ew = RW - 12;
        KTTheme.bar(g, ex, ey, ew, 3, fe / (float) KittyHabitatBlockEntity.ENERGY_CAPACITY, powered ? 0xFF38BDF8 : 0xFF6B6760);
        if (mouseX >= ex && mouseX < ex + ew && mouseY >= ey - 2 && mouseY < ey + 5) {
            java.util.List<Component> tip = new java.util.ArrayList<>();
            tip.add(KTText.t("habitat.energy", "Energy").copy().withStyle(net.minecraft.ChatFormatting.AQUA));
            tip.add(Component.literal(String.format("%,d / %,d FE", fe, KittyHabitatBlockEntity.ENERGY_CAPACITY)));
            tip.add(powered
                    ? KTText.t("habitat.energy.on", "Double speed: uses 40 FE per tick.").copy().withStyle(net.minecraft.ChatFormatting.GREEN)
                    : KTText.t("habitat.energy.off", "No power: normal speed. Connect any FE cable or generator, any side.").copy().withStyle(net.minecraft.ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
        }
    }

    @Override
    protected void drawOverlay(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Faint placeholder in the empty food slot.
        var food = menu.slots.get(8);
        if (!food.hasItem()) {
            int fx = leftPos + food.x, fy = topPos + food.y;
            g.item(new ItemStack(Items.COOKED_COD), fx, fy);
            g.fill(fx, fy, fx + 16, fy + 16, com.kittytalents.client.gui.theme.KTColor.argb(0xB02A2A2E));
        }
        // 5.1: hovering an empty upgrade, food or catalyst slot says what goes in it.
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int i = menu.slots.indexOf(hoveredSlot);
            Component title, tip;
            if (i >= 0 && i <= 3) {
                title = KTText.t("habitat.slot.upgrade", "Upgrade slot");
                tip = KTText.t("habitat.slot.upgrade.tip", "Productivity Upgrades (speed and yield) or a Smelter Upgrade (ingots instead of raw ore).");
            } else if (i == KittyHabitatBlockEntity.SLOT_FOOD_IN) {
                title = KTText.t("habitat.slot.food", "Food");
                tip = KTText.t("habitat.slot.food.tip", "The worker eats from here, and producing uses it up: one food makes %s products for this tier, fewer the higher the tier. Fish, chicken and cat food all work.",
                    habitat.getAssignedCatResourceTier().cyclesPerFood());
            } else if (i == KittyHabitatBlockEntity.SLOT_CATALYST_IN) {
                title = KTText.t("habitat.slot.catalyst", "Catalyst");
                tip = KTText.t("habitat.slot.catalyst.tip", "A Resource or Catnip Catalyst, or the catalyst a Habitat recipe asks for (see JEI).");
            } else {
                return;
            }
            java.util.List<Component> lines = new java.util.ArrayList<>();
            lines.add(title.copy().withStyle(net.minecraft.ChatFormatting.GOLD));
            lines.add(tip.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    private static String fit(Font font, String s, int w) {
        return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("…")) + "…";
    }
}
