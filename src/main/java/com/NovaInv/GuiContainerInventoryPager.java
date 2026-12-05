package com.NovaInv;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import cpw.mods.fml.common.Loader;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import org.lwjgl.input.Mouse;
import net.minecraft.client.gui.inventory.GuiContainerCreative;

public final class GuiContainerInventoryPager {
    //Container slot layout:
    //--------------------------
    //0        crafting output
    //1 - 4    crafting grid
    //5 - 8    armor
    //9 - 62   expanded main inventory
    //63 - 71  hotbar

    //Most of the calls and variables here are copied directly from the vanilla class
    private static final int MAIN_PAGE_SIZE = 27;

    private static final int PAGE_0_START = 9;
    private static final int PAGE_0_END = 36;

    private static final int PAGE_1_START = 36;
    private static final int PAGE_1_END = 63;

    private static final int HIDDEN_X = -10000;
    private static final int HIDDEN_Y = -10000;

    private static final int SCROLLBAR_WIDTH = 162;
    private static final int SCROLLBAR_HEIGHT = 2;
    private static final int SCROLLBAR_CLICK_PADDING = 5;

    private static final Map<Slot, int[]> ORIGINAL_SLOT_POSITIONS = Collections.synchronizedMap(new WeakHashMap<Slot, int[]>());
    private static final Map<Container, Boolean> SYNCED_CONTAINERS = Collections.synchronizedMap(new WeakHashMap<Container, Boolean>());

    private static Field inventorySlotsField;
    private static Field guiLeftField;
    private static Field guiTopField;

    private static final int SCROLLBAR_X_OFFSET = -1;
    private static final int SCROLLBAR_Y_OFFSET = 0;

    private GuiContainerInventoryPager() {
    }

    private static boolean isArchaicFixLoaded()
    {
        return Loader.isModLoaded("archaicfix");
    }

    public static void updateSlots(GuiContainer gui) {
        if (gui == null) {
            return;
        }

        //Hides second page of the inventory if ArchaicFix is installed
        if (isArchaicFixLoaded() && isCreativeGui(gui)) {
            hideExtraSlotsInCreative(gui);
            return;
        }

        if (isExcludedGui(gui)) {
            return;
        }

        Container container = getContainer(gui);
        if (container == null) {
            return;
        }


        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        List<Slot> page1 = getPlayerSlots(container, PAGE_1_START, PAGE_1_END);

        if (page0.size() != MAIN_PAGE_SIZE || page1.size() != MAIN_PAGE_SIZE) {
            return;
        }

        if (!SYNCED_CONTAINERS.containsKey(container)) {
            syncPageToServer(InventoryPageState.getPage());
            SYNCED_CONTAINERS.put(container, Boolean.TRUE);
        }

        captureOriginalPositions(page0);

        int page = InventoryPageState.getPage();

        for (int i = 0; i < MAIN_PAGE_SIZE; i++) {
            Slot page0Slot = page0.get(i);
            Slot page1Slot = page1.get(i);

            int[] original = getOriginalPosition(page0Slot);

            int originalX = original[0];
            int originalY = original[1];

            if (page == 0) {
                page0Slot.xDisplayPosition = originalX;
                page0Slot.yDisplayPosition = originalY;

                page1Slot.xDisplayPosition = HIDDEN_X;
                page1Slot.yDisplayPosition = HIDDEN_Y;
            } else {
                page1Slot.xDisplayPosition = originalX;
                page1Slot.yDisplayPosition = originalY;

                page0Slot.xDisplayPosition = HIDDEN_X;
                page0Slot.yDisplayPosition = HIDDEN_Y;
            }
        }
    }

    private static void hideExtraSlotsInCreative(GuiContainer gui) {
        if (!isArchaicFixLoaded()) {
            return;
        }

        Container container = getContainer(gui);

        if (container == null) {
            return;
        }

        List slots = NovaContainerBridge.getInventorySlots(container);

        // 0-8    crafting/armor
        // 9-35   page 0
        // 36-44  hotbar
        // 45-71  page 1
        // 72     delete slot

        if (slots.size() < 72) {
            return;
        }

        for (int i = 0; i < 9; ++i) {
            int containerSlot = 36 + i;

            if (containerSlot >= slots.size()) {
                break;
            }

            Object object = slots.get(containerSlot);
            if (object instanceof Slot) {
                Slot slot = (Slot)object;
                slot.xDisplayPosition = 9 + i * 18;
                slot.yDisplayPosition = 112;
            }
        }

        //Hides page 1, otherwise vanilla thinks they are more hotbar slots or something, causes issues without this...
        for (int containerSlot = 45; containerSlot < 72 && containerSlot < slots.size(); ++containerSlot) {
            Object object = slots.get(containerSlot);
            if (object instanceof Slot) {
                Slot slot = (Slot)object;
                slot.xDisplayPosition = HIDDEN_X;
                slot.yDisplayPosition = HIDDEN_Y;
            }
        }
    }

