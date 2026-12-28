package dev.gilbe.dynamicinventory.mixins.binnie;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import binnie.core.craftgui.minecraft.ContainerCraftGUI;
import binnie.core.craftgui.minecraft.Window;
import binnie.genetics.craftgui.WindowAcclimatiser;
import dev.gilbe.dynamicinventory.compat.binnie.AcclimatiserContainer;

@Mixin(value = Window.class, remap = false)
public abstract class AcclimatiserWindowMixin {

    @Redirect(method = "<init>", at = @At(value = "NEW", target = "binnie/core/craftgui/minecraft/ContainerCraftGUI"))
    private ContainerCraftGUI dynamicinventory$createAcclimatiserContainer(Window window) {
        if (window.getClass() == WindowAcclimatiser.class) return new AcclimatiserContainer(window);
        return new ContainerCraftGUI(window);
    }
}
