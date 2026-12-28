package dev.gilbe.dynamicinventory.container;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.screen.ModularContainer;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.gtnewhorizons.modularui.api.forge.PlayerMainInvWrapper;
import com.gtnewhorizons.modularui.common.internal.wrapper.BaseSlot;

import appeng.container.slot.AppEngSlot;
import appeng.container.slot.SlotFake;
import codechicken.lib.inventory.SlotDummy;
import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

public final class OpenInventorySlots {

    private OpenInventorySlots() {}

    public static boolean external(Slot slot, EntityPlayer player, boolean mui1, boolean mui2) {
        return SlotAvailability.enabled(slot) && !(slot.inventory instanceof InventoryPlayer)
            && !(slot instanceof SlotCrafting)
            && !(slot instanceof SlotDummy)
            && (!Loader.isModLoaded("appliedenergistics2") || !Ae2.phantom(slot))
            && !InventorySlotLocks.locked(slot, player)
            && (!mui2 || Mui2.external(slot))
            && (!mui1 || Mui1.external(slot));
    }

    public static List<? extends Slot> quickMoveSlots(Container container) {
        return PackCompatibility.supports("modularui2") ? Mui2.quickMoveSlots(container) : container.inventorySlots;
    }

    public static List<Slot> depositTargets(EntityPlayer player, Container container) {
        if (container == player.inventoryContainer) return Collections.emptyList();
        boolean mui1 = PackCompatibility.supports("modularui"), mui2 = PackCompatibility.supports("modularui2");
        List<Slot> targets = new ArrayList<>();
        for (Slot slot : quickMoveSlots(container)) {
            if (external(slot, player, mui1, mui2) && InventorySlotLocks.index(player.inventory, slot) < 0
                && !(slot.inventory instanceof InventoryCrafting)
                && !(slot instanceof AppEngSlot ae && ae.isPlayerSide())) targets.add(slot);
        }
        return targets;
    }

    /** Returns the number of items accepted. Existing stacks are topped up before empty slots are filled. */
    public static int insert(List<Slot> targets, ItemStack item, int amount, boolean simulate) {
        if (targets.isEmpty() || amount <= 0) return 0;
        boolean mui1 = PackCompatibility.supports("modularui"), mui2 = PackCompatibility.supports("modularui2");
        ItemStack probe = item.copy();
        probe.stackSize = 1;
        int remaining = amount;
        for (boolean empty : new boolean[] { false, true }) {
            for (Slot slot : targets) {
                ItemStack existing = slot.getStack();
                int before = existing == null ? 0 : existing.stackSize;
                if ((before == 0) != empty || !empty && !probe.isItemEqual(existing)
                    || !empty && !ItemStack.areItemStackTagsEqual(probe, existing)
                    || !SlotAvailability.enabled(slot)
                    || !slot.isItemValid(probe)) continue;
                int room = Math.min(remaining, slot.getSlotStackLimit() - before);
                if (room <= 0) continue;
                ItemStack offered = probe.copy();
                offered.stackSize = room;
                int accepted = mui2 && Mui2.handles(slot) ? Mui2.insert(slot, offered, simulate)
                    : mui1 && Mui1.handles(slot) ? Mui1.insert(slot, offered, simulate)
                        : insertVanilla(slot, offered, before, simulate);
                remaining -= accepted;
                if (remaining == 0) return amount;
            }
        }
        return amount - remaining;
    }

    private static int insertVanilla(Slot slot, ItemStack offered, int before, boolean simulate) {
        int amount = Math.min(offered.stackSize, offered.getMaxStackSize() - before);
        if (amount <= 0 || simulate) return Math.max(0, amount);
        ItemStack merged = offered.copy();
        merged.stackSize = before + amount;
        slot.putStack(merged);
        ItemStack stored = slot.getStack();
        return stored != null && offered.isItemEqual(stored) && ItemStack.areItemStackTagsEqual(offered, stored)
            ? Math.max(0, Math.min(amount, stored.stackSize - before))
            : 0;
    }

    private static final class Ae2 {

        static boolean phantom(Slot slot) {
            return slot instanceof SlotFake;
        }
    }

    private static final class Mui2 {

        static boolean external(Slot slot) {
            return !(slot instanceof ModularSlot modular)
                || !modular.isPhantom() && ModularSlot.getPlayerSlotPlayer(modular) == null;
        }

        static List<? extends Slot> quickMoveSlots(Container container) {
            return container instanceof ModularContainer modular ? modular.getShiftClickSlots()
                : container.inventorySlots;
        }

        static boolean handles(Slot slot) {
            return slot instanceof ModularSlot;
        }

        static int insert(Slot slot, ItemStack offered, boolean simulate) {
            ModularSlot modular = (ModularSlot) slot;
            int amount = offered.stackSize;
            ItemStack remainder = modular.getItemHandler()
                .insertItem(slot.getSlotIndex(), offered, simulate);
            int accepted = remainder == null ? amount : amount - remainder.stackSize;
            if (!simulate && accepted > 0 && modular.isInitialized()) modular.getSyncHandler()
                .checkUpdate();
            return accepted;
        }
    }

    private static final class Mui1 {

        static boolean external(Slot slot) {
            return !(slot instanceof BaseSlot legacy)
                || !legacy.isPhantom() && !(legacy.getItemHandler() instanceof PlayerMainInvWrapper);
        }

        static boolean handles(Slot slot) {
            return slot instanceof BaseSlot;
        }

        static int insert(Slot slot, ItemStack offered, boolean simulate) {
            BaseSlot legacy = (BaseSlot) slot;
            int amount = offered.stackSize;
            ItemStack remainder = legacy.getItemHandler()
                .insertItem(slot.getSlotIndex(), offered, simulate);
            int accepted = remainder == null ? amount : amount - remainder.stackSize;
            if (!simulate && accepted > 0) legacy.onSlotChanged();
            return accepted;
        }
    }
}
