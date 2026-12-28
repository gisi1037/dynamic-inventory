package dev.gilbe.dynamicinventory.compat;

import java.util.Locale;

import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;

/** OpenComputers uses matching names for the container and its DynamicGuiContainer screen. */
final class OpenComputersCompatibility {

    private static final String CONTAINER = "li.cil.oc.common.container.";
    private static final String GUI = "li.cil.oc.client.gui.";
    private static final String[] HOSTS = { "Adapter", "Assembler", "Case", "Charger", "Database", "Disassembler",
        "DiskDrive", "Drone", "Printer", "Rack", "Raid", "Relay", "Robot", "Server", "Switch", "Tablet" };

    private OpenComputersCompatibility() {}

    private static String id(String name) {
        return "dynamicinventory:opencomputers/" + name.toLowerCase(Locale.ROOT);
    }

    static void registerInventoryAdapters() {
        if (!Loader.isModLoaded("OpenComputers")) return;
        String base = CONTAINER.replace('.', '/');
        if (ModBytecode.method(ModBytecode.read(base + "Player"), "(II)V", "addPlayerInventorySlots") == null) return;
        for (String name : HOSTS) {
            var type = ModBytecode.read(base + name);
            if (type == null || !(base + "Player").equals(type.superName)) continue;
            // Keep registration identical on dedicated servers without inspecting any client classes.
            if (type.methods.stream()
                .noneMatch(
                    method -> "<init>".equals(method.name)
                        && ModBytecode.calls(method, type.name, "addPlayerInventorySlots", "(II)V") == 1))
                continue;
            InventoryUi.register(
                InventoryUiAdapter.builder(id(name), CONTAINER + name)
                    .gui(GUI + name)
                    .compatibilityRevision(2)
                    .nativeTransfers()
                    .build());
        }
    }

    static boolean panelHost(InventoryUiAdapter adapter, String container) {
        if (!container.startsWith(CONTAINER) || !container.equals(adapter.getContainerClassName())) return false;
        for (String name : HOSTS) {
            if (container.equals(CONTAINER + name) && id(name).equals(adapter.getId())
                && (GUI + name).equals(adapter.getGuiClassName())) return true;
        }
        return false;
    }
}
