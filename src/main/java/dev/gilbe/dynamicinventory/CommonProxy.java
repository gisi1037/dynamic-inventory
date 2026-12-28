package dev.gilbe.dynamicinventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import dev.gilbe.dynamicinventory.compat.BackhandCompatibility;
import dev.gilbe.dynamicinventory.compat.BogoInventoryCompatibility;
import dev.gilbe.dynamicinventory.compat.BuiltinInventoryUiAdapters;
import dev.gilbe.dynamicinventory.compat.ExperimentalInventoryUiAdapters;
import dev.gilbe.dynamicinventory.compat.IntegrationProfile;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.diagnostics.BaselineCommand;
import dev.gilbe.dynamicinventory.diagnostics.BaselineDiagnostics;
import dev.gilbe.dynamicinventory.diagnostics.BaselineServerEvents;
import dev.gilbe.dynamicinventory.inventory.InventoryCapacity;

public class CommonProxy {

    public void openInventoryController() {}

    public void receiveHotbarSlots(int[] slots) {}

    public void receiveHotbarCapability(long revision, int next) {}

    public void receiveHotbarSwap(dev.gilbe.dynamicinventory.network.HotbarSwapReply reply) {}

    public void receiveInventoryLocks(net.minecraft.network.INetHandler connection, int[] locks, int[] types,
        net.minecraft.nbt.NBTTagCompound samples) {}

    public void receiveFluidSlots(net.minecraft.network.INetHandler connection,
        net.minecraft.nbt.NBTTagCompound contents) {}

    public void receiveAePins(dev.gilbe.dynamicinventory.network.AePinsChannel.Snapshot snapshot) {}

    public void receiveAePinsTransfer(long sequence) {}

    /** Optional local viewer for actor-less widget factories. Server code should pass the owner explicitly. */
    public net.minecraft.entity.player.InventoryPlayer getClientInventory() {
        return null;
    }

    /** Presentation-only fallback lives on the client; a dedicated server never loads GUI classes. */
    public dev.gilbe.dynamicinventory.api.NativeUiLayout automaticLayout(net.minecraft.inventory.Container container,
        Class<?> guiClass) {
        return null;
    }

    public boolean isClientOpeningReady(EntityPlayer player) {
        return false;
    }

    // Validate the selected compatibility profile before any player inventory can be constructed.
    public void preInit(FMLPreInitializationEvent event) {
        if (Loader.isModLoaded("backhand")
            && (!BackhandCompatibility.enabled() || !BackhandCompatibility.compatibleInstalledMod())) {
            if (!IntegrationProfile.selected()
                .usesRollingModContracts())
                throw new IllegalStateException(
                    "Backhand requires an explicit matching integration profile; expected "
                        + BackhandCompatibility.supportedVersion());
            throw new IllegalStateException(
                "Could not verify the installed Backhand inventory layout for the selected integration profile");
        }
        if (BackhandCompatibility.enabled() && !Loader.isModLoaded("backhand")) {
            throw new IllegalStateException("The offhand inventory layout requires Backhand on both sides");
        }
        if (BackhandCompatibility.enabled() && Loader.isModLoaded("bogosorter") && !PackCompatibility.enabled())
            throw new IllegalStateException("Backhand with BogoSorter requires a pinned full integration profile");
        InventoryCapacity.configuredStorageSlots();
        PackCompatibility.verifyVersions();
        BaselineDiagnostics.initialize(event.getModConfigurationDirectory());
        dev.gilbe.dynamicinventory.upgrades.UpgradeSettings.load(event.getModConfigurationDirectory());
        dev.gilbe.dynamicinventory.upgrades.InventoryUpgrades.register();
        dev.gilbe.dynamicinventory.network.PanelTransferRequest.initialize();
        dev.gilbe.dynamicinventory.network.HotbarRequest.initialize();
        dev.gilbe.dynamicinventory.network.InventoryLockSync.initialize();
        dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots.configure(event.getModConfigurationDirectory());
        dev.gilbe.dynamicinventory.network.FluidSlotSync.initialize();
        dev.gilbe.dynamicinventory.network.MainInventoryRoutingRequest.initialize();
        if (PackCompatibility.aePinnedPanel()) dev.gilbe.dynamicinventory.network.AePinsChannel.initialize();

        DynamicInventory.LOG.info(
            "Dynamic Inventory {}: configured {} storage slots; adapter registration closes after startup",
            Tags.VERSION,
            InventoryCapacity.configuredStorageSlots());
    }

    // Built-in adapters join addon registrations during startup; world events guard the effective capacity.
    public void init(FMLInitializationEvent event) {
        BuiltinInventoryUiAdapters.initialize();
        MinecraftForge.EVENT_BUS.register(new InventoryCapacity.SessionEvents());
        FMLCommonHandler.instance()
            .bus()
            .register(new BaselineServerEvents());
        FMLCommonHandler.instance()
            .bus()
            .register(new dev.gilbe.dynamicinventory.upgrades.InventoryUpgrades());
    }

    // Record the actual loaded dependency versions for the selected qualification profile.
    public void postInit(FMLPostInitializationEvent event) {
        // Both client and server must replace Bogo's native ranges after its default compat initialization.
        if (PackCompatibility.bogo()) BogoInventoryCompatibility.initialize();
        dev.gilbe.dynamicinventory.upgrades.UpgradeRecipes.register();
        BaselineDiagnostics.writeRuntimeManifest();
    }

    // Commands are attached to each new server, while adapters remain fixed for the process lifetime.
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new BaselineCommand());
        event.registerServerCommand(new dev.gilbe.dynamicinventory.inventory.InventorySizeCommand());
        if (ExperimentalInventoryUiAdapters.available())
            event.registerServerCommand(new dev.gilbe.dynamicinventory.diagnostics.InventoryCompareCommand());
    }
}
