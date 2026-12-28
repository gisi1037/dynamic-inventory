package dev.gilbe.dynamicinventory.compat.ae2;

import net.minecraft.client.gui.inventory.GuiContainer;

import appeng.api.storage.data.IAEFluidStack;
import appeng.client.gui.implementations.GuiMEMonitorable;
import appeng.client.gui.slots.VirtualMEMonitorableSlot;
import appeng.client.gui.slots.VirtualMEPinSlot;
import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.FluidSlotsView;
import dev.gilbe.dynamicinventory.client.NativeInventoryPanel;
import dev.gilbe.dynamicinventory.mixins.appliedenergistics2.AeFluidGuiAccess;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

public final class AeFluidInput {

    private AeFluidInput() {}

    public static boolean press(GuiContainer screen, int x, int y) {
        if (!(screen instanceof GuiMEMonitorable terminal) || !(terminal instanceof AeFluidGuiAccess slots))
            return false;
        ContainerPanelAccess position = (ContainerPanelAccess) screen;
        NativeInventoryPanel panel = position.dynamicinventory$panel();
        // AE2 paints virtual slots in the native terminal frame, which can move independently of the outer GUI.
        int localX = x - (panel == null ? position.dynamicinventory$left() : panel.nativeHeaderLeft()) + 1;
        int localY = y - (panel == null ? position.dynamicinventory$top() : panel.nativeHeaderTop()) + 1;
        var virtualSlots = slots.dynamicinventory$virtualSlots();
        for (int index = virtualSlots.size() - 1; index >= 0; index--) {
            var slot = virtualSlots.get(index);
            if (!slot.isHovered(localX, localY)) continue;
            if (slot instanceof VirtualMEMonitorableSlot && !(slot instanceof VirtualMEPinSlot)
                && slot.getAEStack() instanceof IAEFluidStack fluid
                && fluid.getStackSize() > 0) {
                return FluidSlotsView.beginExternal(
                    0,
                    new Source(
                        "",
                        "",
                        fluid.copy()
                            .setStackSize(1)
                            .getFluidStack()));
            }
            return false;
        }
        return false;
    }
}
