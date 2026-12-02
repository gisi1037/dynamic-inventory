package dev.gilbe.dynamicinventory.mixins.avaritia;

import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;

@Pseudo
@Mixin(targets = "fox.spiteful.avaritia.gui.ContainerExtremeCrafting", remap = false)
public abstract class DireCraftingTransferMixin {

    @WrapOperation(
        method = { "transferStackInSlot", "func_82846_b" },
        at = { @At(
            value = "INVOKE",
            target = "Lfox/spiteful/avaritia/gui/ContainerExtremeCrafting;mergeItemStack(Lnet/minecraft/item/ItemStack;IIZ)Z",
            ordinal = 0),
            @At(
                value = "INVOKE",
                target = "Lfox/spiteful/avaritia/gui/ContainerExtremeCrafting;func_75135_a(Lnet/minecraft/item/ItemStack;IIZ)Z",
                ordinal = 0) })
    private boolean dynamicinventory$moveCompleteResult(@Coerce Container container, ItemStack stack, int start,
        int end, boolean reverse, Operation<Boolean> original) {
        ContainerInventoryRegion region = ContainerInventoryRegion.of(container);
        int[] ids = region == null ? null : region.destinations(start, end, reverse);
        // The native result pickup consumes the recipe even if a merge only moved part of the stack.
        return ids == null ? original.call(container, stack, start, end, reverse)
            : PlayerInventoryTransfers.mergeAutomaticAll(container, stack, ids);
    }
}
