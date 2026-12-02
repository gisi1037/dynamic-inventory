package dev.gilbe.dynamicinventory.mixins.modularui2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cleanroommc.modularui.api.widget.Interactable.Result;
import com.cleanroommc.modularui.widgets.slot.FluidSlot;

import dev.gilbe.dynamicinventory.client.FluidSlotsView;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

@Mixin(value = FluidSlot.class, remap = false)
public abstract class Mui2FluidSlotMixin {

    @Inject(method = "onMousePressed", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$pull(int button, CallbackInfoReturnable<Result> result) {
        FluidSlot slot = (FluidSlot) (Object) this;
        var handler = slot.getSyncHandler();
        if (handler != null && handler.isValid()
            && handler.canDrainSlot()
            && !handler.isPhantom()
            && FluidSlotsView.beginExternal(
                button,
                new Source(
                    handler.getSyncManager()
                        .getPanelName(),
                    handler.getKey(),
                    slot.getFluidStack())))
            result.setReturnValue(Result.SUCCESS);
    }
}
