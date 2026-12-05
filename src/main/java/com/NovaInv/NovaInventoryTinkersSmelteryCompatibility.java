package com.NovaInv;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

public final class NovaInventoryTinkersSmelteryCompatibility {
    private NovaInventoryTinkersSmelteryCompatibility() {
    }

    public static void afterConstructor(Object containerObject) {
        if (!(containerObject instanceof Container)) {
            return;
        }

        NovaInventoryTinkersConstructCompatibility.afterSlotsBuilt(containerObject);
        Container container = (Container)containerObject;

        //System.out.println("[NovaInventory] Smeltery expanded: slots=" + NovaContainerBridge.getInventorySlots(container).size());
    }

    public static boolean isCapacityUnchanged(Object containerObject) {
        try {
            Field sizeField = findField(containerObject.getClass(), "smelterySize");
            Field logicField = findField(containerObject.getClass(), "logic");
            int originalCapacity = sizeField.getInt(containerObject);

            Object logic = logicField.get(containerObject);
            if (logic == null) {
                return false;
            }

            Method capacityMethod = logic.getClass().getMethod("getBlockCapacity");
            int currentCapacity = ((Number)capacityMethod.invoke(logic)).intValue();
            return originalCapacity == currentCapacity;
        }
        catch (ReflectiveOperationException exception) {
            throw new RuntimeException("[NovaInventory] Could not check Smeltery capacity", exception);
        }
    }

    public static boolean mergeItemStack(Object containerObject, Object stackObject, int startIndex, int endIndex, boolean reverseDirection) {
        if (!(containerObject instanceof Container) || !(stackObject instanceof ItemStack)) {
            return false;
        }

        return NovaContainerBridge.mergeItemStack((Container)containerObject, (ItemStack)stackObject, startIndex, endIndex, reverseDirection);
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
                current = current.getSuperclass();
            }
        }

        throw new NoSuchFieldException(owner.getName() + "." + name);
    }
}
