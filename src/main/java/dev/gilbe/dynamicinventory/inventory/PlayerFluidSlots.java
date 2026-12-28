package dev.gilbe.dynamicinventory.inventory;

import java.io.File;
import java.io.IOException;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import dev.gilbe.dynamicinventory.compat.IntegrationProfile;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.container.SlotAvailability;
import dev.gilbe.dynamicinventory.upgrades.InventoryUpgrades;
import dev.gilbe.dynamicinventory.upgrades.UpgradeSettings;

/** Fluid storage belongs to the player but never participates in the ordinary item slot map. */
public final class PlayerFluidSlots {

    public static final int BASE_COUNT = 4;
    public static final int MAX_COUNT = BASE_COUNT + 2 * UpgradeSettings.BELT_TIERS.length;
    private static final int BASE_CAPACITY = 16_000;
    private static final String STORAGE = "dynamicinventoryFluidSlots";
    private static boolean enabled;

    private PlayerFluidSlots() {}

    public static void configure(File directory) {
        Configuration config = new Configuration(new File(directory, "dynamicinventory-fluid-slots.cfg"));
        enabled = config
            .getBoolean("enabled", "experimental", false, "Enable player fluid slots on GTNH 2.9.1. Restart to apply.");
        if (config.hasChanged()) config.save();
    }

    public static boolean enabled() {
        return enabled && IntegrationProfile.selected()
            .usesFluidAdapters();
    }

    public static int capacity(EntityPlayer player) {
        return capacityForTier(InventoryUpgrades.equippedBeltTier(player));
    }

    static int capacityForTier(int tier) {
        return BASE_CAPACITY << (tier + 1);
    }

    public static int count(EntityPlayer player) {
        return BASE_COUNT + 2 * (InventoryUpgrades.equippedBeltTier(player) + 1);
    }

    public static int snapshotCount(NBTTagCompound snapshot) {
        return Math.max(BASE_COUNT, Math.min(MAX_COUNT, snapshot.getInteger("count")));
    }

    /** Occupied slots past the belt limit stay visible for withdrawal. */
    public static int visibleCount(NBTTagCompound storage, int unlocked) {
        for (int cell = MAX_COUNT - 1; cell >= unlocked; cell--)
            if (storage.hasKey(Integer.toString(cell))) return cell + 1;
        return unlocked;
    }

    public static int snapshotCapacity(NBTTagCompound snapshot) {
        return Math.max(BASE_CAPACITY, snapshot.getInteger("capacity"));
    }

    public static NBTTagCompound saved(EntityPlayer player) {
        return player.getEntityData()
            .getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
            .getCompoundTag(STORAGE);
    }

    public static FluidStack fluid(NBTTagCompound storage, int cell) {
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(storage.getCompoundTag(Integer.toString(cell)));
        return fluid != null && fluid.amount > 0 ? fluid : null;
    }

    public static boolean canStore(ItemStack item, NBTTagCompound storage) {
        if (item == null) return false;
        int unlocked = snapshotCount(storage);
        for (int cell = 0; cell < unlocked; cell++) {
            FluidStack stored = fluid(storage, cell);
            if (!unreadable(storage, cell, stored) && exchange(item, stored, true, snapshotCapacity(storage)) != null)
                return true;
        }
        return false;
    }

    /** Source null denotes the cursor. Cell -1 chooses a matching slot first, then an empty one. */
    public static boolean transfer(EntityPlayer player, Slot source, int cell, boolean store) {
        InventoryPlayer inventory = player.inventory;
        int unlocked = store ? count(player) : MAX_COUNT;
        if (cell < -1 || cell >= unlocked || (cell == -1 && !store)) return false;
        if (source != null && (!store || inventory.getItemStack() != null
            || !PlayerInventoryTransfers.ordinarySource(player, source)
            || !SlotAvailability.enabled(source)
            || !source.canTakeStack(player))) return false;
        ItemStack original = source == null ? inventory.getItemStack() : source.getStack();
        if (original == null || original.stackSize <= 0) return false;

        NBTTagCompound storage = saved(player);
        int capacity = capacity(player);
        if (cell != -1) return commit(player, source, original, storage, cell, store, capacity);
        for (boolean empty : new boolean[] { false, true }) {
            for (int index = 0; index < unlocked; index++) {
                if ((fluid(storage, index) == null) == empty
                    && commit(player, source, original, storage, index, true, capacity)) return true;
            }
        }
        return false;
    }

