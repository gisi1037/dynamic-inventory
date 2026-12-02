package dev.gilbe.dynamicinventory.mixins.nei;

import net.minecraft.client.gui.inventory.GuiContainer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.gilbe.dynamicinventory.client.DetachedChestPanel;
import dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect;
import dev.gilbe.dynamicinventory.client.PlayerInventoryScreen;

/** Use the live detached geometry for NEI's header position and search clearance. */
@Pseudo
@Mixin(targets = "codechicken.nei.LayoutManager", remap = false)
public abstract class NeiPlayerSectionOriginMixin {

    @Inject(method = "onPreDraw", at = @At("HEAD"), cancellable = true)
    private void dynamicinventory$preservePlayerOrigin(GuiContainer gui, CallbackInfo ci) {
        if (gui instanceof PlayerInventoryScreen) ci.cancel();
    }

    @ModifyConstant(method = "layout", constant = @Constant(intValue = 40))
    private static int dynamicinventory$searchClearance(int nominalClearance, GuiContainer gui) {
        DetachedChestPanel panel = DetachedChestPanel.of(gui);
        if (panel == null || !panel.detached() || gui.height < 22) return nominalClearance;
        // NEI lays out the centered widget 22 pixels from the bottom. The original ySize can
        // include a much taller attached inventory that no longer occupies this part of the screen.
        Rect centeredSearch = new Rect((gui.width - 172) / 2, gui.height - 22, 172, 20);
        return panel.occupiedBounds()
            .stream()
            .noneMatch(centeredSearch::intersects) ? Integer.MIN_VALUE : nominalClearance;
    }
}
