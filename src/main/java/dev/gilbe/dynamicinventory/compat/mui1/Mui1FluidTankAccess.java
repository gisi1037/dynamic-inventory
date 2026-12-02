package dev.gilbe.dynamicinventory.compat.mui1;

import net.minecraftforge.fluids.FluidStack;

public interface Mui1FluidTankAccess {

    FluidStack dynamicinventory$drainTank(int amount, boolean execute);

    int dynamicinventory$fillTank(FluidStack fluid, boolean execute);
}
