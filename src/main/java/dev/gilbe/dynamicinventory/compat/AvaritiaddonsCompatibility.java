package dev.gilbe.dynamicinventory.compat;

import dev.gilbe.dynamicinventory.api.InventoryTransfers;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;
import dev.gilbe.dynamicinventory.api.NativeUiLayout;

/** Avaritiaddons-owned integrations. Keep compressed/infinity chest behavior distinct. */
public final class AvaritiaddonsCompatibility {

    private static final String PACKAGE = "wanion.avaritiaddons.block.";
    private static final String COMPRESSED = PACKAGE + "chest.compressed.";
    private static final String INFINITY = PACKAGE + "chest.infinity.";
    private static final String AUTO_CRAFTER = PACKAGE + "extremeautocrafter.";
    public static final String COMPRESSED_GUI = COMPRESSED + "GuiCompressedChest";
    public static final String INFINITY_GUI = INFINITY + "GuiInfinityChest";
    public static final String AUTO_CRAFTER_GUI = AUTO_CRAFTER + "GuiExtremeAutoCrafter";
    private static final String INFINITY_CONTAINER = INFINITY + "ContainerInfinityChest";
    public static final int INFINITY_STORAGE_SLOTS = 9 * 27;
    private static final String COMPRESSED_ID = "dynamicinventory:discovered/guicompressedchest";
    private static final String INFINITY_ID = "dynamicinventory:avaritiaddons/infinity_chest";
    private static final String AUTO_CRAFTER_ID = "dynamicinventory:avaritiaddons/extreme_auto_crafter";
    private static final NativeUiLayout CHEST_LAYOUT = NativeUiLayout.builder()
        .topPadding(0)
        .minimumHeaderHeight(0)
        .backgroundInset(0)
        .build();

    private AvaritiaddonsCompatibility() {}

    public static void registerInventoryAdapters() {
        InventoryUi.register(
            InventoryUiAdapter.builder(COMPRESSED_ID, COMPRESSED + "ContainerCompressedChest")
                .gui(COMPRESSED_GUI)
                .compatibilityRevision(2)
                .layout(CHEST_LAYOUT)
                .extraTransfers(InventoryTransfers.toNativeSlots())
                .build());
        InventoryUi.register(
            InventoryUiAdapter.builder(INFINITY_ID, INFINITY_CONTAINER)
                .gui(INFINITY_GUI)
                .compatibilityRevision(2)
                .expectedNativeSlots(INFINITY_STORAGE_SLOTS + 36)
                .layout(CHEST_LAYOUT)
                .extraTransfers((container, player, id, binding) -> container.transferStackInSlot(player, id))
                .build());
        InventoryUi.register(
            InventoryUiAdapter.builder(AUTO_CRAFTER_ID, AUTO_CRAFTER + "ContainerExtremeAutoCrafter")
                .gui(AUTO_CRAFTER_GUI)
                .compatibilityRevision(2)
                .expectedNativeSlots(2 * 81 + 1 + 36)
                .layout(CHEST_LAYOUT)
                .extraTransfers((container, player, id, binding) -> container.transferStackInSlot(player, id))
                .build());
    }

    static boolean panelHost(InventoryUiAdapter adapter, String container) {
        return container.equals(adapter.getContainerClassName()) && switch (adapter.getId()) {
            case COMPRESSED_ID -> container.equals(COMPRESSED + "ContainerCompressedChest")
                && COMPRESSED_GUI.equals(adapter.getGuiClassName());
            case INFINITY_ID -> container.equals(INFINITY_CONTAINER) && INFINITY_GUI.equals(adapter.getGuiClassName());
            case AUTO_CRAFTER_ID -> container.equals(AUTO_CRAFTER + "ContainerExtremeAutoCrafter")
                && AUTO_CRAFTER_GUI.equals(adapter.getGuiClassName());
            default -> false;
        };
    }

}
