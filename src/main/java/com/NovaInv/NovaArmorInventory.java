package com.NovaInv;

import java.lang.reflect.Field;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

//Backhand had issues where the ID for the boots slot was the same as the offhand...
public final class NovaArmorInventory implements IInventory {
    private static final Field ARMOR_INVENTORY_FIELD = findField(InventoryPlayer.class, "armorInventory", "field_70460_b");

    private final InventoryPlayer playerInventory;

    public NovaArmorInventory(InventoryPlayer playerInventory) {
        this.playerInventory = playerInventory;
    }

    private ItemStack[] getContents() {
        try {
            return (ItemStack[])ARMOR_INVENTORY_FIELD.get(this.playerInventory);
        }
        catch (IllegalAccessException exception) {
            throw new RuntimeException("[NovaInventory] Could not access armorInventory", exception);
        }
    }

    @Override
    public int getSizeInventory() {
        return 4;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        ItemStack[] contents = this.getContents();
        return slot >= 0 && slot < contents.length ? contents[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack[] contents = this.getContents();
        ItemStack stack = this.getStackInSlot(slot);

        if (stack == null) {
            return null;
        }

        if (stack.stackSize <= amount) {
            contents[slot] = null;
            this.markDirty();
            return stack;
        }

        ItemStack result = stack.splitStack(amount);

        if (stack.stackSize <= 0) {
            contents[slot] = null;
        }

        this.markDirty();
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack[] contents = this.getContents();
        ItemStack stack = this.getStackInSlot(slot);

        if (slot >= 0 && slot < contents.length) {
            contents[slot] = null;
        }

        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        ItemStack[] contents = this.getContents();

        if (slot < 0 || slot >= contents.length) {
            return;
        }

        contents[slot] = stack;

        if (stack != null && stack.stackSize > this.getInventoryStackLimit()) {
            stack.stackSize = this.getInventoryStackLimit();
        }

        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "container.armor";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public void markDirty() {
        this.playerInventory.markDirty();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return player != null && player.inventory == this.playerInventory;
    }

    @Override
    public void openInventory() {
    }

    @Override
    public void closeInventory() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return stack != null;
    }

    private static Field findField(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
            catch (NoSuchFieldException ignored) {
            }
        }

        throw new RuntimeException("[NovaInventory] Could not find InventoryPlayer.armorInventory");
    }
}
