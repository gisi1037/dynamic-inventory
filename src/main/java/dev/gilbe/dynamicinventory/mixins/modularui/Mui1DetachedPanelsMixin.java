package dev.gilbe.dynamicinventory.mixins.modularui;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizons.modularui.common.internal.wrapper.ModularGui;

import dev.gilbe.dynamicinventory.client.ContainerPanelAccess;
import dev.gilbe.dynamicinventory.client.FluidSlotsView;
import dev.gilbe.dynamicinventory.compat.mui1.Mui1DetachedPanels;

@Mixin(value = ModularGui.class, remap = false)
public abstract class Mui1DetachedPanelsMixin {

    @Unique
    private Mui1DetachedPanels dynamicinventory$panels;

    @Inject(method = { "initGui", "func_73866_w_" }, at = @At("HEAD"))
    private void dynamicinventory$restoreInventory(CallbackInfo ci) {
        if (dynamicinventory$panels == null) return;
        dynamicinventory$panels.attach();
        dynamicinventory$panels = null;
        ((ContainerPanelAccess) this).dynamicinventory$floating(null);
    }

    @Inject(method = { "initGui", "func_73866_w_" }, at = @At("RETURN"))
    private void dynamicinventory$bindInventory(CallbackInfo ci) {
        dynamicinventory$panels = Mui1DetachedPanels.create((ModularGui) (Object) this);
    }

    @Inject(
        method = { "drawGuiContainerBackgroundLayer", "func_146976_a" },
        at = @At(
            value = "INVOKE",
            target = "Lcom/gtnewhorizons/modularui/api/screen/ModularUIContext;getOpenWindowsReversed()Ljava/lang/Iterable;"))
    private void dynamicinventory$drawInventory(float partialTicks, int x, int y, CallbackInfo ci) {
        if (dynamicinventory$panels == null) return;
        dynamicinventory$panels.update();
        dynamicinventory$panels.drawPanels();
        FluidSlotsView.drawPanel((ModularGui) (Object) this, x, y);
    }

    @Inject(method = { "drawGuiContainerForegroundLayer", "func_146979_b" }, at = @At("HEAD"))
    private void dynamicinventory$drawControls(int x, int y, CallbackInfo ci) {
        if (dynamicinventory$panels != null) dynamicinventory$panels.drawControls();
    }

    @Inject(method = { "drawScreen", "func_73863_a" }, at = @At("RETURN"))
    private void dynamicinventory$drawSettings(int x, int y, float partialTicks, CallbackInfo ci) {
        if (dynamicinventory$panels != null) dynamicinventory$panels.drawSettings(x, y, partialTicks);
    }
}
