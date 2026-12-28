package dev.gilbe.dynamicinventory.mixins.avaritiaddons;

import static dev.gilbe.dynamicinventory.compat.AvaritiaddonsCompatibility.INFINITY_STORAGE_SLOTS;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;

@Pseudo
@Mixin(targets = "wanion.avaritiaddons.block.chest.infinity.ContainerInfinityChest", remap = false)
public abstract class InfinityChestTransferMixin extends Container {

    @Inject(method = { "func_75142_b", "detectAndSendChanges" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$deferExtendedSnapshot(CallbackInfo ci) {
        if (ContainerInventoryRegion.of(this) == null) return;
        // After the vanilla snapshot is released, the opening gate calls this again before it unlocks input.
        // Retain the native change cache until then so its integer counts replace the vanilla byte counts.
        for (Object listener : crafters) {
            if (listener instanceof EntityPlayerMP player && player.openContainer == this
                && !InventoryUi.isOpeningReady(player)) {
                ci.cancel();
                return;
            }
        }
    }

    @Inject(method = { "func_75135_a", "mergeItemStack" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$expandPlayerDestination(ItemStack stack, int start, int end, boolean reverse,
        CallbackInfoReturnable<Boolean> result) {
        if (start != INFINITY_STORAGE_SLOTS || end != INFINITY_STORAGE_SLOTS + 36) return;
        ContainerInventoryRegion region = ContainerInventoryRegion.of(this);
        int[] destinations = region == null ? null : region.destinations(start, end, reverse);
        // Keep the chest's integer-count insertion path. Split withdrawals across ordinary player stacks.
        if (destinations != null)
            result.setReturnValue(PlayerInventoryTransfers.mergeToPlayer(this, stack, destinations));
    }

    @Inject(method = { "func_75144_a", "slotClick" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$guardNativeClick(int id, int button, int mode, EntityPlayer player,
        CallbackInfoReturnable<ItemStack> result) {
        // The chest directly handles ordinary clicks on its storage, before the vanilla slot-click wrapper.
        if (mode != 0 || id < 0 || id >= INFINITY_STORAGE_SLOTS) return;
        var binding = InventoryUi.getBinding(this);
        if (binding != null && (binding.getPlayerInventory() != player.inventory
            || binding.getCapacityRevision() != InventoryLayout.of(player.inventory)
                .revision()
            || player instanceof EntityPlayerMP && !InventoryUi.isOpeningReady(player))) result.setReturnValue(null);
    }
}
