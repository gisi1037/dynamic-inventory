package dev.gilbe.dynamicinventory.compat;

/** Built-in integrations use the same registration contract available to other mods. */
public final class BuiltinInventoryUiAdapters {

    private BuiltinInventoryUiAdapters() {}

    public static void initialize() {
        VanillaInventoryCompatibility.registerInventoryAdapters();
        if (!PackCompatibility.enabled()) return;
        // Optional mods must not contribute adapters (or trigger API class loading)
        // when absent. Keep version checks and the opening handshake separate.
        if (PackCompatibility.supports("TConstruct")) TinkersConstructCompatibility.registerInventoryAdapters();
        if (PackCompatibility.supports("GalacticraftCore")) GalacticraftCompatibility.registerInventoryAdapters();
        if (PackCompatibility.supports("IronChest")) IronChestCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("Forestry")) ForestryCompatibility.registerInventoryAdapters();
        if (BinnieCompatibility.supported()) BinnieCompatibility.registerInventoryAdapters();
        if (GendustryCompatibility.supportedVersion()) GendustryCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("Railcraft")) RailcraftCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.profileVersion("appliedenergistics2", "Applied-Energistics-2-Unofficial")) {
            AppliedEnergisticsCompatibility.registerInventoryAdapters();
            if (OptionalInventoryAdapters.reviewedVersion("ae2fc"))
                Ae2FluidCraftingCompatibility.registerInventoryAdapters();
            if (ThaumicEnergisticsCompatibility.supportedVersion())
                ThaumicEnergisticsCompatibility.registerInventoryAdapters();
        }
        if (PackCompatibility.supports("etfuturum")) EtFuturumCompatibility.registerInventoryAdapters();
        if (EtFuturumCompatibility.supportsChestAdapter()) EtFuturumCompatibility.registerChestAdapter();
        if (OptionalInventoryAdapters.reviewedVersion("EnderIO")
            && OptionalInventoryAdapters.reviewedVersion("endercore")) EnderIoCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("ExtraUtilities"))
            ExtraUtilitiesCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("DraconicEvolution"))
            DraconicEvolutionCompatibility.registerInventoryAdapters();
        if (PackCompatibility.supports("avaritiaddons")) AvaritiaddonsCompatibility.registerInventoryAdapters();
        if (PackCompatibility.supports("dreamcraft")) DreamcraftCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("alchgrate"))
            AlchemicalGrateCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("Avaritia")) AvaritiaCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("FloodLights"))
            FloodLightsCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("TwilightForest"))
            TwilightForestCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("harvestcraft"))
            HarvestCraftCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("Thaumcraft"))
            ThaumcraftCompatibility.registerInventoryAdapters();
        if (ThaumcraftCompatibility.researchTweaks() && OptionalInventoryAdapters.reviewedVersion("Thaumcraft"))
            ThaumcraftCompatibility.registerResearchTweaksAdapter();
        OpenComputersCompatibility.registerInventoryAdapters();
        BackpackCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.reviewedVersion("witchery")) WitcheryCompatibility.registerInventoryAdapters();
        if (OptionalInventoryAdapters.profileVersion("SpiceOfLife", "SpiceOfLife"))
            SpiceOfLifeCompatibility.registerInventoryAdapters();
        registerGeneratedAdapters();
    }

    /** F9 suggestions stay separate until reviewed, then move into the owning mod's compatibility file. */
    private static void registerGeneratedAdapters() {
        // When enabling a suggestion, put it in its mod's file behind a version guard above.
        // F9-SCAFFOLDS: New native adapter suggestions are inserted above this marker, fully commented.
    }
}
