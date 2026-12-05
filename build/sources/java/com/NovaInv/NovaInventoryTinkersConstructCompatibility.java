package com.NovaInv;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import java.util.List;

public final class NovaInventoryTinkersConstructCompatibility {
    private static final int EXTRA_START = 36;
    private static final int EXTRA_END = 63;
    private static final int HIDDEN_X = -10000;
    private static final int HIDDEN_Y = -10000;

    private NovaInventoryTinkersConstructCompatibility() {
    }

    public static void afterSlotsBuilt(Object containerObject) {
        if (!(containerObject instanceof Container)) {
            return;
        }

        Container container = (Container)containerObject;
        List slots = NovaContainerBridge.getInventorySlots(container);
        InventoryPlayer playerInventory = null;

        for (Object object : slots) {
            if (object instanceof Slot) {
                Slot slot = (Slot)object;
                if (slot.inventory instanceof InventoryPlayer) {
                    playerInventory = (InventoryPlayer)slot.inventory;
                    break;
                }
            }
        }

        if (playerInventory == null) {
            return;
        }

        if (playerInventory.mainInventory.length < EXTRA_END) {
            return;
        }

        for (int inventoryIndex = EXTRA_START; inventoryIndex < EXTRA_END; ++inventoryIndex) {
            if (hasPlayerSlot(container, playerInventory, inventoryIndex)) {
                continue;
            }

            NovaContainerBridge.addSlot(container, new Slot(playerInventory, inventoryIndex, HIDDEN_X, HIDDEN_Y));
        }
    }

    private static boolean hasPlayerSlot(Container container, InventoryPlayer playerInventory, int inventoryIndex) {
        List slots = NovaContainerBridge.getInventorySlots(container);
        for (Object object : slots) {
            if (!(object instanceof Slot)) {
                continue;
            }

            Slot slot = (Slot)object;
            if (slot.inventory == playerInventory && slot.getSlotIndex() == inventoryIndex) {
                return true;
            }
        }

        return false;
    }

    public static void afterSimpleContainerBuilt(Object containerObject) {
        if (!(containerObject instanceof Container)) {
            return;
        }

        Container container = (Container)containerObject;
        String className = container.getClass().getName();
        boolean supported = "tconstruct.tools.inventory.PartCrafterContainer".equals(className) || "tconstruct.tools.inventory.PatternShaperContainer".equals(className) || "tconstruct.tools.inventory.PatternChestContainer".equals(className);
        if (!supported) {
            return;
        }

        afterSlotsBuilt(containerObject);
    }
}
