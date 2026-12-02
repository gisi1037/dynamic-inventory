package dev.gilbe.dynamicinventory.mixins.etfuturum;

import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;

@Pseudo
@Mixin(targets = "ganymedes01.etfuturum.inventory.ContainerChestGeneric", remap = false)
public abstract class ChestTransferMixin extends Container {

    @Inject(method = { "mergeItemStack", "func_75135_a" }, at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$mergeIntoPlayer(ItemStack stack, int start, int end, boolean reverse,
        CallbackInfoReturnable<Boolean> result) {
        var region = ContainerInventoryRegion.of(this);
        if (region == null) return;
        int[] destinations = region.destinations(start, end, reverse);
        // Et Futurum rejects the whole range if a single slot disallows the item.
        // The player merge checks each destination, leaving native storage merges intact.
        if (destinations != null)
            result.setReturnValue(PlayerInventoryTransfers.mergeToPlayer(this, stack, destinations));
    }
}
