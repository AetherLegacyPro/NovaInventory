package com.NovaInv;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraftforge.client.event.MouseEvent;

@SideOnly(Side.CLIENT)
public final class NovaInventoryMouseScrollWheelHandler {
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void onMouseScroll(MouseEvent event) {
        if (event.dwheel == 0) {
            return;
        }

        Minecraft minecraft = FMLClientHandler.instance().getClient();

        //System.out.println("[NovaInventory] Wheel event: delta=" + event.dwheel + ", canceled=" + event.isCanceled() + ", screen=" + (minecraft == null || minecraft.currentScreen == null ? "null" : minecraft.currentScreen.getClass().getName()));

        if (minecraft == null || minecraft.currentScreen == null) {
            return;
        }

        GuiScreen screen = minecraft.currentScreen;
        if (screen instanceof GuiContainerCreative) {
            System.out.println("[NovaInventory] Ignoring wheel in creative GUI");
            return;
        }

        boolean handled = false;
        if (screen instanceof GuiInventoryOverwrite) {
            handled = ((GuiInventoryOverwrite)screen).handleNovaPageWheel(event.dwheel);

            System.out.println("[NovaInventory] Custom inventory wheel handled=" + handled);
        }
        else if (screen instanceof GuiContainer) {
            handled = GuiContainerInventoryPager.handleExternalWheel((GuiContainer)screen, event.dwheel);

            System.out.println("[NovaInventory] Generic inventory wheel handled=" + handled);
        }

        if (handled && event.isCancelable()) {
            event.setCanceled(true);
        }
    }
}