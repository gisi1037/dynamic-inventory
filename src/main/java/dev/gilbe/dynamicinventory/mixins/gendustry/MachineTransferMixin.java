package dev.gilbe.dynamicinventory.mixins.gendustry;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.gilbe.dynamicinventory.api.InventoryTransferPolicy;
import dev.gilbe.dynamicinventory.api.InventoryTransfers;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.PlayerInventoryBinding;
import dev.gilbe.dynamicinventory.compat.GendustryCompatibility;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

@Pseudo
@Mixin(
    targets = { "net.bdew.lib.gui.BaseContainer", "net.bdew.gendustry.machines.apiary.ContainerApiary" },
    remap = false)
public abstract class MachineTransferMixin extends Container {

    @Inject(method = { "func_82846_b", "transferStackInSlot" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$transfer(EntityPlayer player, int id, CallbackInfoReturnable<ItemStack> result) {
        PlayerInventoryBinding binding = InventoryUi.getBinding(this);
        if (binding == null || binding.getPlayerInventory() != player.inventory
            || !GendustryCompatibility.handles(this)) return;
        if (id < 0 || id >= inventorySlots.size()) {
            result.setReturnValue(null);
            return;
        }
        Slot source = getSlot(id);
        if (!source.getHasStack() || !source.canTakeStack(player) || InventorySlotLocks.locked(source)) {
            result.setReturnValue(null);
            return;
        }
        // BDLib already accepts any player slot ID, and the Apiary limits how many upgrades may be inserted.
        if (source.inventory == player.inventory) return;
        // BDLib scans the raw inventory array for output, which also includes hidden inventory slots.
        InventoryTransferPolicy transfer = InventoryTransfers.toPlayerInventory();
        transfer.transfer(this, player, id, binding);
        // BDLib returns null even on success, so vanilla must not retry the transfer.
        result.setReturnValue(null);
    }
}
