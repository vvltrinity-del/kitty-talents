package com.kittytalents.client.gui;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** A live cat in a screen. */
public final class CatPortrait {
    /** A menu's picture is being drawn: the cat shows even while you look through its eyes, where the world hides it. */
    public static boolean drawing;

    private CatPortrait() {}

    /**
     * The whole cat inside a box, looking at the mouse. Tail, ears and a held gun reach well past its body, and a ridden or
     * old cat is bigger than others: drawn at a fixed size, parts of it were cut off at the edge.
     */
    public static void inBox(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, TalentedCat cat) {
        float size = Math.max(1.0F, cat.getCatScale() * cat.getScale()); // kittens stay small
        float shown = Math.min(h * 0.84F, w * 0.68F); // pixels per block of a grown cat
        int scale = Math.max(1, (int) (shown / size));
        g.enableScissor(x, y, x + w, y + h);
        drawing = true;
        int footX = x + w / 2, footY = y + h / 2 + (int) (shown * 0.44F);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, shown); // or its back end sinks behind the menu's background
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, footX, footY, scale, (float) footX - mouseX, footY - shown * 0.8F - mouseY, cat);
        g.pose().popPose();
        drawing = false;
        g.disableScissor();
    }
}
