package dev.gilbe.dynamicinventory.mixins.gendustry;

import net.minecraft.client.gui.inventory.GuiContainer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.NativeInventoryPanel;
import dev.gilbe.dynamicinventory.compat.GendustryCompatibility;

@Pseudo
@Mixin(targets = "net.bdew.lib.gui.BaseScreen", remap = false)
public abstract class MachineGuiMixin {

    /** The same rectangle is used for drawing, clicks and tooltips, even outside the normal render layers. */
    @ModifyArgs(
        method = "rect",
        at = @At(
            value = "INVOKE",
            target = "Lnet/bdew/lib/gui/BaseRect;<init>(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Lscala/math/Numeric;)V"))
    private void dynamicinventory$machineRect(Args args) {
        GuiContainer gui = (GuiContainer) (Object) this;
        NativeInventoryPanel panel = ((ContainerPanelAccess) gui).dynamicinventory$panel();
        if (panel == null || !GendustryCompatibility.handles(gui.inventorySlots)) return;
        args.set(0, (float) panel.nativeHeaderLeft());
        args.set(1, (float) panel.nativeHeaderTop());
        args.set(2, (float) panel.nativeUiWidth());
        args.set(3, (float) panel.nativeUiHeight());
    }
}
