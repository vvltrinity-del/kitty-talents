package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.registry.ModItems;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The Cat Field Guide: topics on the left, what to know about them on the right. */
public class FieldGuideScreen extends Screen {
    private static final int LIST_W = 130, ROW_H = 20, ROW_GAP = 2;
    private record Topic(Component title, Component text, ItemStack icon) {}

    private final Topic[] TIERS = {
            new Topic(KTText.t("guide.start", "Your First Cat"), KTText.t("guide.start.text",
                    "Give a tamed cat a Catnip Treat to make it a Talented Cat. Treats raise its level, and every level gives talent points. Right-click it with a stick to open its menu."), new ItemStack(ModItems.CATNIP_TREAT.get())),
            new Topic(KTText.t("guide.care", "Food, Sleep, Mood"), KTText.t("guide.care.text",
                    "A cat needs food, sleep and you. Fill a food bowl, give it a bed and pet it: sneak and right-click with an empty hand. A happy cat hits harder. A neglected one sulks and ignores you for a while."), new ItemStack(Items.COD)),
            new Topic(KTText.t("guide.bond", "Bond"), KTText.t("guide.bond.text",
                    "Petting, feeding, playing and fighting side by side build your bond, up to level 10. After two weeks without care it slowly drops. It never drops while you are offline."), new ItemStack(Items.POPPY)),
            new Topic(KTText.t("guide.talents", "Talents"), KTText.t("guide.talents.text",
                    "Spend points in the Talents tab. The last rank of a talent also unlocks its mastery. A Catnip Respec Elixir gives the points back."), new ItemStack(Items.EXPERIENCE_BOTTLE)),
            new Topic(KTText.t("guide.modes", "Modes and Whistle"), KTText.t("guide.modes.text",
                    "Follow, stay, guard, wander and more: change the mode in the cat's Home tab, or command all your cats at once with the Kitty Whistle."), new ItemStack(ModItems.KITTY_WHISTLE.get())),
            new Topic(KTText.t("guide.gear", "Gear and Pack"), KTText.t("guide.gear.text",
                    "Cats wear armor and hold weapons. Diamond needs rank 1 of the matching talent, netherite rank 3. The Kitty Pack talent lets a cat carry things."), new ItemStack(Items.IRON_CHESTPLATE)),
            new Topic(KTText.t("guide.twine", "Twine"), KTText.t("guide.twine.text",
                    "Look at your cat and press Z to see through its eyes and move as the cat. Your body sleeps somewhere safe. Press Z or U to come back."), new ItemStack(Items.ENDER_EYE)),
            new Topic(KTText.t("guide.riding", "Riding"), KTText.t("guide.riding.text",
                    "With Feline Steed you can ride your cat. Right-click it with an empty hand. At rank 5 there is room for a friend behind you."), new ItemStack(Items.SADDLE)),
            new Topic(KTText.t("guide.carry", "Carry and Rescue"), KTText.t("guide.carry.text",
                    "Press K to carry a cat on your head. A downed cat can't fight or be healed by petting: revive it, or carry it to its bed."), new ItemStack(ModItems.CAT_CARRIER.get())),
            new Topic(KTText.t("guide.loot", "Loot"), KTText.t("guide.loot.text",
                    "A cat with Paw Retriever picks up what you kill while you fight. Things you already carry go to you, the rest into its pack."), new ItemStack(Items.LEAD)),
            new Topic(KTText.t("guide.jobs", "Jobs"), KTText.t("guide.jobs.text",
                    "Cats can farm, fish, mine, cook and more. Link one to a Work Station with the Work Clipboard, pick a job in its Home tab and clock it in."), new ItemStack(ModItems.KITTY_WORK_CLIPBOARD.get())),
            new Topic(KTText.t("guide.breeding", "Kittens"), KTText.t("guide.breeding.text",
                    "Two cats and Breeding Catnip make a kitten, after a while. A warm incubator with food and catnip helps. The tier chart shows which parents give which tier."), new ItemStack(ModItems.BREEDING_CATNIP.get()))};

    private Topic selected = TIERS[0];
    private int scroll;
    private int px, py, pw, ph;

    public FieldGuideScreen() {
        super(KTText.t("guide.title", "CAT FIELD GUIDE"));
    }

    private int listY() { return py + 28; }
    private int listH() { return ph - 36; }
    private int visibleRows() { return Math.max(1, (listH() - 10) / (ROW_H + ROW_GAP)); }
    private int maxScroll() { return Math.max(0, TIERS.length - visibleRows()); }

    @Override
    protected void init() {
        pw = Math.min(440, width - 20);
        ph = Math.min(244, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int x = px + 13, w = LIST_W - 10 - 6, y = listY() + 5;
        int end = Math.min(TIERS.length, scroll + visibleRows());
        for (int i = scroll; i < end; i++) {
            Topic t = TIERS[i];
            addRenderableWidget(new KTButton(x, y + (i - scroll) * (ROW_H + ROW_GAP), w, ROW_H,
                    t.title(), b -> {
                selected = t;
                rebuild();
            }).icon(t.icon()).left().selected(t == selected));
        }
        int dx = px + 8 + LIST_W + 6, dw = pw - LIST_W - 22;
        addRenderableWidget(new KTButton(dx + dw - 66, py + ph - 30, 60, 18, KTText.t("codex.close", "Close"), b -> onClose())
                .style(KTButton.Style.RED));
    }

    private final com.kittytalents.client.gui.theme.DragScroll drag = new com.kittytalents.client.gui.theme.DragScroll();

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !(mouseX < px + 8 + LIST_W && mouseY >= listY())) return super.mouseDragged(event, dragX, dragY);
        int rows = drag.rows(dragY, ROW_H + ROW_GAP);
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
        Font font = this.font;
        KTTheme.frame(g, px, py, pw, ph);
        KTTheme.banner(g, font, px + 6, py + 6, pw - 12, 16, title);

        // Tier list
        int lx = px + 8, ly = listY(), lh = listH();
        KTTheme.inset(g, lx, ly, LIST_W, lh);
        if (maxScroll() > 0) {
            int trackX = lx + LIST_W - 8, trackY = ly + 5, trackH = lh - 10;
            g.fill(trackX, trackY, trackX + 3, trackY + trackH, com.kittytalents.client.gui.theme.KTColor.argb(0x66000000));
            int thumbH = Math.max(12, trackH * visibleRows() / TIERS.length);
            int thumbY = trackY + (trackH - thumbH) * scroll / maxScroll();
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, com.kittytalents.client.gui.theme.KTColor.argb(KTTheme.GOLD_EDGE));
        }

        // Details
        int dx = lx + LIST_W + 6, dw = pw - LIST_W - 22, tx = dx + 8, tw = dw - 16;
        KTTheme.inset(g, dx, ly, dw, lh);
        KTTheme.header(g, font, tx, ly + 7, tw, selected.title());
        wrap(g, font, selected.text(), tx, ly + 21, tw, KTTheme.TEXT);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    /** Draws wrapped text; returns the y below it. */
    private static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
        List<FormattedCharSequence> lines = font.split(text, w);
        for (FormattedCharSequence line : lines) {
            g.text(font, line, x, y, com.kittytalents.client.gui.theme.KTColor.argb(color), false);
            y += 10;
        }
        return y;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
