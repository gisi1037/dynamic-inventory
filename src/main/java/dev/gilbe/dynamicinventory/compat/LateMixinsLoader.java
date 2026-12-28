package dev.gilbe.dynamicinventory.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

@LateMixin
public final class LateMixinsLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.dynamicinventory.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        if (InventoryDebug.ORIGINAL_INTERFACES) return Collections.emptyList();
        // Subpackages organize integrations; these guards still control whether
        // their mixins load. Moving a class must never change its side/mod guard.
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("cosmeticarmorreworked") && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) mixins.add("cosmeticarmor.InventoryControlsMixin");
        if (PackCompatibility.enabled() && loadedMods.contains("adventurebackpack")
            && OptionalInventoryAdapters.reviewedVersion("adventurebackpack")) {
            mixins.add("backpack.AdventureTransferMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("backpack.AdventureGuiMixin");
        }
        if (PackCompatibility.enabled() && loadedMods.contains("Backpack")
            && OptionalInventoryAdapters.reviewedVersion("Backpack")) {
            mixins.add("backpack.BackpackTransferMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.addAll(Arrays.asList("backpack.BackpackGuiMixin", "backpack.BackpackLabelMixin"));
        }
        if (PackCompatibility.enabled() && loadedMods.contains("Thaumcraft")
            && OptionalInventoryAdapters.reviewedVersion("Thaumcraft")) {
            mixins.addAll(
                Arrays.asList(
                    "thaumcraft.WorkbenchTransferMixin",
                    "thaumcraft.ResearchTableTransferMixin",
                    "thaumcraft.ArcanePedestalLockMixin"));
            if (loadedMods.contains("ThaumcraftResearchTweaks") && ThaumcraftCompatibility.researchTweaks()) {
                mixins.add("thaumcraft.ResearchTweaksTransferMixin");
                if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient()) mixins.add("thaumcraft.ResearchTweaksGuiMixin");
            }
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "thaumcraft.NativeControlMixin",
                        "thaumcraft.ResearchOverlayMixin",
                        "thaumcraft.FocalOverlayMixin"));
        }
        if (PackCompatibility.enabled() && loadedMods.contains("Railcraft")
            && OptionalInventoryAdapters.reviewedVersion("Railcraft"))
            mixins.add("railcraft.TradeStationTransferMixin");
        if (PackCompatibility.enabled() && loadedMods.contains("BinnieCore")
            && loadedMods.contains("Genetics")
            && BinnieCompatibility.supported()) {
            mixins.add("binnie.AcclimatiserWindowMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("binnie.AcclimatiserGuiMixin");
        }
        if (PackCompatibility.enabled() && loadedMods.contains("gendustry")
            && loadedMods.contains("bdlib")
            && GendustryCompatibility.supportedVersion()) {
            mixins.add("gendustry.MachineTransferMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("gendustry.MachineGuiMixin");
        }
        if (PackCompatibility.enabled() && loadedMods.contains("EnderIO")
            && loadedMods.contains("endercore")
            && OptionalInventoryAdapters.reviewedVersion("EnderIO")
            && OptionalInventoryAdapters.reviewedVersion("endercore")) {
            mixins.addAll(
                Arrays.asList(
                    "enderio.NativeMergeMixin",
                    "enderio.BaseTransferMixin",
                    "enderio.ConduitContainerMixin",
                    "enderio.CapacitorTransferMixin",
                    "enderio.DarkSteelAnvilContainerMixin",
                    "enderio.InventoryPanelSlotsMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "enderio.EnderGuiMixin",
                        "enderio.TankGuiMixin",
                        "enderio.TransceiverGuiMixin",
                        "enderio.VacuumChestGuiMixin",
                        "enderio.ConduitGuiMixin",
                        "enderio.ConduitTabOriginMixin",
                        "enderio.ConduitSlotVisibilityMixin"));
        }
        if (PackCompatibility.enabled() && loadedMods.contains("ExtraUtilities")
            && OptionalInventoryAdapters.reviewedVersion("ExtraUtilities")) {
            mixins.addAll(Arrays.asList("extrautils.NativeMergeMixin", "extrautils.ItemOwnerMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(Arrays.asList("extrautils.FilingCabinetGuiMixin", "extrautils.PlayerWidgetMixin"));
        }
        if (loadedMods.contains("NotEnoughItems") && PackCompatibility.nei()
            && OptionalInventoryAdapters.profileVersion("NotEnoughItems", "NotEnoughItems")
            && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) {
            mixins.addAll(
                Arrays.asList(
                    "nei.NeiPanelOverlapMixin",
                    "nei.NeiPanelSpawningMixin",
                    "nei.NeiPlayerSectionOriginMixin",
                    "nei.NeiPinnedRecipeMixin"));
            if (!IntegrationProfile.selected()
                .usesRelease29Adapters()) mixins.add("nei.NeiBookmarkBoundsMixin");
        }
        if (PackCompatibility.enabled() && loadedMods.contains("Forestry")
            && OptionalInventoryAdapters.reviewedVersion("Forestry")) {
            mixins.addAll(
                Arrays.asList(
                    "forestry.ForestrySlotUtilMixin",
                    "forestry.ForestryItemSlotsMixin",
                    "forestry.ForestryGuiItemLocationMixin",
                    "forestry.ForestrySyncMixin",
                    "forestry.ForestryOpeningActionsMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.addAll(Arrays.asList("forestry.ForestryGuiMixin", "forestry.ForestryLedgerMixin"));
        }
        if (PackCompatibility.enabled() && loadedMods.contains("appliedenergistics2")
            && OptionalInventoryAdapters.profileVersion("appliedenergistics2", "Applied-Energistics-2-Unofficial")) {
            if (IntegrationProfile.selected()
                .usesFluidAdapters()) {
                mixins.add("appliedenergistics2.AeFluidMonitorAccess");
                if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient()) mixins.add("appliedenergistics2.AeFluidGuiAccess");
            }
            if (loadedMods.contains(ThaumicEnergisticsCompatibility.MOD_ID)
                && ThaumicEnergisticsCompatibility.supportedVersion())
                mixins.add("thaumicenergistics.PlayerStorageTransferMixin");
            mixins.addAll(
                Arrays.asList(
                    "appliedenergistics2.AeContainerMixin",
                    "appliedenergistics2.AeOpeningActionsMixin",
                    "appliedenergistics2.AePlayerInventoryAdaptorMixin"));
            if (IntegrationProfile.selected()
                .usesRelease29Adapters())
                mixins.addAll(
                    Arrays.asList(
                        "appliedenergistics2.AeInterfacePatternTransferMixin",
                        "appliedenergistics2.AePatternInputTransferMixin",
                        "appliedenergistics2.AeSpaceTransferMixin"));
            if (IntegrationProfile.selected()
                .usesRelease29Adapters()
                && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "appliedenergistics2.AeSeparatePinsRepoMixin",
                        "appliedenergistics2.AeSeparatePinsTerminalMixin",
                        "appliedenergistics2.AeRemoteRenamerGuiMixin",
                        "appliedenergistics2.AeOpeningTraceMixin",
                        "appliedenergistics2.AeSpaceTransferGuiMixin"));
            if (IntegrationProfile.selected()
                .usesRelease29Adapters() && loadedMods.contains("ae2wct")
                && OptionalInventoryAdapters.reviewedVersion("ae2wct")
                && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient())
                mixins.add("appliedenergistics2.StandaloneWirelessOpeningTraceMixin");
            if (IntegrationProfile.selected()
                .usesRelease29Adapters() && loadedMods.contains("MouseTweaks")
                && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient())
                mixins.add("mousetweaks.PinsWheelMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "appliedenergistics2.AeGuiInputMixin",
                        "appliedenergistics2.AeSecurityGuiMixin",
                        "appliedenergistics2.AeCellWorkbenchGuiMixin",
                        "appliedenergistics2.AeStorageBusGuiMixin",
                        "appliedenergistics2.AeLevelEmitterGuiMixin",
                        "appliedenergistics2.AeAdvancedLevelEmitterGuiMixin",
                        "appliedenergistics2.AeQuartzKnifeGuiMixin",
                        "appliedenergistics2.AeTerminalOriginMixin",
                        "appliedenergistics2.AePatternTerminalGuiMixin",
                        "appliedenergistics2.AeInterfaceTerminalGuiMixin",
                        "appliedenergistics2.AeDiagnosticTerminalGuiMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient() && AppliedEnergisticsCompatibility.supportsPatternTargetPopup())
                mixins.addAll(
                    Arrays.asList(
                        "appliedenergistics2.AePatternTargetPopupMixin",
                        "appliedenergistics2.AePatternTargetWidgetMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient() && loadedMods.contains("NotEnoughItems") && PackCompatibility.nei())
                mixins.add("appliedenergistics2.AeTerminalRecipeMixin");
            if (loadedMods.contains("ae2fc") && OptionalInventoryAdapters.reviewedVersion("ae2fc")) {
                mixins.addAll(
                    Arrays.asList(
                        "appliedenergistics2.FluidContainerSyncMixin",
                        "appliedenergistics2.FluidOpeningActionsMixin"));
                if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                    .isClient())
                    mixins.addAll(
                        Arrays.asList(
                            "appliedenergistics2.FluidGuiOriginMixin",
                            "appliedenergistics2.FluidGuiResizeMixin",
                            "appliedenergistics2.FluidInputMixin",
                            "appliedenergistics2.FluidKeyMixin",
                            "appliedenergistics2.FluidLevelTerminalMixin",
                            "appliedenergistics2.FluidMagnetFilterMixin",
                            "appliedenergistics2.FluidLevelMaintainerMixin",
                            "appliedenergistics2.FluidInterfaceButtonsMixin",
                            "appliedenergistics2.FluidTextFieldMixin",
                            "appliedenergistics2.FluidLineFieldMixin"));
            }
        }
        if (PackCompatibility.enabled() && loadedMods.contains("DraconicEvolution")
            && OptionalInventoryAdapters.reviewedVersion("DraconicEvolution")) {
            mixins.addAll(
                Arrays.asList(
                    "draconic.ToolContainerMixin",
                    "draconic.ReactorContainerMixin",
                    "draconic.InhibitorContainerMixin",
                    "draconic.UpgradeContainerMixin"));
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "draconic.DetectorGuiMixin",
                        "draconic.RefreshingGuiMixin",
                        "draconic.GuiOriginMixin",
                        "draconic.ReactorGuiMixin",
                        "draconic.EmbeddedInventoryArtworkMixin",
                        "draconic.ToolConfigGuiMixin",
                        "draconic.UpgradeGuiMixin"));
        }
        if (PackCompatibility.enabled() && supports(loadedMods, "bogosorter")) mixins.addAll(
            Arrays.asList(
                "bogosorter.BogoPlayerSlotsMixin",
                "bogosorter.BogoBulkTransferMixin",
                "bogosorter.BogoPinnedSlotsMixin",
                "bogosorter.BogoPinRequestMixin",
                "bogosorter.BogoPinSyncMixin",
                "bogosorter.BogoRefillMixin",
                "bogosorter.BogoOpeningActionsMixin",
                "bogosorter.BogoPanelSortMixin"));
        if (PackCompatibility.enabled() && supports(loadedMods, "craftingtweaks"))
            mixins.add("craftingtweaks.CraftingTweakOpeningActionsMixin");
        if (PackCompatibility.enabled() && loadedMods.contains("OpenBlocks")) mixins
            .addAll(Arrays.asList("openblocks.OpenBlocksInventoryRestoreMixin", "openblocks.OpenBlocksGraveMixin"));
        if (PackCompatibility.enabled() && supports(loadedMods, "TConstruct")) {
            mixins.add("tconstruct.CraftingStationInventoryMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
                mixins.addAll(
                    Arrays.asList(
                        "tconstruct.CraftingStationGuiMixin",
                        "tconstruct.TinkerRecipePositionMixin",
                        "tconstruct.InventoryTabFrameMixin"));
        }
        if (PackCompatibility.enabled() && supports(loadedMods, "GalacticraftCore"))
            mixins.add("galacticraft.GalacticraftInventoryMixin");
        if (PackCompatibility.enabled() && loadedMods.contains("Avaritia")
            && OptionalInventoryAdapters.reviewedVersion("Avaritia")) {
            mixins.add("avaritia.DireCraftingTransferMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("avaritia.WorkbenchGuiHandlerMixin");
        }
        if (PackCompatibility.enabled() && supports(loadedMods, "avaritiaddons")) {
            mixins.add("avaritiaddons.InfinityChestTransferMixin");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("avaritiaddons.InfinityChestGuiMixin");
        }
        if (supports(loadedMods, "modularui2")) mixins.addAll(
            Arrays.asList(
                "modularui2.Mui2PlayerBindingMixin",
                "modularui2.Mui2PlayerWidgetsMixin",
                "modularui2.Mui2PlayerSlotTypeMixin",
                "modularui2.Mui2SlotLockMixin",
                "modularui2.Mui2PlayerLookupMixin"));
        if (loadedMods.contains("gregtech") && supports(loadedMods, "modularui2") && supportsRadioHatchBinding())
            mixins.add("gregtech.RadioHatchGuiMixin");
        if (supports(loadedMods, "modularui"))
            mixins.addAll(Arrays.asList("modularui.Mui1PlayerWidgetsMixin", "modularui.Mui1PlayerTransferMixin"));
        if (IntegrationProfile.selected()
            .usesFluidAdapters() && supports(loadedMods, "modularui")) mixins.add("modularui.Mui1FluidTankMixin");
        if (IntegrationProfile.selected()
            .usesFluidAdapters() && supports(loadedMods, "modularui2")) mixins.add("modularui2.Mui2FluidTargetAccess");
        if (PackCompatibility.enabled() && loadedMods.contains("etfuturum")
            && EtFuturumCompatibility.supportsChestAdapter()) mixins.add("etfuturum.ChestTransferMixin");
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) {
            if (IntegrationProfile.selected()
                .usesFluidAdapters() && supports(loadedMods, "gregtech")
                && supports(loadedMods, "modularui2")) mixins.add("gregtech.StandaloneCoverPanelMixin");
            if (PackCompatibility.enabled() && supports(loadedMods, "etfuturum")) {
                if (!IntegrationProfile.selected()
                    .skipsUnreviewedIntegrations()) PackCompatibility.require("etfuturum", "EtFuturum");
                mixins.add("etfuturum.EtFuturumEnchantmentGuiMixin");
            }
            if (PackCompatibility.enabled() && supports(loadedMods, "bogosorter")) mixins.addAll(
                Arrays.asList(
                    "bogosorter.BogoSortButtonMixin",
                    "bogosorter.BogoPinClientMixin",
                    "bogosorter.BogoPinSyncClientMixin",
                    "bogosorter.BogoClientPanelSortMixin",
                    "bogosorter.BogoSpaceTransferMixin",
                    "bogosorter.BogoPanelSortButtonMixin"));
            if (PackCompatibility.enabled() && supports(loadedMods, "craftingtweaks"))
                mixins.add("craftingtweaks.CraftingTweakButtonMixin");
            if (supports(loadedMods, "modularui2")) mixins.addAll(
                Arrays.asList(
                    "modularui2.Mui2InventoryResizeMixin",
                    "modularui2.Mui2SlotLockWidgetMixin",
                    "modularui2.Mui2TextLayoutMixin",
                    "modularui2.Mui2PanelHoverAccess"));
            if (IntegrationProfile.selected()
                .usesFluidAdapters() && supports(loadedMods, "modularui2")) mixins.add("modularui2.Mui2FluidSlotMixin");
            if (supports(loadedMods, "modularui"))
                mixins.addAll(Arrays.asList("modularui.Mui1InventoryResizeMixin", "modularui.Mui1DetachedPanelsMixin"));
        }
        if (loadedMods.contains("NotEnoughItems") && PackCompatibility.nei()
            && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient())
            mixins.addAll(
                Arrays.asList(
                    "nei.NativeRecipeTransferMixin",
                    "nei.NativeRecipePositionMixin",
                    "nei.NativeRecipeHotspotMixin"));
        return mixins;
    }

    private static boolean supports(Set<String> loadedMods, String id) {
        return loadedMods.contains(id) && PackCompatibility.supports(id);
    }

    private static boolean supportsRadioHatchBinding() {
        // This hook only wraps the hatch's extra inventory binding. Other GregTech bridges can qualify separately.
        String panel = "com/cleanroommc/modularui/screen/ModularPanel";
        var build = ModBytecode.method(
            ModBytecode.read("gregtech/common/gui/modularui/hatch/MTERadioHatchGui"),
            "(Lcom/cleanroommc/modularui/factory/PosGuiData;Lcom/cleanroommc/modularui/value/sync/PanelSyncManager;Lcom/cleanroommc/modularui/screen/UISettings;)L"
                + panel
                + ";",
            "build");
        return ModBytecode.calls(build, panel, "bindPlayerInventory", "()L" + panel + ";") == 1;
    }
}
