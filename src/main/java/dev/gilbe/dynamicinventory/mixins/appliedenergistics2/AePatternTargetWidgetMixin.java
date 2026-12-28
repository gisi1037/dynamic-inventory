package dev.gilbe.dynamicinventory.mixins.appliedenergistics2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.client.gui.AEBaseGui;
import dev.gilbe.dynamicinventory.compat.ae2.PatternTargetPopup;

@Pseudo
@Mixin(targets = "appeng.client.gui.widgets.GuiPatternTargetPanel", remap = false)
public abstract class AePatternTargetWidgetMixin implements PatternTargetPopup.Widget {

    @Inject(
        method = "<init>(Lappeng/client/gui/AEBaseGui;Lappeng/client/gui/widgets/GuiPatternTargetPanel$Actions;)V",
        at = @At("RETURN"))
    private void dynamicinventory$attach(AEBaseGui gui, @Coerce Object actions, CallbackInfo ci) {
        if (gui instanceof PatternTargetPopup popup) popup.dynamicinventory$patternTargetWidget(this);
    }
}
