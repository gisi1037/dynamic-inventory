package dev.gilbe.dynamicinventory.mixins.thaumcraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;

@Pseudo
@Mixin(targets = "thaumcraft.common.blocks.BlockStoneDevice", remap = false)
public abstract class ArcanePedestalLockMixin {

    @Inject(
        method = { "onBlockActivated", "func_149727_a" },
        at = {
            @At(
                value = "INVOKE",
                target = "Lthaumcraft/common/tiles/TilePedestal;func_70299_a(ILnet/minecraft/item/ItemStack;)V"),
            @At(
                value = "INVOKE",
                target = "Lthaumcraft/common/tiles/TilePedestal;setInventorySlotContents(ILnet/minecraft/item/ItemStack;)V") },
        cancellable = true,
        allow = 1)
    private void dynamicinventory$keepLockedStack(World world, int x, int y, int z, EntityPlayer player, int side,
        float hitX, float hitY, float hitZ, CallbackInfoReturnable<Boolean> cir) {
        // Thaumcraft decrements the held stack directly after placing a copy on the empty pedestal.
        if (InventorySlotLocks.locked(player.inventory, player.inventory.currentItem)) cir.setReturnValue(true);
    }
}
