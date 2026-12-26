package com.kittytalents.client.gui;

import com.kittytalents.client.gui.theme.KTButton;
import com.kittytalents.client.gui.theme.KTText;
import com.kittytalents.client.gui.theme.KTTheme;
import com.kittytalents.config.KittyTalentsClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.ScreenEvent;

/** The small paw button in the player's inventory that opens and closes the {@link PawPanel}. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class TouchButtons {
    private TouchButtons() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) return;
        if (!KittyTalentsClientConfig.SPEC.isLoaded() || !KittyTalentsClientConfig.SHOW_TOUCH_BUTTON.get()) return;
        event.addListener(new Paw((AbstractContainerScreen<?>) event.getScreen()));
    }

    /** Before vanilla, which would capture the mouse again. */
    @SubscribeEvent
    public static void onMouseButton(net.minecraftforge.client.event.InputEvent.MouseButton.Pre event) {
        if (PawPanel.mouse(event.getButton(), event.getAction() != org.lwjgl.glfw.GLFW.GLFW_RELEASE)) event.setCanceled(true);
    }

    private static final class Paw extends KTButton {
        /** Four toes and a pad: x, y, width, height. */
        private static final int[][] PAW = {{0, 4, 2, 3}, {3, 1, 2, 3}, {7, 1, 2, 3}, {10, 4, 2, 3}, {4, 6, 4, 1}, {3, 7, 6, 3}, {2, 9, 8, 2}};
        private final AbstractContainerScreen<?> screen;

        Paw(AbstractContainerScreen<?> screen) {
            super(0, 0, 18, 18, Component.empty(), b -> {
                screen.onClose(); // drops what the cursor holds back into the inventory
                PawPanel.toggle();
            });
            this.screen = screen;
            tip(KTText.t("touch.open", "Kitty Talents buttons"));
            place();
        }

        /** Right of the recipe book button; the creative inventory has no room inside, so left of its frame. */
        private void place() {
            boolean creative = screen instanceof CreativeModeInventoryScreen;
            setPosition(screen.getGuiLeft() + (creative ? -22 : 128), screen.getGuiTop() + (creative ? 4 : 61));
        }

        /** The recipe book moves the inventory sideways. */
        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            place();
            super.renderWidget(g, mouseX, mouseY, partialTick);
            int x = getX() + 3, y = getY() + 3;
            for (int[] r : PAW) g.fill(x + r[0], y + r[1], x + r[0] + r[2], y + r[1] + r[3], KTTheme.TEXT_GOLD);
        }
    }
}
