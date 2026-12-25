package com.kittytalents.client.gui;

import com.kittytalents.ability.CatAbilities;
import com.kittytalents.client.cinematics.CatEmoteScreen;
import com.kittytalents.client.cinematics.KittyTalentsSettingsScreen;
import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.client.twine.ClientTwineState;
import com.kittytalents.client.twine.TwineInput;
import com.kittytalents.compat.curios.CuriosCompat;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Tap buttons for everything that otherwise needs a key, for touchscreens. A small panel on the right edge with the
 * world visible beside it; while Twined it holds the cat's moves and stays open.
 */
public class TouchPadScreen extends Screen {
    private static final int W = 96, ROW = 21;
    /** The Twined cat, or null. */
    private final TalentedCat cat;
    private final boolean twined = ClientTwineState.isTwined();
    private int px, py, ph, rows;

    public TouchPadScreen(@javax.annotation.Nullable TalentedCat cat) {
        super(KTText.t("touch.title", "PAWS"));
        this.cat = cat;
    }

    @Override
    protected void init() {
        rows = 0;
        px = width - W - 8;
        Minecraft mc = Minecraft.getInstance();
        int count = cat != null ? (cat.hasEquippedGun() ? 9 : 8) : CuriosCompat.isLoaded() ? 6 : 5;
        ph = 26 + count * ROW + 3;
        py = Math.max(2, (height - ph) / 2);
        if (cat != null) {
            ability(cat.getAbilitySlot1(), TwineInput.Tap.ABILITY_1);
            ability(cat.getAbilitySlot2(), TwineInput.Tap.ABILITY_2);
            ability(cat.getAbilitySlot3(), TwineInput.Tap.ABILITY_3);
            ability(cat.getAbilityUltimate(), TwineInput.Tap.ULTIMATE).style(KTButton.Style.GOLD);
            if (cat.hasEquippedGun()) row(KTText.t("touch.reload", "Reload"), () -> TwineInput.tap(TwineInput.Tap.RELOAD));
            row(KTText.t("touch.dodge", "Dodge"), () -> TwineInput.tap(TwineInput.Tap.DODGE));
            row(KTText.t("touch.synergy", "Team synergy"), () -> TwineInput.tap(TwineInput.Tap.SYNERGY));
            row(KTText.t("touch.untwine", "Untwine"), () -> { TwineInput.tap(TwineInput.Tap.UNTWINE); onClose(); }).style(KTButton.Style.PURPLE);
        } else {
            row(KTText.t("touch.whistle", "Whistle"), () -> { onClose(); TwineInput.openWhistle(mc); }).icon(new ItemStack(ModItems.KITTY_WHISTLE.get()));
            row(KTText.t("touch.emotes", "Emotes"), () -> mc.setScreen(new CatEmoteScreen(null))).icon(new ItemStack(Items.CAKE));
            row(KTText.t("touch.twine", "Twine"), () -> { TwineInput.tap(TwineInput.Tap.TWINE); onClose(); }).style(KTButton.Style.PURPLE)
                    .tip(KTText.t("touch.twine.tip", "Look at your cat, then tap"));
            if (CuriosCompat.isLoaded()) row(KTText.t("touch.curios", "Curios"), () -> { onClose(); CuriosCompat.openScreen(); });
            row(KTText.t("touch.settings", "Settings"), () -> mc.setScreen(new KittyTalentsSettingsScreen(null)));
        }
        row(KTText.t("touch.close", "Close"), this::onClose).style(KTButton.Style.RED);
    }

    private KTButton row(Component label, Runnable action) {
        return addRenderableWidget(new KTButton(px + 6, py + 24 + rows++ * ROW, W - 12, 18, label, b -> action.run()));
    }

    private KTButton ability(String id, TwineInput.Tap tap) {
        var ability = id == null || id.isEmpty() ? null : CatAbilities.get(id);
        return row(ability == null ? KTText.t("touch.empty", "(empty)") : Component.literal(ability.getDisplayName()), () -> TwineInput.tap(tap))
                .enabled(ability != null);
    }

    @Override
    public void tick() {
        if (twined != ClientTwineState.isTwined()) onClose(); // the session ended (or began) underneath
    }

    /** Nothing behind the panel: the world stays visible. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        KTTheme.frame(g, px, py, W, ph);
        KTTheme.banner(g, font, px + 5, py + 5, W - 10, 14, title);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