    public static void drawScrollbar(GuiContainer gui) {
        if (gui == null || isCreativeGui(gui) || isExcludedGui(gui) || !hasPagedInventory(gui)) {
            return;
        }

        if (!hasPagedInventory(gui)) {
            return;
        }

        Container container = getContainer(gui);
        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        if (page0.size() != MAIN_PAGE_SIZE) {
            return;
        }

        captureOriginalPositions(page0);

        int left = getGuiLeft(gui);
        int top = getGuiTop(gui);

        Slot row3First = page0.get(18);
        int[] original = getOriginalPosition(row3First);

        int trackX = left + original[0] - 1;
        int trackY = top + original[1] + 18;

        Gui.drawRect(trackX, trackY, trackX + SCROLLBAR_WIDTH, trackY + SCROLLBAR_HEIGHT, 0xFF202020);

        int thumbWidth = SCROLLBAR_WIDTH / 2;
        int thumbX = trackX;

        if (InventoryPageState.getPage() == 1) {
            thumbX = trackX + thumbWidth;
        }

        Gui.drawRect(thumbX, trackY - 1, thumbX + thumbWidth, trackY + SCROLLBAR_HEIGHT + 1, 0xFFAAAAAA);
        Gui.drawRect(thumbX + 1, trackY, thumbX + thumbWidth - 1, trackY + SCROLLBAR_HEIGHT, 0xFFFFFFFF);
    }

    public static boolean mouseClicked(GuiContainer gui, int mouseX, int mouseY, int button) {
        if (gui == null || isCreativeGui(gui) || isExcludedGui(gui) || button != 0 || !hasPagedInventory(gui)) {
            return false;
        }

        if (!hasPagedInventory(gui)) {
            return false;
        }

        if (isMouseOverScrollbar(gui, mouseX, mouseY)) {
            setPageFromMouse(gui, mouseX);
            updateSlots(gui);
            return true;
        }

        return false;
    }

    //Use mousewheel to easily switch from both inventory screens
    public static void handleMouseInput(GuiContainer gui) {
        if (gui == null || isCreativeGui(gui) || isExcludedGui(gui) || !hasPagedInventory(gui)) {
            return;
        }

        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }

        //System.out.println("[NovaInventory] Generic GUI wheel handler: " + gui.getClass().getName());

        int page = InventoryPageState.getPage();
        if (wheel < 0) {
            page++;
        } else {
            page--;
        }

        if (page < 0) {
            page = 0;
        }

        if (page > 1) {
            page = 1;
        }

        if (page == InventoryPageState.getPage()) {
            return;
        }

