package dev.gilbe.dynamicinventory.compat;

import net.minecraft.inventory.Container;

import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;

/** Exact Gendustry machine hosts using BDLib's shared container and screen. */
public final class GendustryCompatibility {

    private static final String PREFIX = "dynamicinventory:gendustry/";

    private enum Host {

        ADVANCED_MUTATRON("advanced-mutatron", "advmutatron", "MutatronAdv", 10),
        APIARY("apiary", "apiary", "Apiary", 15),
        EXTRACTOR("extractor", "extractor", "Extractor", 2),
        IMPRINTER("imprinter", "imprinter", "Imprinter", 4),
        LIQUIFIER("liquifier", "liquifier", "Liquifier", 1),
        MUTAGEN_PRODUCER("mutagen-producer", "mproducer", "MutagenProducer", 1),
        MUTATRON("mutatron", "mutatron", "Mutatron", 4),
        REPLICATOR("replicator", "replicator", "Replicator", 2),
        SAMPLER("sampler", "sampler", "Sampler", 4),
        TRANSPOSER("transposer", "transposer", "Transposer", 4);

        final String id, container, gui;
        final int nativeSlots;

        Host(String id, String machine, String suffix, int machineSlots) {
            String owner = "net.bdew.gendustry.machines." + machine;
            this.id = PREFIX + id;
            container = owner + ".Container" + suffix;
            gui = owner + ".Gui" + suffix;
            nativeSlots = 36 + machineSlots;
        }
    }

    private GendustryCompatibility() {}

    static boolean supportedVersion() {
        return IntegrationProfile.selected()
            .usesRelease29Adapters() && OptionalInventoryAdapters.reviewedVersion("gendustry")
            && OptionalInventoryAdapters.reviewedVersion("bdlib");
    }

    static void registerInventoryAdapters() {
        for (Host host : Host.values()) InventoryUi.register(
            InventoryUiAdapter.builder(host.id, host.container)
                .gui(host.gui)
                .expectedNativeSlots(host.nativeSlots)
                .layout(NativeMachineAdapters.LAYOUT)
                .compatibilityRevision(2)
                .nativeTransfers()
                .build());
    }

    static boolean panelHost(InventoryUiAdapter adapter, String container) {
        for (Host host : Host.values()) if (host.container.equals(container) && host.id.equals(adapter.getId())
            && host.container.equals(adapter.getContainerClassName())
            && host.gui.equals(adapter.getGuiClassName())) return true;
        return false;
    }

    public static boolean handles(Container container) {
        InventoryUiAdapter adapter = InventoryUi.findAdapter(container);
        return adapter != null && panelHost(
            adapter,
            container.getClass()
                .getName());
    }
}
