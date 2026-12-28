package dev.gilbe.dynamicinventory.compat.mui2;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.cleanroommc.bogosorter.common.PinnedSlots;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularContainer;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.container.SlotAvailability;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

public final class Mui2InventoryTransfers {

    private Mui2InventoryTransfers() {}

    public static boolean supportsMatchingTransfer(Container container, EntityPlayer player, Slot source) {
        return container instanceof ModularContainer modular && modular.getGuiData() instanceof PosGuiData
            && source instanceof ModularSlot slot
            && slot.getItemHandler() instanceof Mui2PlayerInventory inventory
            && inventory.getInventoryPlayer() == player.inventory;
    }

    public static void moveMatchingToMachine(Container container, EntityPlayer player, Slot source) {
        if (!supportsMatchingTransfer(container, player, source) || !canMove(player, source)) return;
        ItemStack matching = source.getStack()
            .copy();
        ModularContainer modular = (ModularContainer) container;
        modular.handleQuickMove(player, source.slotNumber, source);
        for (Slot slot : container.inventorySlots) {
            if (slot == source || !supportsMatchingTransfer(container, player, slot)
                || !canMove(player, slot)
                || !matching.isItemEqual(slot.getStack())) continue;
            int index = InventorySlotLocks.index(player.inventory, slot);
            if (InventorySlotLocks.template(player, index) == null
                && !PinnedSlots.isPinned(player, slot.getSlotIndex()))
                modular.handleQuickMove(player, slot.slotNumber, slot);
        }
    }

    private static boolean canMove(EntityPlayer player, Slot slot) {
        return SlotAvailability.enabled(slot) && slot.getHasStack()
            && PlayerInventoryTransfers.ordinarySource(player, slot)
            && slot.canTakeStack(player);
    }
}
