package dev.gilbe.dynamicinventory.mixins.appliedenergistics2;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.client.gui.AEBaseGui;
import appeng.client.gui.slots.VirtualMESlot;

@Mixin(value = AEBaseGui.class, remap = false)
public interface AeFluidGuiAccess {

    @Accessor("virtualSlots")
    List<VirtualMESlot> dynamicinventory$virtualSlots();
}
