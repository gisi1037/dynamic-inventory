package dev.gilbe.dynamicinventory.mixins.avaritia;

import net.minecraft.client.gui.inventory.GuiCrafting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cpw.mods.fml.common.network.IGuiHandler;

@Pseudo
@Mixin(targets = "fox.spiteful.avaritia.gui.GooeyHandler", remap = false)
public abstract class WorkbenchGuiHandlerMixin {

    @Inject(method = "getClientGuiElement", at = @At("RETURN"))
    private void dynamicinventory$matchWorkbenchContainer(int id, EntityPlayer player, World world, int x, int y, int z,
        CallbackInfoReturnable<Object> cir) {
        // Both compressed tables use vanilla GuiCrafting, but the server uses a custom workbench
        // which stays open on their blocks. Keep the same container type and slot contract on both sides.
        if (id == 0 && cir.getReturnValue() instanceof GuiCrafting gui
            && ((IGuiHandler) this)
                .getServerGuiElement(id, player, world, x, y, z) instanceof ContainerWorkbench workbench)
            gui.inventorySlots = workbench;
    }
}
