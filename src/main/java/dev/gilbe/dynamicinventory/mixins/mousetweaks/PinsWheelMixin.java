package dev.gilbe.dynamicinventory.mixins.mousetweaks;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import dev.gilbe.dynamicinventory.client.AePinnedPanel;
import dev.gilbe.dynamicinventory.client.SlotLockControls;

/** Mouse Tweaks handles its wheel independently from the native GUI input event. */
@Pseudo
@Mixin(targets = "yalter.mousetweaks.handlers.WheelHandler", remap = false)
public abstract class PinsWheelMixin {

    @Inject(
        method = "handleWheelTweak",
        at = @At(
            value = "INVOKE",
            target = "Lyalter/mousetweaks/handlers/WheelHandler;getSlotNumber(Lnet/minecraft/inventory/Slot;)I"),
        cancellable = true,
        require = 0)
    private static void dynamicinventory$returnToPins(GuiScreen gui, Slot slot, ItemStack cursor, int slotCount,
        int wheel, @Coerce Object context, CallbackInfo ci, @Local(index = 6) int amount,
        @Local(index = 10) boolean push) {
        if (cursor == null && (push && SlotLockControls.scrollToFilter(gui, slot, amount)
            || AePinnedPanel.mouseTweaksWheel(gui, slot, wheel))) ci.cancel();
    }
}