    private static boolean commit(EntityPlayer player, Slot source, ItemStack original, NBTTagCompound storage,
        int cell, boolean store, int capacity) {
        FluidStack before = fluid(storage, cell);
        if (unreadable(storage, cell, before)) return false;
        Exchange plan = exchange(original, before, store, capacity);
        if (plan == null) return false;
        FluidStack after = store ? plan.fluid.copy() : before.copy();
        after.amount = store ? plan.fluid.amount + amount(before) : before.amount - plan.fluid.amount;
        if (store && !canSync(after)) return false;

        InventoryPlayer inventory = player.inventory;
        if (original.stackSize > 1 || source != null && !source.isItemValid(plan.item)) {
            // Reserve space for the changed container before touching either the stack or the fluid.
            int target = AutomaticInventoryRouting.mergeSlot(inventory, plan.item);
            if (target < 0) target = AutomaticInventoryRouting.firstEmpty(inventory, plan.item);
            if (target < 0) return false;
            ItemStack existing = inventory.getStackInSlot(target);
            if (existing == original) return false;
            if (existing == null) inventory.setInventorySlotContents(target, plan.item);
            else existing.stackSize++;
            original.stackSize--;
            if (source != null) {
                if (original.stackSize == 0) source.putStack(null);
                else source.onSlotChanged();
            }
        } else if (source == null) inventory.setItemStack(plan.item);
        else source.putStack(plan.item);

        write(player, storage, cell, after);
        inventory.markDirty();
        return true;
    }

    @FunctionalInterface
    public interface Drain {

        FluidStack drain(int amount, boolean execute);
    }

    @FunctionalInterface
    public interface Fill {

        int fill(FluidStack offered, boolean execute);
    }

    public static boolean push(EntityPlayer player, int cell, Fill target) {
        if (cell < 0 || cell >= MAX_COUNT) return false;
        NBTTagCompound storage = saved(player);
        FluidStack before = fluid(storage, cell);
        if (before == null) return false;
        int room = target.fill(before.copy(), false);
        if (room <= 0 || room > before.amount) return false;
        FluidStack offered = before.copy();
        offered.amount = room;
        int inserted = target.fill(offered, true);
        if (inserted <= 0 || inserted > room) return false;
        before.amount -= inserted;
        write(player, storage, cell, before);
        return true;
    }

    /** Direct transfers use the real source, with the fluid on screen as an identity check. */
    public static boolean pull(EntityPlayer player, int cell, FluidStack expected, Drain source) {
        NBTTagCompound storage = saved(player);
        int capacity = capacity(player);
        int unlocked = count(player);
        int target = cell == -1 ? firstTarget(storage, expected, capacity, unlocked) : cell;
        if (target < 0 || target >= unlocked) return false;
        int room = room(storage, target, expected, capacity);
        if (room <= 0) return false;
        FluidStack sample = source.drain(room, false);
        if (!matches(expected, sample, room)) return false;
        FluidStack before = fluid(storage, target);
        FluidStack after = sample.copy();
        after.amount += amount(before);
        if (!canSync(after)) return false;
        FluidStack drained = source.drain(sample.amount, true);
        if (!matches(sample, drained, sample.amount)) return false;
        after.amount = amount(before) + drained.amount;
        write(player, storage, target, after);
        return true;
    }

    public static boolean canPull(NBTTagCompound snapshot, FluidStack fluid, int cell) {
        int capacity = snapshotCapacity(snapshot);
        int unlocked = snapshotCount(snapshot);
        return cell == -1 ? firstTarget(snapshot, fluid, capacity, unlocked) >= 0
            : cell >= 0 && cell < unlocked && room(snapshot, cell, fluid, capacity) > 0;
    }

    private static int firstTarget(NBTTagCompound storage, FluidStack fluid, int capacity, int unlocked) {
        int empty = -1;
        for (int cell = 0; cell < unlocked; cell++) {
            if (room(storage, cell, fluid, capacity) <= 0) continue;
            if (storage.hasKey(Integer.toString(cell))) return cell;
            if (empty < 0) empty = cell;
        }
        return empty;
    }

