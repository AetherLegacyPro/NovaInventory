package com.NovaInv;

import java.lang.reflect.Field;
import java.util.List;
import org.lwjgl.input.Keyboard;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.MouseEvent;

    @SideOnly(Side.CLIENT)
    public class QuickHotbarExtentionHandler {
        private static final int ITEMS_PER_ROW = 9;
        private static final int VANILLA_MAIN_SIZE = 36;

        private static boolean reflectionInitialized;
        private static boolean quickHotbarAvailable;

        private static Field clientSettingsField;
        private static Field scrollingKeyField;
        private static Field rowModeField;
        private static Field reverseScrollingField;
        private static Field numberScrollingField;

        //This class allows the pagescroller to cycle through the second page of the inventory
        @SubscribeEvent(priority = EventPriority.HIGH, receiveCanceled = false)
        public void onMouseScroll(MouseEvent event) {
            if (event.dwheel == 0) {
                return;
            }

            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft == null || minecraft.currentScreen != null || minecraft.thePlayer == null || minecraft.playerController == null) {
                return;
            }

            InventoryPlayer inventory = minecraft.thePlayer.inventory;
            if (inventory == null || inventory.mainInventory == null) {
                return;
            }

            if (inventory.mainInventory.length <= VANILLA_MAIN_SIZE) {
                return;
            }

            Object settings = getQuickHotbarSettings();
            if (settings == null) {
                return;
            }

            try {
                int scrollingKey = scrollingKeyField.getInt(settings);
                boolean numberScrollingEnabled = numberScrollingField.getBoolean(settings);
                int numberColumn = getHeldNumberColumn(numberScrollingEnabled);
                boolean modifierHeld = Keyboard.isKeyDown(scrollingKey);

                if (!modifierHeld && numberColumn < 0) {
                    return;
                }

                boolean rowMode = rowModeField.getBoolean(settings);
                boolean reverseScrolling = reverseScrollingField.getBoolean(settings);

                if (numberColumn >= 0) {
                    rowMode = false;
                }

                if (event.dwheel < 0) {
                    inventory.changeCurrentItem(1);
                } else {
                    inventory.changeCurrentItem(-1);
                }

                boolean directionUp = event.dwheel > 0;

                if (reverseScrolling) {
                    directionUp = !directionUp;
                }

                int rowCount = inventory.mainInventory.length / ITEMS_PER_ROW;
                if (rowCount <= 1) {
                    return;
                }

                if (rowMode) {
                    rotateAllRows(minecraft, rowCount, directionUp);
                } else {
                    int column;

                    if (numberColumn >= 0) {
                        column = numberColumn;
                    } else {
                        column = getCurrentColumn(inventory, directionUp, reverseScrolling);
                    }

                    rotateColumn(minecraft, rowCount, column, directionUp);
                }

                if (event.isCancelable()) {
                    event.setCanceled(true);
                }
            }
            catch (Throwable throwable) {
                System.err.println("[NovaInventory] Quick Hotbar compatibility handler failed");
                throwable.printStackTrace();
            }
        }

         //Rotates all inventory rows.
         //Vanilla:
         //0, 1, 2, 3
         //NovaInventory:
         //0, 1, 2, 3, 4, 5, 6

        private static void rotateAllRows(Minecraft minecraft, int rowCount, boolean directionUp) {
            if (directionUp) {
                for (int row = 0; row < rowCount - 1; ++row) {
                    swapRows(minecraft, row, row + 1);
                }
            } else {
                for (int row = rowCount - 1; row > 0; --row) {
                    swapRows(minecraft, row, row - 1);
                }
            }
        }

        private static void rotateColumn(Minecraft minecraft, int rowCount, int column, boolean directionUp) {
            if (column < 0 || column >= ITEMS_PER_ROW) {
                return;
            }

            if (directionUp) {
                for (int row = 0; row < rowCount - 1; ++row) {
                    swapInventoryIndexes(minecraft, row * ITEMS_PER_ROW + column, (row + 1) * ITEMS_PER_ROW + column);
                }
            } else {
                for (int row = rowCount - 1; row > 0; --row) {
                    swapInventoryIndexes(minecraft, row * ITEMS_PER_ROW + column, (row - 1) * ITEMS_PER_ROW + column);
                }
            }
        }

        private static void swapRows(Minecraft minecraft, int rowA, int rowB) {
            for (int column = 0; column < ITEMS_PER_ROW; ++column) {
                swapInventoryIndexes(minecraft, rowA * ITEMS_PER_ROW + column, rowB * ITEMS_PER_ROW + column);
            }
        }

        private static void swapInventoryIndexes(Minecraft minecraft, int inventoryIndexA, int inventoryIndexB) {
            InventoryPlayer inventory = minecraft.thePlayer.inventory;

            if (inventoryIndexA < 0 || inventoryIndexA >= inventory.mainInventory.length || inventoryIndexB < 0 || inventoryIndexB >= inventory.mainInventory.length) {
                return;
            }

            int containerSlotA = findContainerSlot(minecraft, inventoryIndexA);
            int containerSlotB = findContainerSlot(minecraft, inventoryIndexB);

            if (containerSlotA < 0 || containerSlotB < 0) {
                System.err.println("[NovaInventory] Could not map Quick Hotbar indexes " + inventoryIndexA + " and " + inventoryIndexB);

                return;
            }

            minecraft.playerController.windowClick(0, containerSlotA, 0, 0, minecraft.thePlayer);
            minecraft.playerController.windowClick(0, containerSlotB, 0, 0, minecraft.thePlayer);
            minecraft.playerController.windowClick(0, containerSlotA, 0, 0, minecraft.thePlayer);
        }

        private static int findContainerSlot(Minecraft minecraft, int inventoryIndex) {
            Container container = minecraft.thePlayer.inventoryContainer;
            InventoryPlayer playerInventory = minecraft.thePlayer.inventory;

            if (container == null || playerInventory == null) {
                return -1;
            }

            List slots = NovaContainerBridge.getInventorySlots(container);

            for (int containerIndex = 0; containerIndex < slots.size(); ++containerIndex) {
                Object object = slots.get(containerIndex);
                if (!(object instanceof Slot)) {
                    continue;
                }

                Slot slot = (Slot)object;
                if (slot.inventory == playerInventory && slot.getSlotIndex() == inventoryIndex) {
                    return containerIndex;
                }
            }

            return -1;
        }

        private static int getCurrentColumn(InventoryPlayer inventory, boolean directionUp, boolean reverseScrolling) {
            int column = inventory.currentItem;

            if ((!reverseScrolling && !directionUp) || (reverseScrolling && directionUp)){
                ++column;

                if (column >= ITEMS_PER_ROW) {
                    column = 0;
                }
            } else {
                --column;

                if (column < 0) {
                    column = ITEMS_PER_ROW - 1;
                }
            }

            return column;
        }

        private static int getHeldNumberColumn(boolean enabled) {
            if (!enabled) {
                return -1;
            }

            for (int keyCode = 2; keyCode <= 10; ++keyCode) {
                if (Keyboard.isKeyDown(keyCode)) {
                    return keyCode - 2;
                }
            }

            return -1;
        }

        //Allows mod to load without QuickHotbar
        private static Object getQuickHotbarSettings() {
            if (!reflectionInitialized) {
                initializeReflection();
            }

            if (!quickHotbarAvailable) {
                return null;
            }

            try {
                return clientSettingsField.get(null);
            }
            catch (Throwable throwable) {
                return null;
            }
        }

        private static void initializeReflection() {
            reflectionInitialized = true;

            try {
                Class<?> modClass = Class.forName("com.kulttuuri.quickhotbar.QuickHotbarMod", false, QuickHotbarExtentionHandler.class.getClassLoader());

                clientSettingsField = findField(modClass, "clientSettings");

                Object settings = clientSettingsField.get(null);
                if (settings == null) {
                    return;
                }

                Class<?> settingsClass = settings.getClass();

                scrollingKeyField = findField(settingsClass, "SCROLLING_KEY");
                rowModeField = findField(settingsClass, "CURRENT_SWITCH_MODE_ROW");
                reverseScrollingField = findField(settingsClass, "REVERSE_MOUSEWHEEL_SCROLLING");
                numberScrollingField = findField(settingsClass, "ENABLE_NUMBER_SCROLLING");
                quickHotbarAvailable = true;

                System.out.println("[NovaInventory] Quick Hotbar compatibility enabled");
            }
            catch (Throwable ignored) {
                quickHotbarAvailable = false;
            }
        }

        private static Field findField(Class<?> owner, String name) throws NoSuchFieldException {
            Class<?> current = owner;

            while (current != null) {
                try {
                    Field field = current.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                }
                catch (NoSuchFieldException ignored) {
                }

                current = current.getSuperclass();
            }

            throw new NoSuchFieldException(owner.getName() + "." + name);
        }
    }
