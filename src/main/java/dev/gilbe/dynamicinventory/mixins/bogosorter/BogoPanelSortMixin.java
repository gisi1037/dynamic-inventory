package dev.gilbe.dynamicinventory.mixins.bogosorter;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cleanroommc.bogosorter.common.sort.SlotGroup;
import com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor;

import dev.gilbe.dynamicinventory.compat.PanelSortScope;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

@Mixin(targets = "com.cleanroommc.bogosorter.common.sort.SortHandler", remap = false)
public abstract class BogoPanelSortMixin {

    @Shadow
    @Final
    private EntityPlayer player;
    @Shadow
    @Final
    private Container container;

    @Shadow
    public abstract List<SlotAccessor> getSortableSlots(SlotGroup group);

    @Inject(method = { "sortHorizontal", "sortBogo" }, at = @At("HEAD"))
    private void dynamicinventory$returnItemsToFilters(SlotGroup group, CallbackInfo ci) {
        if (!InventorySlotLocks.hasTypeLocks(player)) return;
        // The source list already honors the sort scope and its pins. Filter destinations are player-wide.
        for (SlotAccessor source : getSortableSlots(group))
            PlayerInventoryTransfers.transferToFilter(container, player, source.getSlotNumber());
    }

    @Inject(method = "getSortableSlots", at = @At("RETURN"), cancellable = true)
    private void dynamicinventory$panel(SlotGroup group, CallbackInfoReturnable<List<SlotAccessor>> cir) {
        cir.setReturnValue(PanelSortScope.filter(cir.getReturnValue()));
    }
}
