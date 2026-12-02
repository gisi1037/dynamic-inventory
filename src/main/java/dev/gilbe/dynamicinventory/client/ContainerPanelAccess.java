package dev.gilbe.dynamicinventory.client;

public interface ContainerPanelAccess {

    /** Framework-owned screens can supply the shared controller without a native background decorator. */
    DetachedChestPanel dynamicinventory$floating();

    void dynamicinventory$floating(DetachedChestPanel panel);

    java.util.List<net.minecraft.client.gui.GuiButton> dynamicinventory$buttons();

    NativeInventoryPanel dynamicinventory$panel();

    void dynamicinventory$panel(NativeInventoryPanel panel);

    int dynamicinventory$width();

    int dynamicinventory$height();

    int dynamicinventory$left();

    int dynamicinventory$top();

    boolean dynamicinventory$draggingItems();

    net.minecraft.inventory.Slot dynamicinventory$hoveredSlot();

    net.minecraft.inventory.Slot dynamicinventory$slotAt(int x, int y);

    void dynamicinventory$itemTooltip(net.minecraft.item.ItemStack stack, int x, int y);

    void dynamicinventory$textTooltip(java.util.List<String> text, int x, int y);

    void dynamicinventory$bounds(int width, int height, int left, int top);
}
