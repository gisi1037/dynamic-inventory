package dev.gilbe.dynamicinventory.compat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;

import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.DynamicInventory;
import dev.gilbe.dynamicinventory.api.InventoryUiAdapter;
import dev.gilbe.dynamicinventory.api.NativeUiLayout;
import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;
import dev.gilbe.dynamicinventory.network.ServerInventoryGate;

/** Opt-in exact native candidates. Reviewed and addon adapters retain priority. */
public final class ExperimentalInventoryUiAdapters {

    private static final NativeUiLayout LAYOUT = NativeUiLayout.builder()
        .fixedPlayerColumns(9)
        .maximumVisibleRows(3)
        .followMachineMode(false)
        .build();
    private static final Map<String, Entry> ENTRIES = new HashMap<>();

    private ExperimentalInventoryUiAdapters() {}

    public static List<InventoryUiAdapter> initialize(List<InventoryUiAdapter> reviewed) {
        if (!Boolean.getBoolean("dynamicinventory.experimentalInventoryInterfaces")) return Collections.emptyList();
        var profile = IntegrationProfile.selected();
        if (profile != IntegrationProfile.RELEASE_2_9_1 && profile != IntegrationProfile.RELEASE_2_9_2)
            return Collections.emptyList();
        Set<String> loadedJars = new HashSet<>();
        for (var mod : Loader.instance()
            .getActiveModList())
            if (mod.getSource() != null) loadedJars.add(
                mod.getSource()
                    .getName());
        Set<String> explicitClasses = new HashSet<>();
        for (InventoryUiAdapter adapter : reviewed) explicitClasses.add(adapter.getContainerClassName());
        String resource = "/experimental-inventory-uis/" + profile.profileName() + ".tsv";
        var stream = ExperimentalInventoryUiAdapters.class.getResourceAsStream(resource);
        if (stream == null) throw new IllegalStateException("Missing " + resource);
        List<InventoryUiAdapter> added = new ArrayList<>();
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] fields = line.split("\t");
                if (fields.length != 3) throw new IllegalStateException("Malformed entry in " + resource);
                if (!loadedJars.contains(fields[0]) || explicitClasses.contains(fields[1])) continue;
                String id = "dynamicinventory:experimental/" + fields[1].toLowerCase(Locale.ROOT)
                    .replace('$', '/');
                Entry entry = ENTRIES.get(fields[1]);
                if (entry == null) {
                    var adapter = InventoryUiAdapter.builder(id, fields[1])
                        .gui(fields[2])
                        .layout(LAYOUT)
                        // An unknown native transfer callback may interpret an appended slot ID as a machine slot.
                        .extraTransfers((container, player, slot, binding) -> null)
                        .build();
                    entry = new Entry(adapter);
                    ENTRIES.put(fields[1], entry);
                    added.add(adapter);
                }
                entry.screens.add(fields[2]);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + resource, e);
        }
        DynamicInventory.LOG.info("Loaded {} experimental native inventory declarations", added.size());
        return added;
    }

    public static InventoryUiAdapter find(Container container) {
        if (ENTRIES.isEmpty()) return null;
        Entry entry = ENTRIES.get(
            container.getClass()
                .getName());
        if (entry == null) return null;
        if (ContainerInventoryRegion.of(container) != null) return entry.adapter;
        InventoryPlayer owner = plainPlayerSlots(container);
        if (owner == null) return null;
        if (owner.player instanceof EntityPlayerMP player && player.playerNetServerHandler != null
            && ServerInventoryGate.of(player)
                .usesOriginalExperimentalWindows())
            return null;
        return entry.adapter;
    }

    /** A native screen that lacks the standard player region keeps its original opening path. */
    private static InventoryPlayer plainPlayerSlots(Container container) {
        InventoryPlayer owner = null;
        long seen = 0;
        for (Slot slot : container.inventorySlots) {
            if (!(slot.inventory instanceof InventoryPlayer inventory)) continue;
            if (owner != null && inventory != owner) return null;
            owner = inventory;
            int logical = InventoryLayout.of(inventory)
                .ordinaryIndex(slot.getSlotIndex());
            if (logical < 0) continue;
            if (logical >= InventoryLayout.LEGACY_MAIN_SLOTS || slot.getClass() != Slot.class) return null;
            long bit = 1L << logical;
            if ((seen & bit) != 0) return null;
            seen |= bit;
        }
        return seen == (1L << InventoryLayout.LEGACY_MAIN_SLOTS) - 1 ? owner : null;
    }

    public static boolean available() {
        return !ENTRIES.isEmpty();
    }

    public static NativeUiLayout layout(InventoryUiAdapter adapter, Class<?> screen) {
        Entry entry = ENTRIES.get(adapter.getContainerClassName());
        return entry != null && entry.adapter == adapter && entry.screens.contains(screen.getName()) ? LAYOUT : null;
    }

    public static boolean contains(InventoryUiAdapter adapter) {
        if (adapter == null) return false;
        Entry entry = ENTRIES.get(adapter.getContainerClassName());
        return entry != null && entry.adapter == adapter;
    }

    private static final class Entry {

        private final InventoryUiAdapter adapter;
        private final Set<String> screens = new HashSet<>();

        private Entry(InventoryUiAdapter adapter) {
            this.adapter = adapter;
        }
    }
}
