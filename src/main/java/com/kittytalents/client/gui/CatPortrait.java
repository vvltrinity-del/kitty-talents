package com.kittytalents.client.gui;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A live entity in a screen, standing on a point and looking at the mouse. Vanilla's version centres it in a box since 1.20.2. */
public final class CatPortrait {
    /** A menu's picture is being drawn: the cat shows even while you look through its eyes, where the world hides it. */
    public static boolean drawing;

    private CatPortrait() {}

    /**
     * The whole cat inside a box, looking at the mouse. Tail, ears and a held gun reach well past its body, and a ridden or
     * old cat is bigger than others: drawn at a fixed size, parts of it were cut off at the edge.
     */
    public static void inBox(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, TalentedCat cat) {
        float size = Math.max(1.0F, cat.getCatScale() * cat.getAgeScale()); // kittens stay small
        float shown = Math.min(h * 0.84F, w * 0.68F); // pixels per block of a grown cat
        int scale = Math.max(1, (int) (shown / size));
        g.enableScissor(x, y, x + w, y + h);
        drawing = true;
        int footX = x + w / 2, footY = y + h / 2 + (int) (shown * 0.44F);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, shown); // or its back end sinks behind the menu's background
        draw(g, footX, footY, scale, (float) footX - mouseX, footY - shown * 0.8F - mouseY, cat);
        g.pose().popPose();
        drawing = false;
        g.disableScissor();
    }

    /** {@code dx, dy}: from the mouse to the entity's eyes, in screen pixels. {@code scale}: pixels per block. */
    private static void draw(GuiGraphics g, int footX, int footY, int scale, float dx, float dy, LivingEntity entity) {
        float yaw = (float) Math.atan(dx / 40.0F), pitch = (float) Math.atan(dy / 40.0F);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(pitch * 20.0F * ((float) Math.PI / 180.0F));
        pose.mul(camera);
        float body = entity.yBodyRot, yRot = entity.getYRot(), xRot = entity.getXRot(), headO = entity.yHeadRotO, head = entity.yHeadRot;
        entity.yBodyRot = 180.0F + yaw * 20.0F;
        entity.setYRot(180.0F + yaw * 40.0F);
        entity.setXRot(-pitch * 20.0F);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();
        InventoryScreen.renderEntityInInventory(g, footX, footY, scale, new Vector3f(), pose, camera, entity);
        entity.yBodyRot = body;
        entity.setYRot(yRot);
        entity.setXRot(xRot);
        entity.yHeadRotO = headO;
        entity.yHeadRot = head;
    }
}
