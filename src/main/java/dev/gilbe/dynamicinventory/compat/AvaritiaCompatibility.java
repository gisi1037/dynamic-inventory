package dev.gilbe.dynamicinventory.compat;

import dev.gilbe.dynamicinventory.api.InventoryTransferPolicy;
import dev.gilbe.dynamicinventory.api.InventoryTransfers;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;

/** Exact Avaritia 1.100 machine and crafting screens. */
public final class AvaritiaCompatibility {

    private enum Host {

        WORKBENCH("workbench", "ContainerCustomWorkbench", "net.minecraft.client.gui.inventory.GuiCrafting", 46),
        DIRE("dire-crafting", "ContainerExtremeCrafting", GUI_PACKAGE + "GUIExtremeCrafting", 118),
        COMPRESSOR("compressor", "ContainerCompressor", GUI_PACKAGE + "GUICompressor", 38),
        COLLECTOR("neutron", "ContainerNeutron", GUI_PACKAGE + "GUINeutron", 37);

        final String id, container, gui;
        final int slots;

        Host(String name, String container, String gui, int slots) {
            id = "dynamicinventory:avaritia/" + name;
            this.container = GUI_PACKAGE + container;
            this.gui = gui;
            this.slots = slots;
        }
    }

    private static final String GUI_PACKAGE = "fox.spiteful.avaritia.gui.";

    private AvaritiaCompatibility() {}

    public static void registerInventoryAdapters() {
        for (Host host : Host.values()) {
            // The compressor checks its recipe registry during shift-click. The collector is output-only,
            // and both crafting containers move player stacks between storage and the hotbar.
            InventoryTransferPolicy transfers = host == Host.COMPRESSOR ? NativeMachineAdapters.nativeThenHotbar()
                : InventoryTransfers.toHotbar();
            InventoryUi.register(
                InventoryUiAdapter.builder(host.id, host.container)
                    .gui(host.gui)
                    .expectedNativeSlots(host.slots)
                    .layout(NativeMachineAdapters.LAYOUT)
                    .compatibilityRevision(3)
                    .extraTransfers(transfers)
                    .build());
        }
    }

    static boolean panelHost(InventoryUiAdapter adapter, String container) {
        for (Host host : Host.values()) if (host.container.equals(container) && host.id.equals(adapter.getId())
            && host.container.equals(adapter.getContainerClassName())
            && host.gui.equals(adapter.getGuiClassName())) return true;
        return false;
    }
}