        setPage(page);
        updateSlots(gui);
    }

    private static boolean hasPagedInventory(GuiContainer gui) {
        Container container = getContainer(gui);
        if (container == null) {
            return false;
        }

        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        List<Slot> page1 = getPlayerSlots(container, PAGE_1_START, PAGE_1_END);

        return page0.size() == MAIN_PAGE_SIZE && page1.size() == MAIN_PAGE_SIZE;
    }

    private static List<Slot> getPlayerSlots(Container container, int startInclusive, int endExclusive) {
        List<Slot> result = new ArrayList<Slot>();

        if (container == null) {
            return result;
        }

        List slots = NovaContainerBridge.getInventorySlots(container);
        for (int wanted = startInclusive; wanted < endExclusive; ++wanted) {
            Slot found = null;

            for (int i = 0; i < slots.size(); ++i) {
                Object object = slots.get(i);

                if (!(object instanceof Slot)) {
                    continue;
                }

                Slot slot = (Slot)object;
                if (slot.inventory instanceof InventoryPlayer && slot.getSlotIndex() == wanted) {
                    found = slot;
                    break;
                }
            }

            if (found != null) {
                result.add(found);
            }
        }

        return result;
    }

    private static void captureOriginalPositions(List<Slot> page0) {
        for (int i = 0; i < page0.size(); i++) {
            Slot slot = page0.get(i);

            if (!ORIGINAL_SLOT_POSITIONS.containsKey(slot)) {
                if (slot.xDisplayPosition != HIDDEN_X && slot.yDisplayPosition != HIDDEN_Y) {
                    ORIGINAL_SLOT_POSITIONS.put(slot, new int[] {slot.xDisplayPosition, slot.yDisplayPosition});
                }
            }
        }
    }

    private static int[] getOriginalPosition(Slot slot) {
        int[] original = ORIGINAL_SLOT_POSITIONS.get(slot);
        if (original != null) {
            return original;
        }

        return new int[] {slot.xDisplayPosition, slot.yDisplayPosition};
    }

    private static boolean isMouseOverScrollbar(GuiContainer gui, int mouseX, int mouseY) {
        Container container = getContainer(gui);
        if (container == null) {
            return false;
        }

        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        if (page0.size() != MAIN_PAGE_SIZE) {
            return false;
        }

        captureOriginalPositions(page0);

        int trackX = getScrollbarTrackX(gui);
        int trackY = getScrollbarTrackY(gui);

        return mouseX >= trackX && mouseX < trackX + SCROLLBAR_WIDTH && mouseY >= trackY - SCROLLBAR_CLICK_PADDING && mouseY < trackY + SCROLLBAR_HEIGHT + SCROLLBAR_CLICK_PADDING;
    }

    private static void setPageFromMouse(GuiContainer gui, int mouseX) {
        Container container = getContainer(gui);
        if (container == null) {
            return;
        }

        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        if (page0.size() != MAIN_PAGE_SIZE) {
            return;
        }

        captureOriginalPositions(page0);

        int trackX = getScrollbarTrackX(gui);
        int relativeX = mouseX - trackX;

        if (relativeX < SCROLLBAR_WIDTH / 2) {
            setPage(0);
        } else {
            setPage(1);
        }
    }

    private static void setPage(int page) {
        if (page < 0) {
            page = 0;
        }

        if (page > 1) {
            page = 1;
        }

        InventoryPageState.setPage(page);
        syncPageToServer(page);
    }

    private static void syncPageToServer(int page) {
        try {
            //This allows for shift clicking to prioritize the tab open first
            NovaInventory.NETWORK.sendToServer(new PacketInventoryPage(page));
        }
        catch (Throwable ignored) {

        }
    }

    private static boolean isExcludedGui(GuiContainer gui) {
        if (gui == null) {
            return true;
        }

        if (gui instanceof GuiContainerCreative) {
            return true;
        }

        if (gui instanceof GuiInventoryOverwrite) {
            return true;
        }

        String className = gui.getClass().getName();
        if ("com.NovaInv.GuiContainerCreativeOverwrite".equals(className)) {
            return true;
        }

        //If Battlegear/Backhand is installed, use vanilla GuiInventory so the GUI is altered correctly from the other mod
        if (gui instanceof net.minecraft.client.gui.inventory.GuiInventory) {
            boolean preserveOriginalGui = NovaInventoryQuickHotBarANDBackhandCompatibility.isBackhandFamilyPresent() || Loader.isModLoaded("aether_legacy");
            return !preserveOriginalGui;
        }

        return false;
    }

    public static boolean handleExternalWheel(GuiContainer gui, int wheel) {
        if (gui == null || wheel == 0) {
            return false;
        }

        if (gui instanceof GuiContainerCreative || gui instanceof GuiInventoryOverwrite) {
            return false;
        }

        if (!hasPagedInventory(gui)) {
            return false;
        }

        int oldPage = InventoryPageState.getPage();

        int newPage = wheel < 0 ? 1 : 0;
        if (newPage == oldPage) {
            return false;
        }

        setPage(newPage);
        updateSlots(gui);

        return true;
    }

    private static Container getContainer(GuiContainer gui) {
        try {
            if (inventorySlotsField == null) {
                inventorySlotsField = findField(GuiContainer.class, new String[] {"inventorySlots", "field_147002_h"});
                inventorySlotsField.setAccessible(true);
            }

            return (Container)inventorySlotsField.get(gui);
        }
        catch (Throwable t) {
            return null;
        }
    }

    private static int getGuiLeft(GuiContainer gui) {
        try {
            if (guiLeftField == null) {
                guiLeftField = findField(GuiContainer.class, new String[] {"guiLeft", "field_147003_i"});
                guiLeftField.setAccessible(true);
            }

            return guiLeftField.getInt(gui);
        }
        catch (Throwable t) {
            return 0;
        }
    }

    private static int getGuiTop(GuiContainer gui) {
        try {
            if (guiTopField == null) {
                guiTopField = findField(GuiContainer.class, new String[] {"guiTop", "field_147009_r"});
                guiTopField.setAccessible(true);
            }

            return guiTopField.getInt(gui);
        }
        catch (Throwable t) {
            return 0;
        }
    }

    private static Field findField(Class clazz, String[] names) throws NoSuchFieldException {
        for (int i = 0; i < names.length; i++) {
            try {
                return clazz.getDeclaredField(names[i]);
            }
            catch (NoSuchFieldException ignored) {
            }
        }

        throw new NoSuchFieldException("Could not find field in " + clazz.getName());
    }

    private static int getScrollbarTrackX(GuiContainer gui) {
        Container container = getContainer(gui);
        if (container == null) {
            return 0;
        }

        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        if (page0.size() != MAIN_PAGE_SIZE) {
            return 0;
        }

        captureOriginalPositions(page0);
        int left = getGuiLeft(gui);
        Slot row3First = page0.get(18);
        int[] original = getOriginalPosition(row3First);

        return left + original[0] + SCROLLBAR_X_OFFSET;
    }

    private static int getScrollbarTrackY(GuiContainer gui) {
        Container container = getContainer(gui);
        if (container == null) {
            return 0;
        }

        List<Slot> page0 = getPlayerSlots(container, PAGE_0_START, PAGE_0_END);
        if (page0.size() != MAIN_PAGE_SIZE) {
            return 0;
        }

        captureOriginalPositions(page0);
        int top = getGuiTop(gui);
        Slot row3First = page0.get(18);
        int[] original = getOriginalPosition(row3First);

        return top + original[1] + 18 + SCROLLBAR_Y_OFFSET;
    }

    private static boolean isCreativeGui(GuiContainer gui) {
        return gui != null && gui.getClass() == net.minecraft.client.gui.inventory.GuiContainerCreative.class;
    }
}
