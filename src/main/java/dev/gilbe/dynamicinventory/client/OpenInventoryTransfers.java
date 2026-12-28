package dev.gilbe.dynamicinventory.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.container.OpenInventorySlots;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

/** Read-only check before AE2 Pins takes over a native inventory shortcut. */
final class OpenInventoryTransfers {

    private OpenInventoryTransfers() {}

    static boolean canDeposit(EntityPlayer player, Container container, Slot source, ItemStack stack, boolean quickMove,
        int[] panel, IntFunction<ItemStack> panelStack) {
        if (container == player.inventoryContainer) return false;
        boolean mui1 = PackCompatibility.supports("modularui"), mui2 = PackCompatibility.supports("modularui2");
        List<? extends Slot> candidates = quickMove ? OpenInventorySlots.quickMoveSlots(container)
            : container.inventorySlots;
        List<Slot> targets = panel == null ? null : new ArrayList<>();
        for (Slot slot : candidates) {
            if (!slot.func_111238_b() || !OpenInventorySlots.external(slot, player, mui1, mui2)) continue;
            if (quickMove && mui2 && Mui2.sameGroup(source, slot)) continue;
            if (accepts(slot, stack)) return true;
            if (targets != null) targets.add(slot);
        }
        if (targets == null || targets.isEmpty()) return false;
        for (int id : panel) {
            Slot member = container.getSlot(id);
            if (member == source || InventorySlotLocks.locked(member, player)) continue;
            ItemStack item = panelStack.apply(id);
            if (item == null) continue;
            for (Slot target : targets) if (accepts(target, item)) return true;
        }
        return false;
    }

    static boolean canScroll(EntityPlayer player, Container container, Slot source, ItemStack stack, boolean pushAbove,
        boolean pushBelow) {
        if (container == player.inventoryContainer) return false;
        boolean mui1 = PackCompatibility.supports("modularui"), mui2 = PackCompatibility.supports("modularui2");
        boolean canPull = accepts(source, stack);
        for (Slot target : container.inventorySlots) {
            if (!target.func_111238_b() || !OpenInventorySlots.external(target, player, mui1, mui2)) continue;
            boolean push = target.yDisplayPosition < source.yDisplayPosition ? pushAbove : pushBelow;
            if (push && accepts(target, stack)) return true;
            if (!push && canPull && matches(stack, target.getStack()) && target.canTakeStack(player)) return true;
        }
        return false;
    }

    private static boolean accepts(Slot slot, ItemStack stack) {
        if (!slot.isItemValid(stack)) return false;
        ItemStack existing = slot.getStack();
        int limit = Math.min(slot.getSlotStackLimit(), stack.getMaxStackSize());
        return existing == null ? limit > 0
            : existing.stackSize < limit && stack.isStackable() && matches(stack, existing);
    }

    private static boolean matches(ItemStack stack, ItemStack existing) {
        return existing != null && existing.stackSize > 0
            && stack.isItemEqual(existing)
            && ItemStack.areItemStackTagsEqual(stack, existing);
    }

    private static final class Mui2 {

        static boolean sameGroup(Slot source, Slot target) {
            return source instanceof ModularSlot from && target instanceof ModularSlot to
                && from.getSlotGroup() == to.getSlotGroup();
        }
    }

}
