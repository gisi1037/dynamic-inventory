package dev.gilbe.dynamicinventory;

import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import dev.gilbe.dynamicinventory.client.BaselineClientDiagnostics;
import dev.gilbe.dynamicinventory.client.ClientGateAccess;
import dev.gilbe.dynamicinventory.client.InventoryGuiTheme;
import dev.gilbe.dynamicinventory.client.InventoryViewSettings;
import dev.gilbe.dynamicinventory.client.PlayerInventoryEvents;
import dev.gilbe.dynamicinventory.client.editor.InventoryLayoutEditor;
import dev.gilbe.dynamicinventory.client.editor.NativeLayoutPatches;
import dev.gilbe.dynamicinventory.compat.PackClientCompatibility;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;

public class ClientProxy extends CommonProxy {

    @Override
    public void receiveInventoryLocks(net.minecraft.network.INetHandler connection, int[] locks, int[] types,
        net.minecraft.nbt.NBTTagCompound samples) {
        dev.gilbe.dynamicinventory.client.HotbarControls.receiveLocks(connection, locks, types, samples);
    }

    @Override
    public void receiveFluidSlots(net.minecraft.network.INetHandler connection,
        net.minecraft.nbt.NBTTagCompound contents) {
        dev.gilbe.dynamicinventory.client.PlayerInventoryScreen.receiveFluidSlots(connection, contents);
    }

    @Override
    public void receiveHotbarSlots(int[] slots) {
        dev.gilbe.dynamicinventory.client.HotbarControls.receive(slots);
    }

    @Override
    public void receiveHotbarCapability(long revision, int next) {
        dev.gilbe.dynamicinventory.client.HotbarControls.capability(revision, next);
    }

    @Override
    public void receiveHotbarSwap(dev.gilbe.dynamicinventory.network.HotbarSwapReply reply) {
        dev.gilbe.dynamicinventory.client.HotbarControls.receive(reply);
    }

    @Override
    public void receiveAePins(dev.gilbe.dynamicinventory.network.AePinsChannel.Snapshot snapshot) {
        dev.gilbe.dynamicinventory.client.AePinnedPanel.receive(snapshot);
    }

    @Override
    public void receiveAePinsTransfer(long sequence) {
        dev.gilbe.dynamicinventory.client.AePinnedPanel.receiveTransfer(sequence);
    }

    @Override
    public void openInventoryController() {
        Minecraft client = Minecraft.getMinecraft();
        if (client.currentScreen == null && client.thePlayer != null
            && client.thePlayer.openContainer == client.thePlayer.inventoryContainer
            && dev.gilbe.dynamicinventory.api.InventoryUi.isOpeningReady(client.thePlayer))
            client.displayGuiScreen(new dev.gilbe.dynamicinventory.client.InventoryControllerScreen());
    }

    @Override
    public net.minecraft.entity.player.InventoryPlayer getClientInventory() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        return player == null ? null : player.inventory;
    }

    @Override
    public dev.gilbe.dynamicinventory.api.NativeUiLayout automaticLayout(net.minecraft.inventory.Container container,
        Class<?> guiClass) {
        return dev.gilbe.dynamicinventory.client.AutomaticScrollPresentation.layoutFor(container, guiClass);
    }

    @Override
    public boolean isClientOpeningReady(EntityPlayer player) {
        Minecraft client = Minecraft.getMinecraft();
        return player == client.thePlayer && client.getNetHandler() != null
            && ((ClientGateAccess) client.getNetHandler()).dynamicinventory$openingGate()
                .allowsInput(player, player.openContainer.windowId);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        InventoryViewSettings.initialize(new File(event.getModConfigurationDirectory(), "dynamicinventory-client.cfg"));
        NativeLayoutPatches.initialize(new File(event.getModConfigurationDirectory(), "dynamicinventory/ui-layouts"));
        dev.gilbe.dynamicinventory.client.PlayerPanelProfiles
            .initialize(new File(event.getModConfigurationDirectory(), "dynamicinventory/player-panels.json"));
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        InventoryGuiTheme.initialize(
            Minecraft.getMinecraft()
                .getResourceManager());
        MinecraftForge.EVENT_BUS.register(new PlayerInventoryEvents());
        MinecraftForge.EVENT_BUS.register(new dev.gilbe.dynamicinventory.client.PanelSettingsOverlay());
        MinecraftForge.EVENT_BUS.register(new dev.gilbe.dynamicinventory.client.FluidSlotsView());
        if (PackCompatibility.aePinnedPanel()) {
            var pins = dev.gilbe.dynamicinventory.client.AePinnedPanel.instance();
            MinecraftForge.EVENT_BUS.register(pins);
            FMLCommonHandler.instance()
                .bus()
                .register(pins);
        }
        InventoryLayoutEditor editor = new InventoryLayoutEditor();
        MinecraftForge.EVENT_BUS.register(editor);
        FMLCommonHandler.instance()
            .bus()
            .register(editor);
        if (PackCompatibility.supports("modularui2")) {
            try {
                Object inputEvents = Class.forName("dev.gilbe.dynamicinventory.client.Mui2PendingInputEvents")
                    .getDeclaredConstructor()
                    .newInstance();
                MinecraftForge.EVENT_BUS.register(inputEvents);
            } catch (ReflectiveOperationException missingOptionalHandler) {
                throw new IllegalStateException(
                    "Could not register the ModularUI2 input guard",
                    missingOptionalHandler);
            }
        }
        FMLCommonHandler.instance()
            .bus()
            .register(new BaselineClientDiagnostics());
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
        dev.gilbe.dynamicinventory.client.HotbarControls.initialize();
        FMLCommonHandler.instance()
            .bus()
            .register(new dev.gilbe.dynamicinventory.client.SlotLockControls.Lifecycle());
        dev.gilbe.dynamicinventory.client.MainInventoryRoutingClient.initialize();
        if (PackCompatibility.nei()) hideLegacyController();
        if (PackCompatibility.enabled()) PackClientCompatibility.initialize();
    }

    @cpw.mods.fml.common.Optional.Method(modid = "NotEnoughItems")
    private static void hideLegacyController() {
        net.minecraft.item.Item legacy = cpw.mods.fml.common.registry.GameRegistry
            .findItem(DynamicInventory.MODID, "creative_inventory_controller");
        if (legacy != null) codechicken.nei.api.API.hideItem(
            new net.minecraft.item.ItemStack(legacy, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
    }

}