    private static int room(NBTTagCompound storage, int cell, FluidStack expected, int capacity) {
        FluidStack stored = fluid(storage, cell);
        if (unreadable(storage, cell, stored) || stored != null && !stored.isFluidEqual(expected)) return 0;
        return Math.max(0, capacity - amount(stored));
    }

    private static boolean matches(FluidStack expected, FluidStack drained, int maximum) {
        return drained != null && drained.amount > 0 && drained.amount <= maximum && expected.isFluidEqual(drained);
    }

    private static void write(EntityPlayer player, NBTTagCompound storage, int cell, FluidStack after) {
        String key = Integer.toString(cell);
        if (after.amount == 0) storage.removeTag(key);
        else storage.setTag(key, after.writeToNBT(new NBTTagCompound()));
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setTag(STORAGE, storage);
        data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
    }

    private static boolean unreadable(NBTTagCompound storage, int cell, FluidStack fluid) {
        return fluid == null && storage.hasKey(Integer.toString(cell));
    }

    private static boolean canSync(FluidStack fluid) {
        try {
            byte[] sample = CompressedStreamTools.compress(fluid.writeToNBT(new NBTTagCompound()));
            if (sample.length > 4096) return false;
            // Each snapshot packet contains at most four stored stacks.
            CompressedStreamTools.func_152457_a(sample, new NBTSizeTracker(400_000));
            return true;
        } catch (IOException | RuntimeException invalidTag) {
            return false;
        }
    }

    static final class Exchange {

        final ItemStack item;
        final FluidStack fluid;

        Exchange(ItemStack item, FluidStack fluid) {
            this.item = item;
            this.fluid = fluid;
        }
    }

    static Exchange exchange(ItemStack original, FluidStack stored, boolean store, int capacity) {
        try {
            return exchangeContainer(original, stored, store, capacity);
        } catch (RuntimeException unsupportedContainer) {
            // Third-party container code was operating on a copy. Leave the real inventory untouched.
            return null;
        }
    }

    private static Exchange exchangeContainer(ItemStack original, FluidStack stored, boolean store, int capacity) {
        if (!store && stored == null) return null;
        ItemStack item = original.copy();
        item.stackSize = 1;
        int available = store ? capacity - amount(stored) : stored.amount;
        if (available <= 0) return null;
        if (item.getItem() instanceof IFluidContainerItem tank) {
            FluidStack reported = tank.getFluid(item);
            FluidStack before = reported == null ? null : reported.copy();
            if (store) {
                if (before == null || stored != null && !stored.isFluidEqual(before)) return null;
                FluidStack drained = tank.drain(item, available, true);
                FluidStack remaining = tank.getFluid(item);
                if (drained == null || !before.isFluidEqual(drained)
                    || drained.amount <= 0
                    || drained.amount > available
                    || (remaining != null && !before.isFluidEqual(remaining))
                    || before.amount - amount(remaining) != drained.amount) return null;
                return new Exchange(item, drained);
            }
            if (before != null && !stored.isFluidEqual(before)) return null;
            int filled = tank.fill(item, stored.copy(), true);
            FluidStack resulting = tank.getFluid(item);
            if (filled <= 0 || filled > available
                || !stored.isFluidEqual(resulting)
                || resulting.amount - amount(before) != filled) return null;
            FluidStack moved = stored.copy();
            moved.amount = filled;
            return new Exchange(item, moved);
        }
        ItemStack result = store ? FluidContainerRegistry.drainFluidContainer(item)
            : FluidContainerRegistry.fillFluidContainer(stored, item);
        if (result == null || result.stackSize != 1 || ItemStack.areItemStacksEqual(item, result)) return null;
        FluidStack moved = FluidContainerRegistry.getFluidForFilledItem(store ? item : result);
        if (moved == null || moved.amount <= 0
            || moved.amount > available
            || stored != null && !stored.isFluidEqual(moved)) return null;
        // One-way registry entries can supply a placeholder bucket instead of an actual return container.
        ItemStack roundTrip = store ? FluidContainerRegistry.fillFluidContainer(moved, result)
            : FluidContainerRegistry.drainFluidContainer(result);
        if (!ItemStack.areItemStacksEqual(item, roundTrip)) return null;
        return new Exchange(result, moved);
    }

    private static int amount(FluidStack fluid) {
        return fluid == null ? 0 : fluid.amount;
    }
}
