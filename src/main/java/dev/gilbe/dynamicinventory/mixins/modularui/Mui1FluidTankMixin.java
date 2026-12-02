package dev.gilbe.dynamicinventory.mixins.modularui;

import java.util.NoSuchElementException;
import java.util.function.Function;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.modularui.api.fluids.IFluidTanksHandler;
import com.gtnewhorizons.modularui.api.widget.Interactable.ClickResult;
import com.gtnewhorizons.modularui.common.widget.FluidSlotWidget;

import dev.gilbe.dynamicinventory.client.FluidSlotsView;
import dev.gilbe.dynamicinventory.compat.mui1.Mui1FluidTankAccess;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

@Mixin(value = FluidSlotWidget.class, remap = false)
public abstract class Mui1FluidTankMixin implements Mui1FluidTankAccess {

    @Shadow
    @Final
    private IFluidTanksHandler handler;
    @Shadow
    @Final
    private int tank;

    @Shadow
    private Function<Fluid, Boolean> filter;

    @Override
    public FluidStack dynamicinventory$drainTank(int amount, boolean execute) {
        // This handler takes simulate, the inverse of Forge's execute flag.
        return handler.drain(tank, amount, !execute);
    }

    @Override
    public int dynamicinventory$fillTank(FluidStack fluid, boolean execute) {
        if (fluid.tag != null || !filter.apply(fluid.getFluid())) return 0;
        FluidStack inserted = handler.fill(tank, fluid.getFluid(), fluid.amount, !execute);
        return inserted == null ? 0 : inserted.amount;
    }

    @Inject(method = "onClick", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$pull(int button, boolean doubleClick, CallbackInfoReturnable<ClickResult> result) {
        FluidSlotWidget widget = (FluidSlotWidget) (Object) this;
        if (!widget.isClient() || !widget.canDrainSlot()
            || widget.isPhantom()
            || widget.getWindow() != widget.getContext()
                .getMainWindow())
            return;
        FluidStack fluid = widget.getContent();
        if (fluid == null || fluid.amount <= 0 || button != 0) return;
        try {
            int id = widget.getWindow()
                .getSyncedWidgetId(widget);
            if (FluidSlotsView.beginExternal(button, new Source("", Integer.toString(id), fluid)))
                result.setReturnValue(ClickResult.ACCEPT);
        } catch (NoSuchElementException localWidget) {
            // Widget has no server-side tank identity.
        }
    }
}
