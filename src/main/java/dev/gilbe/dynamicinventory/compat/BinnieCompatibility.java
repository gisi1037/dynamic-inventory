package dev.gilbe.dynamicinventory.compat;

import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;

/** Inventory support for the Genetics Acclimatiser, which uses Binnie's shared screen. */
final class BinnieCompatibility {

    private static final String ID = "dynamicinventory:binnie/acclimatiser";
    private static final String CONTAINER = "dev.gilbe.dynamicinventory.compat.binnie.AcclimatiserContainer";
    private static final String CRAFT_GUI = "binnie/core/craftgui/minecraft/";
    private static final String WINDOW = CRAFT_GUI + "Window";
    private static final String GUI = "binnie.core.craftgui.minecraft.GuiCraftGUI";

    private BinnieCompatibility() {}

    static boolean supported() {
        return IntegrationProfile.selected()
            .usesRelease29Adapters() && Loader.isModLoaded("Genetics")
            && Loader.isModLoaded("BinnieCore")
            && Contract.SUPPORTED;
    }

    private static final class Contract {

        private static final boolean SUPPORTED = matches();

        private static boolean matches() {
            String container = CRAFT_GUI + "ContainerCraftGUI";
            var constructor = ModBytecode.method(
                ModBytecode.read(WINDOW),
                "(FFLnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/inventory/IInventory;Lcpw/mods/fml/relauncher/Side;)V",
                "<init>");
            var draw = ModBytecode
                .method(ModBytecode.read(CRAFT_GUI + "GuiCraftGUI"), "(IIF)V", "func_73863_a", "drawScreen");
            var initialize = ModBytecode
                .method(ModBytecode.read("binnie/genetics/craftgui/WindowAcclimatiser"), "()V", "initialiseClient");
            // The native slots are preallocated in the order this window creates them.
            return ModBytecode.calls(constructor, container, "<init>", "(L" + WINDOW + ";)V") == 1
                && ModBytecode.calls(draw, WINDOW, "render", "()V") == 1
                && ModBytecode.calls(draw, WINDOW, "setMousePosition", "(II)V") == 1
                && ModBytecode.method(
                    ModBytecode.read(container),
                    "(L" + CRAFT_GUI + "InventoryType;I)Lnet/minecraft/inventory/Slot;",
                    "getOrCreateSlot") != null
                && ModBytecode.calls(
                    initialize,
                    CRAFT_GUI + "control/ControlSlot",
                    "assign",
                    "(Lnet/minecraft/nbt/NBTTagList;L" + CRAFT_GUI
                        + "InventoryType;I)L"
                        + CRAFT_GUI
                        + "control/ControlSlot;")
                    == 1
                && ModBytecode.calls(
                    initialize,
                    CRAFT_GUI + "control/ControlSlotArray",
                    "create",
                    "(Lnet/minecraft/nbt/NBTTagList;L" + CRAFT_GUI
                        + "InventoryType;[I)L"
                        + CRAFT_GUI
                        + "control/ControlSlotArray;")
                    == 3
                && ModBytecode.calls(
                    initialize,
                    CRAFT_GUI + "control/ControlPlayerInventory",
                    "create",
                    "(Lnet/minecraft/nbt/NBTTagList;)L" + CRAFT_GUI + "control/ControlPlayerInventory;") == 1;
        }
    }

    static void registerInventoryAdapters() {
        InventoryUi.register(
            InventoryUiAdapter.builder(ID, CONTAINER)
                .gui(GUI)
                .expectedNativeSlots(48)
                .layout(NativeMachineAdapters.LAYOUT)
                .compatibilityRevision(2)
                .nativeTransfers()
                .build());
    }

    static boolean panelHost(InventoryUiAdapter adapter, String container) {
        return CONTAINER.equals(container) && ID.equals(adapter.getId())
            && CONTAINER.equals(adapter.getContainerClassName())
            && GUI.equals(adapter.getGuiClassName());
    }
}
