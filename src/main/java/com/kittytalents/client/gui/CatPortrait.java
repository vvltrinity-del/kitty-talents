package com.kittytalents.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A live entity in a screen, standing on a point and looking at the mouse. Vanilla's version centres it in a box since 1.20.2. */
public final class CatPortrait {
    private CatPortrait() {}

    /** {@code dx, dy}: from the mouse to the entity's eyes, in screen pixels. {@code scale}: pixels per block. */
    public static void draw(GuiGraphics g, int footX, int footY, int scale, float dx, float dy, LivingEntity entity) {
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
