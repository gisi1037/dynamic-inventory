package dev.gilbe.dynamicinventory.compat.binnie;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import binnie.core.craftgui.minecraft.ContainerCraftGUI;
import binnie.core.craftgui.minecraft.InventoryType;
import binnie.core.craftgui.minecraft.Window;
import binnie.genetics.machine.acclimatiser.Acclimatiser;
import dev.gilbe.dynamicinventory.api.InventoryTransfers;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.PlayerInventoryBinding;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

/** Materializes the native slot map before Forge sends the initial window contents. */
public final class AcclimatiserContainer extends ContainerCraftGUI {

    private static final int SLOT_PITCH = 18;
    // Preserve the entire native face, including the energy bar beside the old player grid.
    private static final int PLAYER_GRID_TOP = 202;

    public AcclimatiserContainer(Window window) {
        super(window);
        // Keep WindowAcclimatiser's creation order so its widgets resolve these same IDs on the client
        // and its native registration packet finds them already present on the server.
        addMachineSlots(Acclimatiser.SLOT_RESERVE, 60, 33, 2);
        addMachineSlots(new int[] { Acclimatiser.SLOT_TARGET }, 132, 33, 1);
        addMachineSlots(Acclimatiser.SLOT_ACCLIMATISER, 114, 69, 3);
        addMachineSlots(Acclimatiser.SLOT_DONE, 186, 33, 2);
        for (int index = InventoryLayout.HOTBAR_SLOTS; index < InventoryLayout.LEGACY_MAIN_SLOTS; index++) {
            int cell = index - InventoryLayout.HOTBAR_SLOTS;
            position(
                getOrCreateSlot(InventoryType.Player, index),
                60 + cell % 9 * SLOT_PITCH,
                PLAYER_GRID_TOP + cell / 9 * SLOT_PITCH);
        }
        for (int index = 0; index < InventoryLayout.HOTBAR_SLOTS; index++) {
            position(getOrCreateSlot(InventoryType.Player, index), 60 + index * SLOT_PITCH, PLAYER_GRID_TOP + 58);
        }
        InventoryUi.attachRegistered(this, window.getPlayer().inventory);
    }

    private void addMachineSlots(int[] indices, int x, int y, int columns) {
        for (int cell = 0; cell < indices.length; cell++) {
            position(
                getOrCreateSlot(InventoryType.Machine, indices[cell]),
                x + cell % columns * SLOT_PITCH,
                y + cell / columns * SLOT_PITCH);
        }
    }

    private static void position(Slot slot, int x, int y) {
        slot.xDisplayPosition = x;
        slot.yDisplayPosition = y;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int id) {
        PlayerInventoryBinding binding = InventoryUi.getBinding(this);
        if (binding == null) return super.transferStackInSlot(player, id);
        Slot source = getSlot(id);
        if (source == null || !source.getHasStack()
            || !source.canTakeStack(player)
            || InventorySlotLocks.locked(source)) return null;
        // Binnie knows which machine slots accept the item, including the acclimatisation ingredients.
        if (source.inventory == player.inventory) return super.transferStackInSlot(player, id);
        // Return the moved stack so the standard click transaction can correct a stale client prediction.
        return InventoryTransfers.toPlayerInventory()
            .transfer(this, player, id, binding);
    }
}
