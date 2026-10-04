package com.NovaInv;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

public class InventoryOverhaulArmorSlot extends Slot {
    private final int armorType;
    private final EntityPlayer player;

    public InventoryOverhaulArmorSlot(IInventory inventory, int inventorySlot, int x, int y, int armorType, EntityPlayer player) {
        super(inventory, inventorySlot, x, y);
        this.armorType = armorType;
        this.player = player;
    }

    @Override
    public int getSlotStackLimit() {
        return 1;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return stack != null && stack.getItem().isValidArmor(stack, this.armorType, this.player);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getBackgroundIconIndex() {
        return ItemArmor.func_94602_b(this.armorType);
    }
}