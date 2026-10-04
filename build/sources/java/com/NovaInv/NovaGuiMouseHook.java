package com.NovaInv;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import org.lwjgl.input.Mouse;

//This is used, ignore the viewer saying it is not
//Had to add this so the scrollbar would work in the inventory with QuickHotBar
public final class NovaGuiMouseHook {
    private NovaGuiMouseHook() {
    }

    public static void handleMouseInput(Object screenObject) {
        if (!(screenObject instanceof GuiScreen)) {
            return;
        }

        GuiScreen screen = (GuiScreen)screenObject;
        if (!(screen instanceof GuiContainer)) {
            return;
        }

        if (screen instanceof GuiInventoryOverwrite) {
            return;
        }

        if (screen instanceof GuiContainerCreative) {
            return;
        }

        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }

        boolean handled = GuiContainerInventoryPager.handleExternalWheel((GuiContainer)screen, wheel);
        if (handled) {
            System.out.println("[NovaInventory] Changed inventory page in " + screen.getClass().getName());
        }
    }
}