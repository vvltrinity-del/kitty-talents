package com.kittytalents.mixin.client;

import com.kittytalents.client.gui.CatPortrait;
import com.kittytalents.client.twine.ClientTwineState;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** The inventory shows who you are: while Twined, the cat. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
    @WrapMethod(method = "extractEntityInInventoryFollowsMouse")
    private static void kt$twinedCat(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int size, float offsetY, float mouseX, float mouseY, LivingEntity entity, Operation<Void> original) {
        Minecraft mc = Minecraft.getInstance();
        var cat = entity == mc.player ? ClientTwineState.activeCat(mc) : null;
        if (cat != null) {
            CatPortrait.drawing = true;
            original.call(g, x0, y0, x1, y1, (int) (size * 1.1F), 0.08F, mouseX, mouseY, cat);
            CatPortrait.drawing = false;
        } else original.call(g, x0, y0, x1, y1, size, offsetY, mouseX, mouseY, entity);
    }
}
