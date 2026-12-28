package dev.gilbe.dynamicinventory.compat;

import java.util.LinkedHashMap;
import java.util.Map;

import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.DynamicInventory;

/** Stable fixtures use their pins. Rolling profiles can also qualify against reviewed integration classes. */
public final class PackCompatibility {

    private static final Map<String, String> OPTIONAL_BRIDGES = new LinkedHashMap<>();

    static {
        OPTIONAL_BRIDGES.put("NotEnoughItems", "NotEnoughItems");
        OPTIONAL_BRIDGES.put("CodeChickenCore", "CodeChickenCore");
        OPTIONAL_BRIDGES.put("bogosorter", "InventoryBogoSorter");
        OPTIONAL_BRIDGES.put("craftingtweaks", "GregoryTweaksForCrafting");
        OPTIONAL_BRIDGES.put("TConstruct", "TinkersConstruct");
        OPTIONAL_BRIDGES.put("modularui", "ModularUI");
        OPTIONAL_BRIDGES.put("modularui2", "ModularUI2");
        OPTIONAL_BRIDGES.put("GalacticraftCore", "Galacticraft");
        OPTIONAL_BRIDGES.put("IronChest", "IronChest");
        OPTIONAL_BRIDGES.put("etfuturum", "EtFuturum");
        OPTIONAL_BRIDGES.put("avaritiaddons", "Avaritiaddons");
        OPTIONAL_BRIDGES.put("dreamcraft", "NewHorizonsCoreMod");
        OPTIONAL_BRIDGES.put("gregtech", "GregTech");
    }

    private static boolean aePins;
    private static volatile Boolean localBogoBridge;

    private PackCompatibility() {}

    public static boolean enabled() {
        return IntegrationProfile.selected()
            .usesPackAdapters();
    }

    public static boolean aePinnedPanel() {
        return aePins;
    }

    /** Qualify each optional bridge independently of the pack's displayed version. */
    public static boolean supports(String id) {
        if (!Loader.isModLoaded(id)) return false;
        IntegrationProfile profile = IntegrationProfile.selected();
        if (!profile.skipsUnreviewedIntegrations()) return true;
        String project = OPTIONAL_BRIDGES.get(id);
        return project != null && matchesVersion(id, profile.version(project));
    }

    public static boolean nei() {
        return supports("NotEnoughItems") && (!IntegrationProfile.selected()
            .skipsUnreviewedIntegrations() || supports("CodeChickenCore"));
    }

    public static boolean bogo() {
        return enabled() && supports("bogosorter");
    }

    public static boolean acceptsBogo(Map<String, String> remote) {
        IntegrationProfile profile = IntegrationProfile.selected();
        // Rolling clients compare capabilities in the inventory handshake.
        if (profile.usesRollingModContracts()) return true;
        if (profile.skipsUnreviewedIntegrations()) {
            // Forge can probe status before pre-init. Only compare optional bridges after local discovery.
            Boolean local = localBogoBridge;
            return local == null || local == profile.version("InventoryBogoSorter")
                .equals(remote.get("bogosorter"));
        }
        return enabled() == remote.containsKey("bogosorter");
    }

    public static String wireCapabilities() {
        if (!IntegrationProfile.selected()
            .usesRollingModContracts()) return "";
        return "daily-mod-contracts\n" + BackhandCompatibility.enabled()
            + "\n"
            + bogo()
            + "\n"
            + aePinnedPanel()
            + "\n"
            + supports("modularui")
            + "\n"
            + supports("modularui2")
            + "\n"
            + supports("gregtech")
            + "\n";
    }

    public static void verifyVersions() {
        if (!enabled()) return;
        aePins = IntegrationProfile.selected()
            .usesRelease29Adapters()
            && matchesVersion(
                "appliedenergistics2",
                IntegrationProfile.selected()
                    .version("Applied-Energistics-2-Unofficial"));
        require("backhand", "Backhand");
        require("Baubles", "Baubles-Expanded");
        // Unknown grave/restore formats cannot safely round-trip an expanded inventory.
        if (Loader.isModLoaded("OpenBlocks") && IntegrationProfile.selected()
            .skipsUnreviewedIntegrations()) {
            require("OpenBlocks", "OpenBlocks");
            require("OpenMods", "OpenModsLib");
        }
        if (IntegrationProfile.selected()
            .skipsUnreviewedIntegrations()) {
            aePins &= nei();
            localBogoBridge = bogo();
            OPTIONAL_BRIDGES.forEach((id, project) -> {
                if (Loader.isModLoaded(id) && !supports(id)) DynamicInventory.LOG.warn(
                    "Skipping Dynamic Inventory's {} integration. Installed {}, reviewed {}.",
                    id,
                    Loader.instance()
                        .getIndexedModList()
                        .get(id)
                        .getVersion(),
                    IntegrationProfile.selected()
                        .version(project));
            });
            return;
        }
        require("NotEnoughItems", "NotEnoughItems");
        require("bogosorter", "InventoryBogoSorter");
        if (Loader.isModLoaded("craftingtweaks")) require("craftingtweaks", "GregoryTweaksForCrafting");
        if (Loader.isModLoaded("TConstruct")) require("TConstruct", "TinkersConstruct");
        if (Loader.isModLoaded("modularui")) require("modularui", "ModularUI");
        if (Loader.isModLoaded("modularui2")) require("modularui2", "ModularUI2");
        if (Loader.isModLoaded("GalacticraftCore")) require("GalacticraftCore", "Galacticraft");
        if (Loader.isModLoaded("IronChest")) require("IronChest", "IronChest");
        if (Loader.isModLoaded("etfuturum")) require("etfuturum", "EtFuturum");
        // These integrations are optional, but their loaded versions must match the fixture.
        if (Loader.isModLoaded("avaritiaddons")) require("avaritiaddons", "Avaritiaddons");
        if (Loader.isModLoaded("dreamcraft")) require("dreamcraft", "NewHorizonsCoreMod");
        if (Loader.isModLoaded("OpenBlocks")) {
            require("OpenBlocks", "OpenBlocks");
            require("OpenMods", "OpenModsLib");
        }
    }

    // The late loader also checks a required bridge before applying its optional GUI mixin.
    static void require(String id, String project) {
        IntegrationProfile profile = IntegrationProfile.selected();
        String version = profile.version(project);
        if (!matchesVersion(id, version)) {
            if (profile.usesRollingModContracts()) throw new IllegalStateException(
                profile.profileName() + " could not verify the inventory hooks for " + id + " " + loadedVersion(id));
            throw new IllegalStateException(profile.profileName() + " requires " + id + " " + version);
        }
    }

    static boolean matchesVersion(String id, String version) {
        String loaded = loadedVersion(id);
        return loaded != null && (version.equals(loaded) || IntegrationProfile.selected()
            .usesRollingModContracts() && DailyModContracts.matches(id));
    }

    static String loadedVersion(String id) {
        if (!Loader.isModLoaded(id)) return null;
        return Loader.instance()
            .getIndexedModList()
            .get(id)
            .getVersion();
    }
}
